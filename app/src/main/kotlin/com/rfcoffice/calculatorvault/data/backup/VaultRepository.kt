package com.rfcoffice.calculatorvault.data.backup

import android.content.Context
import android.net.Uri
import com.rfcoffice.calculatorvault.data.backup.BackupSerializer.toCallEntities
import com.rfcoffice.calculatorvault.data.backup.BackupSerializer.toSavedEntities
import com.rfcoffice.calculatorvault.data.backup.BackupSerializer.toSmsEntities
import com.rfcoffice.calculatorvault.data.collector.CallLogCollector
import com.rfcoffice.calculatorvault.data.collector.CallLogSyncResult
import com.rfcoffice.calculatorvault.data.collector.SmsCollector
import com.rfcoffice.calculatorvault.data.collector.SmsSyncResult
import com.rfcoffice.calculatorvault.data.local.VaultDatabase
import com.rfcoffice.calculatorvault.data.local.entity.BackupHistoryEntity
import com.rfcoffice.calculatorvault.data.local.entity.BackupSourceType
import com.rfcoffice.calculatorvault.data.local.entity.BackupStatus
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import com.rfcoffice.calculatorvault.security.EncryptedBackupCrypto
import com.rfcoffice.calculatorvault.security.KeystoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FullBackupSummary(
    val smsAdded: Int,
    val callsAdded: Int,
    val errors: List<String>
)

data class RestoreSummary(
    val smsRestored: Int,
    val callsRestored: Int,
    val savedRestored: Int
)

/**
 * Single source of truth for offline encrypted vault records, device collectors,
 * AES-256-GCM encrypted `.rfcvault` file export, and verified restore operations.
 */
class VaultRepository(
    private val context: Context,
    private val database: VaultDatabase,
    private val keystoreManager: KeystoreManager,
    private val smsCollector: SmsCollector,
    private val callLogCollector: CallLogCollector
) {
    private val smsDao = database.smsDao()
    private val callLogDao = database.callLogDao()
    private val savedRecordDao = database.savedRecordDao()
    private val historyDao = database.backupHistoryDao()

    fun observeSms(query: String, direction: SmsDirection?): Flow<List<SmsBackupEntity>> =
        smsDao.observeFiltered(query, direction)

    fun observeSmsCount(): Flow<Int> = smsDao.observeCount()

    fun observeCallLogs(query: String, callType: CallDirection?): Flow<List<CallLogBackupEntity>> =
        callLogDao.observeFiltered(query, callType)

    fun observeCallCount(): Flow<Int> = callLogDao.observeCount()

    fun observeSavedRecords(query: String, category: SavedRecordCategory?): Flow<List<SavedRecordEntity>> =
        savedRecordDao.observeFiltered(query, category)

    fun observeSavedCount(): Flow<Int> = savedRecordDao.observeCount()

    fun observeBackupHistory(): Flow<List<BackupHistoryEntity>> =
        historyDao.observeHistory()

    fun decryptRecordBody(encryptedBody: String): String =
        runCatching { keystoreManager.decryptString(encryptedBody) }
            .getOrDefault("[Unable to decrypt record]")

    suspend fun createSavedRecord(
        title: String,
        plainBody: String,
        category: SavedRecordCategory,
        sourceRef: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val encrypted = keystoreManager.encryptString(plainBody)
            savedRecordDao.upsert(
                SavedRecordEntity(
                    title = title.trim(),
                    encryptedBody = encrypted,
                    sourceRef = sourceRef?.trim()?.takeIf { it.isNotEmpty() },
                    category = category,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Unit
        }
    }

    suspend fun deleteSavedRecord(id: Long) = withContext(Dispatchers.IO) {
        savedRecordDao.deleteById(id)
    }

    suspend fun syncSmsFromDevice(): Result<Int> = withContext(Dispatchers.IO) {
        when (val result = smsCollector.collectDeviceSms()) {
            is SmsSyncResult.Success -> {
                val inserted = smsDao.insertAllIgnoreDuplicates(result.collected)
                val addedCount = inserted.count { it != -1L }
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = addedCount,
                        callCount = 0,
                        status = BackupStatus.SUCCESS,
                        destinationLabel = "Encrypted Local SMS Archive"
                    )
                )
                Result.success(addedCount)
            }
            is SmsSyncResult.PermissionDenied -> {
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = 0,
                        callCount = 0,
                        status = BackupStatus.FAILED,
                        destinationLabel = "SMS Archive Sync",
                        errorMessage = "READ_SMS permission denied by user or OS."
                    )
                )
                Result.failure(SecurityException("READ_SMS permission not granted by device owner."))
            }
            is SmsSyncResult.Error -> {
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = 0,
                        callCount = 0,
                        status = BackupStatus.FAILED,
                        destinationLabel = "SMS Archive Sync",
                        errorMessage = result.reason
                    )
                )
                Result.failure(IllegalStateException(result.reason))
            }
        }
    }

    suspend fun syncCallsFromDevice(): Result<Int> = withContext(Dispatchers.IO) {
        when (val result = callLogCollector.collectCallLogs()) {
            is CallLogSyncResult.Success -> {
                val inserted = callLogDao.insertAllIgnoreDuplicates(result.collected)
                val addedCount = inserted.count { it != -1L }
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = 0,
                        callCount = addedCount,
                        status = BackupStatus.SUCCESS,
                        destinationLabel = "Encrypted Local Call History Archive"
                    )
                )
                Result.success(addedCount)
            }
            is CallLogSyncResult.PermissionDenied -> {
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = 0,
                        callCount = 0,
                        status = BackupStatus.FAILED,
                        destinationLabel = "Call Log Sync",
                        errorMessage = "READ_CALL_LOG permission denied by user or OS."
                    )
                )
                Result.failure(SecurityException("READ_CALL_LOG permission not granted by device owner."))
            }
            is CallLogSyncResult.Error -> {
                historyDao.insert(
                    BackupHistoryEntity(
                        createdAt = System.currentTimeMillis(),
                        type = BackupSourceType.LOCAL_ARCHIVE,
                        smsCount = 0,
                        callCount = 0,
                        status = BackupStatus.FAILED,
                        destinationLabel = "Call Log Sync",
                        errorMessage = result.reason
                    )
                )
                Result.failure(IllegalStateException(result.reason))
            }
        }
    }

    suspend fun runScheduledBackup(): FullBackupSummary = withContext(Dispatchers.IO) {
        var smsAdded = 0
        var callsAdded = 0
        val errors = mutableListOf<String>()

        when (val smsRes = smsCollector.collectDeviceSms()) {
            is SmsSyncResult.Success -> {
                smsAdded = smsDao.insertAllIgnoreDuplicates(smsRes.collected).count { it != -1L }
            }
            is SmsSyncResult.PermissionDenied -> errors += "SMS permission missing"
            is SmsSyncResult.Error -> errors += smsRes.reason
        }

        when (val callRes = callLogCollector.collectCallLogs()) {
            is CallLogSyncResult.Success -> {
                callsAdded = callLogDao.insertAllIgnoreDuplicates(callRes.collected).count { it != -1L }
            }
            is CallLogSyncResult.PermissionDenied -> errors += "Call Log permission missing"
            is CallLogSyncResult.Error -> errors += callRes.reason
        }

        val status = when {
            errors.isEmpty() -> BackupStatus.SUCCESS
            smsAdded > 0 || callsAdded > 0 -> BackupStatus.PARTIAL
            else -> BackupStatus.FAILED
        }

        historyDao.insert(
            BackupHistoryEntity(
                createdAt = System.currentTimeMillis(),
                type = BackupSourceType.AUTO_SCHEDULED,
                smsCount = smsAdded,
                callCount = callsAdded,
                status = status,
                destinationLabel = "Offline Encrypted Room Snapshot",
                errorMessage = errors.takeIf { it.isNotEmpty() }?.joinToString("; ")
            )
        )

        FullBackupSummary(smsAdded, callsAdded, errors)
    }

    /**
     * Exports an AES-256-GCM encrypted `.rfcvault` file. Only reports success
     * after the file is written and verified non-empty on disk.
     */
    suspend fun exportEncryptedBackupFile(passphrase: String): Result<File> = withContext(Dispatchers.IO) {
        val result = runCatching {
            val smsList = smsDao.getAllSnapshot()
            val callList = callLogDao.getAllSnapshot()
            val savedList = savedRecordDao.getAllSnapshot()

            val jsonPayload = BackupSerializer.toJsonPayload(
                smsList = smsList,
                callList = callList,
                savedList = savedList,
                keystoreManager = keystoreManager
            )
            val encryptedBytes = EncryptedBackupCrypto.encrypt(jsonPayload, passphrase)

            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val target = File.createTempFile("rfc_vault_backup_${stamp}_", ".rfcvault", exportsDir)
            var verified = false
            try {
                target.writeBytes(encryptedBytes)
                check(target.length() == encryptedBytes.size.toLong()) {
                    "Encrypted backup verification failed on disk."
                }
                verified = true
            } finally {
                if (!verified) target.delete()
            }

            historyDao.insert(
                BackupHistoryEntity(
                    createdAt = System.currentTimeMillis(),
                    type = BackupSourceType.ENCRYPTED_EXPORT,
                    smsCount = smsList.size,
                    callCount = callList.size,
                    savedCount = savedList.size,
                    status = BackupStatus.SUCCESS,
                    destinationLabel = target.name
                )
            )
            target
        }

        result.onFailure { err ->
            historyDao.insert(
                BackupHistoryEntity(
                    createdAt = System.currentTimeMillis(),
                    type = BackupSourceType.ENCRYPTED_EXPORT,
                    smsCount = 0,
                    callCount = 0,
                    status = BackupStatus.FAILED,
                    destinationLabel = "Encrypted File Export",
                    errorMessage = err.message ?: "Encryption or disk write failed."
                )
            )
        }
        result
    }

    /**
     * Decrypts an `.rfcvault` AES-256-GCM backup file using the user's passphrase
     * and inserts records into the encrypted local database.
     */
    suspend fun importEncryptedBackupFromUri(
        uri: Uri,
        passphrase: String
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        val result = runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Unable to open selected backup file.")

            val plainJson = EncryptedBackupCrypto.decrypt(rawBytes, passphrase)
            val archive = BackupSerializer.fromJsonPayload(plainJson)

            val smsCount = smsDao.insertAllIgnoreDuplicates(archive.toSmsEntities()).count { it != -1L }
            val callCount = callLogDao.insertAllIgnoreDuplicates(archive.toCallEntities()).count { it != -1L }
            val savedCount = savedRecordDao.insertAllIgnore(archive.toSavedEntities(keystoreManager)).count { it != -1L }

            historyDao.insert(
                BackupHistoryEntity(
                    createdAt = System.currentTimeMillis(),
                    type = BackupSourceType.RESTORE,
                    smsCount = smsCount,
                    callCount = callCount,
                    savedCount = savedCount,
                    status = BackupStatus.SUCCESS,
                    destinationLabel = "Restored Encrypted Backup"
                )
            )
            RestoreSummary(smsCount, callCount, savedCount)
        }

        result.onFailure { err ->
            historyDao.insert(
                BackupHistoryEntity(
                    createdAt = System.currentTimeMillis(),
                    type = BackupSourceType.RESTORE,
                    smsCount = 0,
                    callCount = 0,
                    status = BackupStatus.FAILED,
                    destinationLabel = "Restore Encrypted Backup",
                    errorMessage = err.message ?: "Wrong passphrase or corrupted backup file."
                )
            )
        }
        result
    }
}
