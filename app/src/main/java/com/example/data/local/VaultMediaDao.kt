package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultMediaDao {

    @Query("SELECT * FROM vault_media WHERE isPrivate = 0 ORDER BY createdAt DESC")
    fun observePublicDownloads(): Flow<List<VaultMediaEntity>>

    @Query("SELECT * FROM vault_media WHERE isPrivate = 1 ORDER BY createdAt DESC")
    fun observePrivateVaultItems(): Flow<List<VaultMediaEntity>>

    @Query("SELECT * FROM vault_media ORDER BY createdAt DESC")
    fun observeAllVaultMedia(): Flow<List<VaultMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VaultMediaEntity)

    @Query("UPDATE vault_media SET isPrivate = :isPrivate WHERE id = :id")
    suspend fun setPrivateStatus(id: String, isPrivate: Boolean)

    @Query("DELETE FROM vault_media WHERE id = :id")
    suspend fun deleteById(id: String)
}
