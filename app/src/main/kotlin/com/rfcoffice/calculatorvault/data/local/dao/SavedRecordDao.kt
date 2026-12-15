package com.rfcoffice.calculatorvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordCategory
import com.rfcoffice.calculatorvault.data.local.entity.SavedRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedRecordDao {

    @Query(
        """
        SELECT * FROM saved_records
        WHERE (:category IS NULL OR category = :category)
          AND (
            :query = '' OR
            title LIKE '%' || :query || '%' OR
            IFNULL(sourceRef, '') LIKE '%' || :query || '%'
          )
        ORDER BY updatedAt DESC
        """
    )
    fun observeFiltered(query: String, category: SavedRecordCategory?): Flow<List<SavedRecordEntity>>

    @Query("SELECT * FROM saved_records ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<SavedRecordEntity>

    @Query("SELECT COUNT(*) FROM saved_records")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: SavedRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(records: List<SavedRecordEntity>): List<Long>

    @Query("DELETE FROM saved_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}
