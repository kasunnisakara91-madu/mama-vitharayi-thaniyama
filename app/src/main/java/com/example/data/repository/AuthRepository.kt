package com.example.data.repository

import com.example.data.local.AppAnnouncementEntity
import com.example.data.local.AppConfigDao
import com.example.data.local.AppConfigEntity
import com.example.data.local.AnnouncementDao
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import com.example.data.preferences.SessionPreferences
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val userDao: UserDao,
    private val appConfigDao: AppConfigDao,
    private val announcementDao: AnnouncementDao,
    private val sessionPrefs: SessionPreferences
) {
    val allUsers: Flow<List<UserEntity>> = userDao.observeAllUsers()

    suspend fun ensureDefaultsInitialized() {
        if (appConfigDao.getConfig() == null) {
            appConfigDao.upsertConfig(AppConfigEntity())
            announcementDao.insert(
                AppAnnouncementEntity(
                    title = "Welcome to NINJA X MD v1.0.0",
                    message = "Independent cyber assistant powered by Gemini AI Logic, converted bot commands, media tools, and GitHub Releases updater.",
                    severity = "INFO",
                    isActive = true,
                    createdBy = "System"
                )
            )
        }
    }

    suspend fun hasAnyAdmin(): Boolean = userDao.countAdmins() > 0

    suspend fun hasAnyUsers(): Boolean = userDao.countUsers() > 0

    suspend fun restoreSession(): UserEntity? {
        ensureDefaultsInitialized()
        val session = sessionPrefs.getCurrentSession()
        val uid = session.userId ?: return null
        if (!session.rememberMe) {
            sessionPrefs.clearSession()
            return null
        }
        val user = userDao.getUserById(uid) ?: return null
        if (user.isBlocked) {
            sessionPrefs.clearSession()
            return null
        }
        return user
    }

    suspend fun register(
        usernameRaw: String,
        emailRaw: String?,
        password: String,
        confirmPassword: String,
        registerAsAdmin: Boolean = false
    ): AuthResult {
        ensureDefaultsInitialized()
        val username = usernameRaw.trim()
        val email = emailRaw?.trim()?.takeIf { it.isNotEmpty() }

        if (username.length < 3 || !username.matches(Regex("^[a-zA-Z0-9_.-]+$"))) {
            return AuthResult.Error("Username must be at least 3 characters (letters, numbers, _, ., -).")
        }
        if (email != null && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return AuthResult.Error("Please enter a valid email address or leave it blank.")
        }
        if (password != confirmPassword) {
            return AuthResult.Error("Passwords do not match.")
        }
        val strength = PasswordHasher.validateStrength(password)
        if (!strength.isValid) {
            return AuthResult.Error(strength.errorMessage ?: "Password is not strong enough.")
        }

        if (userDao.findByUsernameOrEmail(username) != null) {
            return AuthResult.Error("Username is already registered.")
        }
        if (email != null && userDao.findByUsernameOrEmail(email) != null) {
            return AuthResult.Error("Email address is already registered.")
        }

        val adminCount = userDao.countAdmins()
        val role = if (adminCount == 0 || (registerAsAdmin && adminCount == 0)) "ADMIN" else "USER"

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)

        val user = UserEntity(
            username = username,
            email = email,
            passwordHash = hash,
            passwordSalt = salt,
            role = role
        )
        val id = userDao.insertUser(user)
        val savedUser = user.copy(id = id)
        sessionPrefs.saveSession(id, rememberMe = true, token = UUID.randomUUID().toString())
        return AuthResult.Success(savedUser)
    }

    suspend fun login(
        identifierRaw: String,
        password: String,
        rememberMe: Boolean,
        requireAdmin: Boolean = false
    ): AuthResult {
        ensureDefaultsInitialized()
        val session = sessionPrefs.getCurrentSession()
        val now = System.currentTimeMillis()
        if (session.lockedUntilMs > now) {
            val remainingSec = ((session.lockedUntilMs - now) / 1000L).coerceAtLeast(1L)
            return AuthResult.Error("Too many failed attempts. Try again in ${remainingSec}s.")
        }

        val identifier = identifierRaw.trim()
        if (identifier.isEmpty() || password.isEmpty()) {
            return AuthResult.Error("Enter both username/email and password.")
        }

        val user = userDao.findByUsernameOrEmail(identifier)
        if (user == null || !PasswordHasher.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            val nextCount = session.failedLoginCount + 1
            val lockUntil = if (nextCount >= 5) now + 30_000L else 0L
            sessionPrefs.recordFailedLoginAttempt(nextCount, lockUntil)
            return AuthResult.Error("Invalid username/email or password.")
        }

        if (user.isBlocked) {
            return AuthResult.Error("This account has been blocked by an administrator.")
        }

        if (requireAdmin && user.role != "ADMIN") {
            return AuthResult.Error("Access denied. Administrator role is required.")
        }

        userDao.updateLastLogin(user.id, now)
        sessionPrefs.saveSession(user.id, rememberMe = rememberMe, token = UUID.randomUUID().toString())
        return AuthResult.Success(user.copy(lastLoginAt = now))
    }

    suspend fun logout() {
        sessionPrefs.clearSession()
    }

    suspend fun refreshUser(userId: Long): UserEntity? = userDao.getUserById(userId)

    suspend fun setUserBlocked(userId: Long, blocked: Boolean) = userDao.setBlocked(userId, blocked)

    suspend fun setUserRole(userId: Long, role: String) = userDao.setRole(userId, role)

    suspend fun setUserCategories(userId: Long, categories: String) =
        userDao.setAllowedCategories(userId, categories)

    suspend fun updateUserCustomization(userId: Long, customBotName: String?, customPrefix: String?) {
        val user = userDao.getUserById(userId) ?: return
        userDao.updateUser(user.copy(customBotName = customBotName, customPrefix = customPrefix))
    }
}
