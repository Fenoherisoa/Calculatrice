package com.rfcoffice.calculatorvault.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SmsDirection {
    INCOMING,
    OUTGOING,
    DRAFT
}

@Entity(
    tableName = "sms_backups",
    indices = [
        Index(value = ["systemSmsId", "address", "timestamp"], unique = true),
        Index(value = ["timestamp"]),
        Index(value = ["direction"])
    ]
)
data class SmsBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val systemSmsId: Long,
    val address: String,
    val contactName: String?,
    val body: String,
    val timestamp: Long,
    val direction: SmsDirection,
    val threadId: Long,
    val isRead: Boolean,
    val backedUpAt: Long
)
