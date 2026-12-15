package com.rfcoffice.calculatorvault.data.backup.model

data class VaultBackupArchive(
    val schemaVersion: Int = 2,
    val appBrand: String = "RFC OFFICE",
    val exportedAt: Long,
    val smsMessages: List<SmsRecordDto>,
    val callLogs: List<CallRecordDto>,
    val savedRecords: List<SavedRecordDto> = emptyList()
)

data class SmsRecordDto(
    val systemSmsId: Long,
    val address: String,
    val contactName: String?,
    val body: String,
    val timestamp: Long,
    val direction: String,
    val threadId: Long,
    val isRead: Boolean
)

data class CallRecordDto(
    val systemCallId: Long,
    val phoneNumber: String,
    val contactName: String?,
    val callType: String,
    val durationSeconds: Long,
    val timestamp: Long
)

data class SavedRecordDto(
    val title: String,
    val body: String,
    val sourceRef: String?,
    val category: String,
    val createdAt: Long,
    val updatedAt: Long
)
