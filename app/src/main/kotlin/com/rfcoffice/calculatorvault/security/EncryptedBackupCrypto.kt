package com.rfcoffice.calculatorvault.security

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts portable `.rfcvault` backup files using AES-256-GCM
 * with a key derived via PBKDF2WithHmacSHA256 from the user's backup passphrase.
 *
 * Binary format:
 * [5 bytes magic "RFCV1"][16 bytes salt][12 bytes GCM IV][ciphertext + 16-byte GCM tag]
 */
object EncryptedBackupCrypto {

    private val MAGIC = byteArrayOf('R'.code.toByte(), 'F'.code.toByte(), 'C'.code.toByte(), 'V'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun encrypt(plainUtf8: String, passphrase: String): ByteArray {
        require(passphrase.length >= 8) { "Backup passphrase must be at least 8 characters." }

        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val cipherBytes = cipher.doFinal(plainUtf8.toByteArray(Charsets.UTF_8))

        val buffer = ByteBuffer.allocate(MAGIC.size + SALT_LEN + IV_LEN + cipherBytes.size)
        buffer.put(MAGIC)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherBytes)
        return buffer.array()
    }

    fun decrypt(payload: ByteArray, passphrase: String): String {
        val headerSize = MAGIC.size + SALT_LEN + IV_LEN
        require(payload.size > headerSize + 16) { "Invalid or corrupted backup file." }

        val magic = payload.copyOfRange(0, MAGIC.size)
        require(magic.contentEquals(MAGIC)) { "Unsupported backup file format." }

        val salt = payload.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = payload.copyOfRange(MAGIC.size + SALT_LEN, headerSize)
        val cipherBytes = payload.copyOfRange(headerSize, payload.size)

        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        return plainBytes.toString(Charsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_BITS)
        return try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            try {
                SecretKeySpec(encoded, "AES")
            } finally {
                encoded.fill(0)
            }
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
