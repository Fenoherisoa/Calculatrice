package com.rfcoffice.calculatorvault

import com.rfcoffice.calculatorvault.security.EncryptedBackupCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BackupSerializerTest {

    @Test
    fun aesGcmBackupRoundTripDecryptsCleanly() {
        val sampleJson = """{"schemaVersion":2,"appBrand":"RFC OFFICE","smsMessages":[{"address":"+15550199","body":"Test"}]}"""
        val passphrase = "StrongVaultPassphrase2026"

        val encryptedBytes = EncryptedBackupCrypto.encrypt(sampleJson, passphrase)
        assertFalse(encryptedBytes.toString(Charsets.UTF_8).contains("Test"))

        val decrypted = EncryptedBackupCrypto.decrypt(encryptedBytes, passphrase)
        assertEquals(sampleJson, decrypted)
    }

    @Test(expected = Exception::class)
    fun aesGcmBackupRejectsWrongPassphrase() {
        val encrypted = EncryptedBackupCrypto.encrypt("secret-data", "correct-pass")
        EncryptedBackupCrypto.decrypt(encrypted, "wrong-pass")
    }

    @Test(expected = IllegalArgumentException::class)
    fun aesGcmBackupRejectsWeakExportPassphrase() {
        EncryptedBackupCrypto.encrypt("secret-data", "short")
    }
}
