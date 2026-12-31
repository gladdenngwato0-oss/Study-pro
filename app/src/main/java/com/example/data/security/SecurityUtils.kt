package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordHashResult(
    val hashBase64: String,
    val saltBase64: String
)

object SecurityUtils {
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val random = SecureRandom()

    fun hashPassword(password: String): PasswordHashResult {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val hash = pbkdf2(password.toCharArray(), salt)
        return PasswordHashResult(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: String, expectedHashBase64: String, saltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val computed = pbkdf2(password.toCharArray(), salt)
            MessageDigest.isEqual(computed, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    fun hashAnswerNormalized(answer: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val normalized = answer.trim().lowercase(Locale.ROOT)
        return Base64.encodeToString(digest.digest(normalized.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    fun verifyAnswer(answer: String, expectedHash: String): Boolean {
        val candidate = hashAnswerNormalized(answer)
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    fun generateStudentId(existingCount: Long): String {
        val year = SimpleDateFormat("yyyy", Locale.ROOT).format(Date())
        val suffix = 10000 + (random.nextInt(89999) + existingCount.toInt()) % 89999
        return "SP-$year-$suffix"
    }

    fun todayFormatted(): String =
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

    fun dateTimeFormatted(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
}
