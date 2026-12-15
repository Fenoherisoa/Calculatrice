package com.rfcoffice.calculatorvault.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages hardware-backed AES-256-GCM cryptographic keys inside AndroidKeyStore
 * and wraps the random 256-bit SQLCipher database passphrase on disk.
 *
 * Developer credit: RFC OFFICE – 2026
 */
class KeystoreManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    fun getOrCreateDatabasePassphrase(): ByteArray {
        val wrapped = prefs.getString(KEY_WRAPPED_DB_SECRET, null)
        if (wrapped != null) {
            return decryptBytes(wrapped)
        }
        val randomKey = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val encodedHex = randomKey.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)
        randomKey.fill(0)
        check(
            prefs.edit()
                .putString(KEY_WRAPPED_DB_SECRET, encryptBytes(encodedHex))
                .commit()
        ) {
            "Unable to persist the encrypted database passphrase."
        }
        return encodedHex
    }

    fun encryptString(plainText: String): String {
        return encryptBytes(plainText.toByteArray(Charsets.UTF_8))
    }

    fun decryptString(cipherPayload: String): String {
        return decryptBytes(cipherPayload).toString(Charsets.UTF_8)
    }

    private fun encryptBytes(plainBytes: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plainBytes)
        val combined = ByteArray(1 + iv.size + cipherText.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherText, 0, combined, 1 + iv.size, cipherText.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptBytes(encodedPayload: String): ByteArray {
        val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
        val ivLength = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLength)
        val cipherText = combined.copyOfRange(1 + ivLength, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherText)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "rfc_vault_master_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "rfc_keystore_wrapped_prefs"
        private const val KEY_WRAPPED_DB_SECRET = "wrapped_sqlcipher_passphrase"
    }
}
