package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalMediaDao {

    @Query("SELECT * FROM local_media ORDER BY CASE WHEN lastPlayedAt > 0 THEN 0 ELSE 1 END, lastPlayedAt DESC, addedAt DESC")
    fun observeAllLocalMedia(): Flow<List<LocalMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<LocalMediaEntity>)

    @Query("UPDATE local_media SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)

    @Query("DELETE FROM local_media WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM local_media")
    suspend fun clearAll()
}
