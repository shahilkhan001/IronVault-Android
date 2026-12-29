package com.ironvault.security

import android.util.Base64
import java.security.SecureRandom
import java.util.Arrays
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedBlob(
    val ivBase64: String,
    val ciphertextBase64: String
)

data class PasswordStrength(
    val score: Int, // 0..4
    val label: String,
    val feedback: String
)

object VaultCrypto {
    const val DEFAULT_ITERATIONS = 120_000
    private const val SALT_BYTES = 32
    private const val KEY_BITS = 256
    private const val KEY_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"

    private val secureRandom = SecureRandom()

    fun generateSalt(): ByteArray = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }

    fun generateVaultKey(): ByteArray = ByteArray(KEY_BYTES).also { secureRandom.nextBytes(it) }

    fun deriveKey(
        password: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun encrypt(plaintext: ByteArray, key: ByteArray): EncryptedBlob {
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val secretKey = SecretKeySpec(key, "AES")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedBlob(
            ivBase64 = encodeBase64(iv),
            ciphertextBase64 = encodeBase64(ciphertext)
        )
    }

    fun encryptString(plaintext: String, key: ByteArray): EncryptedBlob {
        val bytes = plaintext.toByteArray(Charsets.UTF_8)
        return try {
            encrypt(bytes, key)
        } finally {
            zeroize(bytes)
        }
    }

    fun decrypt(blob: EncryptedBlob, key: ByteArray): ByteArray {
        val iv = decodeBase64(blob.ivBase64)
        val ciphertext = decodeBase64(blob.ciphertextBase64)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val secretKey = SecretKeySpec(key, "AES")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun decryptString(blob: EncryptedBlob, key: ByteArray): String {
        val bytes = decrypt(blob, key)
        return try {
            String(bytes, Charsets.UTF_8)
        } finally {
            zeroize(bytes)
        }
    }

    fun encodeBase64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun decodeBase64(encoded: String): ByteArray = Base64.decode(encoded, Base64.NO_WRAP)

    fun zeroize(bytes: ByteArray?) {
        if (bytes != null) Arrays.fill(bytes, 0.toByte())
    }

    fun zeroize(chars: CharArray?) {
        if (chars != null) Arrays.fill(chars, '\u0000')
    }

    fun computeLockoutMillis(failedAttempts: Int, nowMillis: Long): Long {
        val delaySeconds = when {
            failedAttempts < 5 -> 0L
            failedAttempts == 5 -> 5L
            failedAttempts == 6 -> 15L
            failedAttempts == 7 -> 30L
            failedAttempts == 8 -> 60L
            else -> 120L
        }
        return if (delaySeconds > 0L) nowMillis + delaySeconds * 1000L else 0L
    }

    fun analyzePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) {
            return PasswordStrength(0, "Empty", "Create a strong password (8+ characters)")
        }
        val length = password.length
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        val classes = listOf(hasLower, hasUpper, hasDigit, hasSymbol).count { it }

        var raw = 0
        if (length >= 8) raw++
        if (length >= 12) raw++
        if (classes >= 3) raw++
        if (classes == 4 && length >= 14) raw++
        if (length >= 16 && classes >= 2) raw = maxOf(raw, 4)

        // Penalize short or very repetitive inputs
        val uniqueRatio = password.toSet().size.toDouble() / length.coerceAtLeast(1)
        if (uniqueRatio < 0.45 && length < 16) raw = (raw - 1).coerceAtLeast(1)
        if (length < 8) raw = raw.coerceAtMost(1)

        val score = raw.coerceIn(0, 4)
        return when (score) {
            0, 1 -> PasswordStrength(1, "Weak", "Use 12+ characters with mixed types")
            2 -> PasswordStrength(2, "Fair", "Add symbols or more length for stronger defense")
            3 -> PasswordStrength(3, "Strong", "Solid protection against offline guessing")
            else -> PasswordStrength(4, "Ironclad", "Excellent resistance to brute-force attacks")
        }
    }
}
