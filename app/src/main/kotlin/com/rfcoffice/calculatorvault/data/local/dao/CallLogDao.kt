package com.rfcoffice.calculatorvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rfcoffice.calculatorvault.data.local.entity.CallDirection
import com.rfcoffice.calculatorvault.data.local.entity.CallLogBackupEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CallLogDao {

    @Query("SELECT * FROM call_log_backups ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<CallLogBackupEntity>>

    @Query(
        """
        SELECT * FROM call_log_backups
        WHERE (:callType IS NULL OR callType = :callType)
          AND (
            :query = '' OR
            phoneNumber LIKE '%' || :query || '%' OR
            IFNULL(contactName, '') LIKE '%' || :query || '%'
          )
        ORDER BY timestamp DESC
        """
    )
    fun observeFiltered(query: String, callType: CallDirection?): Flow<List<CallLogBackupEntity>>

    @Query("SELECT * FROM call_log_backups ORDER BY timestamp DESC")
    suspend fun getAllSnapshot(): List<CallLogBackupEntity>

    @Query("SELECT COUNT(*) FROM call_log_backups")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoreDuplicates(items: List<CallLogBackupEntity>): List<Long>

    @Query("DELETE FROM call_log_backups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_log_backups")
    suspend fun clearAll()
}
