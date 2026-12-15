package com.rfcoffice.calculatorvault.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    VOICEMAIL
}

@Entity(
    tableName = "call_log_backups",
    indices = [
        Index(value = ["systemCallId", "phoneNumber", "timestamp"], unique = true),
        Index(value = ["timestamp"]),
        Index(value = ["callType"])
    ]
)
data class CallLogBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val systemCallId: Long,
    val phoneNumber: String,
    val contactName: String?,
    val callType: CallDirection,
    val durationSeconds: Long,
    val timestamp: Long,
    val backedUpAt: Long
)
