package com.rfcoffice.calculatorvault.data.backup

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.rfcoffice.calculatorvault.data.backup.model.CallRecordDto
import com.rfcoffice.calculatorvault.data.backup.model.SavedRecordDto
import com.rfcoffice.calculatorvault.data.backup.model.SmsRecordDto
import com.rfcoffice.calculatorvault.data.backup.model.VaultBackupArchive
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import com.rfcoffice.calculatorvault.security.KeystoreManager

/**
 * Serializes and parses RFC Calculator Vault backup payloads for AES-256-GCM encryption.
 */
object BackupSerializer {

    private val gson: Gson = GsonBuilder().create()

    fun toJsonPayload(
        smsList: List<SmsBackupEntity>,
        callList: List<CallLogBackupEntity>,
        savedList: List<SavedRecordEntity>,
        keystoreManager: KeystoreManager,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val archive = VaultBackupArchive(
            exportedAt = exportedAt,
            smsMessages = smsList.map {
                SmsRecordDto(
                    systemSmsId = it.systemSmsId,
                    address = it.address,
                    contactName = it.contactName,
                    body = it.body,
                    timestamp = it.timestamp,
                    direction = it.direction.name,
                    threadId = it.threadId,
                    isRead = it.isRead
                )
            },
            callLogs = callList.map {
                CallRecordDto(
                    systemCallId = it.systemCallId,
                    phoneNumber = it.phoneNumber,
                    contactName = it.contactName,
                    callType = it.callType.name,
                    durationSeconds = it.durationSeconds,
                    timestamp = it.timestamp
                )
            },
            savedRecords = savedList.map {
                SavedRecordDto(
                    title = it.title,
                    body = keystoreManager.decryptString(it.encryptedBody),
                    sourceRef = it.sourceRef,
                    category = it.category.name,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            }
        )
        return gson.toJson(archive)
    }

    fun fromJsonPayload(json: String): VaultBackupArchive {
        return gson.fromJson(json, VaultBackupArchive::class.java)
            ?: throw IllegalArgumentException("Invalid backup archive payload.")
    }

    fun VaultBackupArchive.toSmsEntities(now: Long = System.currentTimeMillis()): List<SmsBackupEntity> =
        smsMessages.map {
            SmsBackupEntity(
                systemSmsId = it.systemSmsId,
                address = it.address,
                contactName = it.contactName,
                body = it.body,
                timestamp = it.timestamp,
                direction = runCatching { SmsDirection.valueOf(it.direction) }
                    .getOrDefault(SmsDirection.INCOMING),
                threadId = it.threadId,
                isRead = it.isRead,
                backedUpAt = now
            )
        }

    fun VaultBackupArchive.toCallEntities(now: Long = System.currentTimeMillis()): List<CallLogBackupEntity> =
        callLogs.map {
            CallLogBackupEntity(
                systemCallId = it.systemCallId,
                phoneNumber = it.phoneNumber,
                contactName = it.contactName,
                callType = runCatching { CallDirection.valueOf(it.callType) }
                    .getOrDefault(CallDirection.MISSED),
                durationSeconds = it.durationSeconds,
                timestamp = it.timestamp,
                backedUpAt = now
            )
        }

    fun VaultBackupArchive.toSavedEntities(keystoreManager: KeystoreManager): List<SavedRecordEntity> =
        savedRecords.map {
            SavedRecordEntity(
                title = it.title,
                encryptedBody = keystoreManager.encryptString(it.body),
                sourceRef = it.sourceRef,
                category = runCatching { SavedRecordCategory.valueOf(it.category) }
                    .getOrDefault(SavedRecordCategory.PRIVATE_NOTE),
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
}
