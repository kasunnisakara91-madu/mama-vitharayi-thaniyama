package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.commands.CommandExecutor
import com.example.commands.CommandRegistry
import com.example.data.ai.GeminiAiService
import com.example.data.local.NinjaDatabase
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import com.example.security.PasswordHasher
import com.example.tools.DownloadAndUpdateRepository
import com.example.tools.QrTools
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches NINJA X MD`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NINJA X MD", appName)
    }

    @Test
    fun `password hashing and verification works securely`() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("NinjaPass99!", salt)
        assertTrue(PasswordHasher.verifyPassword("NinjaPass99!", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass99!", salt, hash))
        assertTrue(PasswordHasher.validateStrength("NinjaPass99!").isValid)
        assertFalse(PasswordHasher.validateStrength("weak").isValid)
    }

    @Test
    fun `auth register login logout and admin role enforcement work`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NinjaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = SessionPreferences(context)
        val repo = AuthRepository(db.userDao(), db.appConfigDao(), db.announcementDao(), prefs)

        // First user becomes ADMIN
        val reg1 = repo.register("ninja_admin", "admin@ninjax.dev", "CyberNinja99!", "CyberNinja99!", true)
        assertTrue(reg1 is AuthResult.Success)
        val admin = (reg1 as AuthResult.Success).user
        assertEquals("ADMIN", admin.role)

        // Second user becomes USER
        val reg2 = repo.register("operator1", "op1@ninjax.dev", "OperatorPass12!", "OperatorPass12!", false)
        assertTrue(reg2 is AuthResult.Success)
        val normalUser = (reg2 as AuthResult.Success).user
        assertEquals("USER", normalUser.role)

        // Normal user cannot log in with requireAdmin = true
        val adminGate = repo.login("operator1", "OperatorPass12!", rememberMe = true, requireAdmin = true)
        assertTrue(adminGate is AuthResult.Error)

        // Normal user can log in normally
        val normalLogin = repo.login("operator1", "OperatorPass12!", rememberMe = true, requireAdmin = false)
        assertTrue(normalLogin is AuthResult.Success)

        repo.logout()
        db.close()
    }

    @Test
    fun `command registry and executor handle core commands`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NinjaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = SessionPreferences(context)
        val auth = AuthRepository(db.userDao(), db.appConfigDao(), db.announcementDao(), prefs)
        val user = (auth.register("cmd_tester", null, "TestPass123!", "TestPass123!", false) as AuthResult.Success).user

        val executor = CommandExecutor(
            geminiService = GeminiAiService(),
            appConfigDao = db.appConfigDao(),
            commandHistoryDao = db.commandHistoryDao(),
            usageStatDao = db.usageStatDao()
        )

        assertNotNull(CommandRegistry.findCommand("menu"))
        assertNotNull(CommandRegistry.findCommand("ytmp3"))

        val menuRes = executor.execute(".menu", user, ".")
        assertTrue(menuRes.success)
        assertTrue(menuRes.outputText.contains("NINJA X MD COMMAND DIRECTORY"))

        val aliveRes = executor.execute(".alive", user, ".")
        assertTrue(aliveRes.success)
        assertTrue(aliveRes.outputText.contains("OPERATIONAL"))

        val pingRes = executor.execute(".ping", user, ".")
        assertTrue(pingRes.success)
        assertTrue(pingRes.outputText.contains("PONG"))

        db.close()
    }

    @Test
    fun `qr generation and semver comparison work`() {
        val qr = QrTools.generateQrBitmap("https://github.com/ninja-x-md").getOrThrow()
        assertEquals("https://github.com/ninja-x-md", QrTools.decodeQrFromBitmap(qr))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NinjaDatabase::class.java).build()
        val updater = DownloadAndUpdateRepository(context, db.downloadDao(), db.usageStatDao())
        assertTrue(updater.compareSemver("v1.2.0", "v1.0.0") > 0)
        assertEquals(0, updater.compareSemver("v1.0.0", "1.0.0"))
        assertTrue(updater.compareSemver("v1.0.0", "v2.0.0") < 0)
        db.close()
    }
}
