package com.rfcoffice.calculatorvault.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Manages Vault PIN hashing (salted PBKDF2WithHmacSHA256 wrapped by Android Keystore),
 * secure PIN recovery verification, brute-force lockout, and auto-lock settings.
 */
class PinSecurityManager(
    context: Context,
    private val keystoreManager: KeystoreManager
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPinConfigured(): Boolean = prefs.contains(KEY_PIN_HASH)

    fun isBiometricEnabled(): Boolean = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun getAutoLockTimeoutSeconds(): Int = prefs.getInt(KEY_AUTO_LOCK_SECONDS, 60)

    fun setAutoLockTimeoutSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, seconds.coerceAtLeast(15)).apply()
    }

    fun getRecoveryQuestion(): String? = prefs.getString(KEY_RECOVERY_QUESTION, null)

    fun configurePinAndRecovery(
        pin: String,
        recoveryQuestion: String,
        recoveryAnswer: String
    ) {
        require(pin.length in 4..12 && pin.all { it.isDigit() }) {
            "PIN must be 4 to 12 digits."
        }
        require(recoveryQuestion.isNotBlank() && recoveryAnswer.trim().length >= 3) {
            "Provide a valid recovery question and answer (min 3 chars)."
        }

        val pinSalt = generateSalt()
        val pinHash = pbkdf2(pin.toCharArray(), pinSalt)

        val answerSalt = generateSalt()
        val answerHash = pbkdf2(recoveryAnswer.trim().lowercase().toCharArray(), answerSalt)

        check(prefs.edit()
            .putString(KEY_PIN_SALT, keystoreManager.encryptString(Base64.encodeToString(pinSalt, Base64.NO_WRAP)))
            .putString(KEY_PIN_HASH, keystoreManager.encryptString(Base64.encodeToString(pinHash, Base64.NO_WRAP)))
            .putString(KEY_RECOVERY_QUESTION, recoveryQuestion.trim())
            .putString(KEY_RECOVERY_SALT, keystoreManager.encryptString(Base64.encodeToString(answerSalt, Base64.NO_WRAP)))
            .putString(KEY_RECOVERY_HASH, keystoreManager.encryptString(Base64.encodeToString(answerHash, Base64.NO_WRAP)))
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .commit()) {
            "Unable to persist vault security settings."
        }
    }

    fun updatePin(newPin: String) {
        require(newPin.length in 4..12 && newPin.all { it.isDigit() }) {
            "PIN must be 4 to 12 digits."
        }
        val pinSalt = generateSalt()
        val pinHash = pbkdf2(newPin.toCharArray(), pinSalt)
        check(prefs.edit()
            .putString(KEY_PIN_SALT, keystoreManager.encryptString(Base64.encodeToString(pinSalt, Base64.NO_WRAP)))
            .putString(KEY_PIN_HASH, keystoreManager.encryptString(Base64.encodeToString(pinHash, Base64.NO_WRAP)))
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .commit()) {
            "Unable to persist the updated vault PIN."
        }
    }

    fun getRemainingLockoutMillis(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        return (until - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun verifyPin(candidatePin: String): VerificationResult {
        if (!isPinConfigured()) return VerificationResult.NotConfigured

        val remaining = getRemainingLockoutMillis()
        if (remaining > 0L) {
            return VerificationResult.LockedOut(remaining)
        }

        val encryptedSalt = prefs.getString(KEY_PIN_SALT, null) ?: return VerificationResult.NotConfigured
        val encryptedHash = prefs.getString(KEY_PIN_HASH, null) ?: return VerificationResult.NotConfigured

        val salt = Base64.decode(keystoreManager.decryptString(encryptedSalt), Base64.NO_WRAP)
        val expectedHash = Base64.decode(keystoreManager.decryptString(encryptedHash), Base64.NO_WRAP)
        val actualHash = pbkdf2(candidatePin.toCharArray(), salt)

        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            check(prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .commit()) {
                "Unable to update PIN verification state."
            }
            VerificationResult.Success
        } else {
            val (attempts, lockoutMillis) = recordFailedAttempt()
            VerificationResult.Invalid(attempts, lockoutMillis)
        }
    }

    fun verifyRecoveryAndResetPin(recoveryAnswer: String, newPin: String): Boolean {
        if (newPin.length !in 4..12 || !newPin.all { it.isDigit() } || getRemainingLockoutMillis() > 0L) {
            return false
        }
        val encryptedSalt = prefs.getString(KEY_RECOVERY_SALT, null) ?: return false
        val encryptedHash = prefs.getString(KEY_RECOVERY_HASH, null) ?: return false

        val salt = Base64.decode(keystoreManager.decryptString(encryptedSalt), Base64.NO_WRAP)
        val expectedHash = Base64.decode(keystoreManager.decryptString(encryptedHash), Base64.NO_WRAP)
        val actualHash = pbkdf2(recoveryAnswer.trim().lowercase().toCharArray(), salt)

        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            updatePin(newPin)
            true
        } else {
            recordFailedAttempt()
            false
        }
    }

    private fun recordFailedAttempt(): Pair<Int, Long> {
        val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutMillis = when {
            attempts >= 8 -> 5 * 60_000L
            attempts >= 5 -> 30_000L
            else -> 0L
        }
        check(
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, attempts)
                .putLong(
                    KEY_LOCKOUT_UNTIL,
                    if (lockoutMillis > 0L) System.currentTimeMillis() + lockoutMillis else 0L
                )
                .commit()
        ) {
            "Unable to update PIN lockout state."
        }
        return attempts to lockoutMillis
    }

    private fun generateSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    sealed class VerificationResult {
        data object Success : VerificationResult()
        data object NotConfigured : VerificationResult()
        data class Invalid(val failedAttempts: Int, val lockoutAppliedMs: Long) : VerificationResult()
        data class LockedOut(val remainingMs: Long) : VerificationResult()
    }

    companion object {
        private const val PREFS_NAME = "rfc_vault_pin_prefs"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_RECOVERY_QUESTION = "recovery_question"
        private const val KEY_RECOVERY_SALT = "recovery_salt"
        private const val KEY_RECOVERY_HASH = "recovery_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_AUTO_LOCK_SECONDS = "auto_lock_seconds"
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
    }
}
