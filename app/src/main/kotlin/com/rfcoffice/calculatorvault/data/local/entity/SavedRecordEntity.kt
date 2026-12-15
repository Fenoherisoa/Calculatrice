package com.rfcoffice.calculatorvault.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SavedRecordCategory {
    PRIVATE_NOTE,
    SMS_ARCHIVE_ITEM,
    CALL_ARCHIVE_ITEM
}

@Entity(
    tableName = "saved_records",
    indices = [Index(value = ["updatedAt"])]
)
data class SavedRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val encryptedBody: String,
    val sourceRef: String?,
    val category: SavedRecordCategory,
    val createdAt: Long,
    val updatedAt: Long
)
