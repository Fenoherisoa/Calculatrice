package com.rfcoffice.calculatorvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rfcoffice.calculatorvault.data.local.entity.SmsBackupEntity
import com.rfcoffice.calculatorvault.data.local.entity.SmsDirection
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsDao {

    @Query("SELECT * FROM sms_backups ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SmsBackupEntity>>

    @Query(
        """
        SELECT * FROM sms_backups
        WHERE (:direction IS NULL OR direction = :direction)
          AND (
            :query = '' OR
            address LIKE '%' || :query || '%' OR
            IFNULL(contactName, '') LIKE '%' || :query || '%' OR
            body LIKE '%' || :query || '%'
          )
        ORDER BY timestamp DESC
        """
    )
    fun observeFiltered(query: String, direction: SmsDirection?): Flow<List<SmsBackupEntity>>

    @Query("SELECT * FROM sms_backups ORDER BY timestamp DESC")
    suspend fun getAllSnapshot(): List<SmsBackupEntity>

    @Query("SELECT COUNT(*) FROM sms_backups")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoreDuplicates(items: List<SmsBackupEntity>): List<Long>

    @Query("DELETE FROM sms_backups WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_backups")
    suspend fun clearAll()
}
