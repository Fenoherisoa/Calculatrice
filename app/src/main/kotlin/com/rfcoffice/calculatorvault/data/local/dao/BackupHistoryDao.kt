package com.rfcoffice.calculatorvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.rfcoffice.calculatorvault.data.local.entity.BackupHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupHistoryDao {

    @Query("SELECT * FROM backup_history ORDER BY createdAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<BackupHistoryEntity>>

    @Insert
    suspend fun insert(entry: BackupHistoryEntity)

    @Query("DELETE FROM backup_history")
    suspend fun clearHistory()
}
