package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordValidationResult(
    val isValid: Boolean,
    val score: Int,
    val label: String,
    val errorMessage: String? = null
)

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hash = factory.generateSecret(spec).encoded
            Base64.encodeToString(hash, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computedHash = Base64.decode(hashPassword(password, saltBase64), Base64.NO_WRAP)
        val expectedHash = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
        return MessageDigest.isEqual(computedHash, expectedHash)
    }

    fun validateStrength(password: String): PasswordValidationResult {
        if (password.length < 8) {
            return PasswordValidationResult(
                isValid = false,
                score = 1,
                label = "Too short (min 8 chars)",
                errorMessage = "Password must be at least 8 characters long."
            )
        }
        var score = 1
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        if (password.length >= 12) score++

        val hasMix = password.any { it.isLetter() } && password.any { it.isDigit() }
        val label = when {
            score >= 4 -> "Strong"
            score == 3 -> "Good"
            hasMix -> "Fair"
            else -> "Weak (add digits)"
        }
        return PasswordValidationResult(
            isValid = hasMix && password.length >= 8,
            score = score.coerceAtMost(4),
            label = label,
            errorMessage = if (!hasMix) "Include both letters and numbers." else null
        )
    }
}
