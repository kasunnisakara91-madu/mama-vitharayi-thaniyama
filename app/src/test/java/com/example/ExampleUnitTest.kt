package com.example

import com.example.commands.CommandCategory
import com.example.commands.CommandRegistry
import com.example.data.ai.AiMode
import com.example.data.ai.GeminiAiService
import com.example.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `command registry resolves primary commands and aliases`() {
        assertNotNull(CommandRegistry.findCommand("menu"))
        assertNotNull(CommandRegistry.findCommand("alive"))
        assertNotNull(CommandRegistry.findCommand("ping"))
        assertNotNull(CommandRegistry.findCommand("ytmp3"))
        assertEquals("song", CommandRegistry.findCommand("play")?.name)
        assertEquals("youtube", CommandRegistry.findCommand("mp4")?.name)
        assertEquals("tt", CommandRegistry.findCommand("tiktokdl")?.name)
        assertEquals("fb", CommandRegistry.findCommand("fbdl")?.name)
        assertEquals("mediafire", CommandRegistry.findCommand("mf")?.name)
        assertNull(CommandRegistry.findCommand("nonexistent_cmd"))
    }

    @Test
    fun `all 21 gemini ai modes and supported models are configured`() {
        assertEquals(21, AiMode.entries.size)
        assertTrue(AiMode.entries.any { it.id == "sinhala" })
        assertTrue(AiMode.entries.any { it.id == "image_ocr" && it.supportsVision })
        assertTrue(GeminiAiService.SUPPORTED_MODELS.contains("gemini-4-hydrogen"))
        assertTrue(GeminiAiService.SUPPORTED_MODELS.contains("gemini-3.5-flash-lite"))
    }

    @Test
    fun `password strength validator rejects weak passwords and accepts strong ones`() {
        assertFalse(PasswordHasher.validateStrength("short").isValid)
        assertFalse(PasswordHasher.validateStrength("onlyletters").isValid)
        assertTrue(PasswordHasher.validateStrength("NinjaXmd2026!").isValid)
    }

    @Test
    fun `command categories include all expected groups`() {
        val categories = CommandRegistry.commands.map { it.category }.toSet()
        assertTrue(CommandCategory.CORE in categories)
        assertTrue(CommandCategory.AI in categories)
        assertTrue(CommandCategory.MUSIC in categories)
        assertTrue(CommandCategory.VIDEO in categories)
        assertTrue(CommandCategory.TOOLS in categories)
    }
}
