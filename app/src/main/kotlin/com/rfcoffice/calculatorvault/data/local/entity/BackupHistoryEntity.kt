package com.rfcoffice.calculatorvault.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BackupSourceType {
    LOCAL_ARCHIVE,
    ENCRYPTED_EXPORT,
    AUTO_SCHEDULED,
    RESTORE
}

enum class BackupStatus {
    SUCCESS,
    FAILED,
    PARTIAL
}

@Entity(tableName = "backup_history")
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAt: Long,
    val type: BackupSourceType,
    val smsCount: Int,
    val callCount: Int,
    val savedCount: Int = 0,
    val status: BackupStatus,
    val destinationLabel: String,
    val errorMessage: String? = null
)
