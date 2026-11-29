package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {

    @Query(
        """
        SELECT c.*, s.isFavorite AS isFavorite, s.lastWatchedAt AS lastWatchedAt
        FROM channels c
        LEFT JOIN channel_user_state s ON c.id = s.channelId
        ORDER BY c.name COLLATE NOCASE ASC
        """
    )
    fun observeAllChannels(): Flow<List<ChannelWithState>>

    @Query(
        """
        SELECT c.*, s.isFavorite AS isFavorite, s.lastWatchedAt AS lastWatchedAt
        FROM channels c
        INNER JOIN channel_user_state s ON c.id = s.channelId
        WHERE s.isFavorite = 1
        ORDER BY c.name COLLATE NOCASE ASC
        """
    )
    fun observeFavoriteChannels(): Flow<List<ChannelWithState>>

    @Query(
        """
        SELECT c.*, s.isFavorite AS isFavorite, s.lastWatchedAt AS lastWatchedAt
        FROM channels c
        INNER JOIN channel_user_state s ON c.id = s.channelId
        WHERE s.lastWatchedAt > 0
        ORDER BY s.lastWatchedAt DESC
        LIMIT 20
        """
    )
    fun observeRecentlyWatched(): Flow<List<ChannelWithState>>

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Query("SELECT * FROM channel_user_state WHERE channelId = :channelId LIMIT 1")
    suspend fun getUserState(channelId: String): ChannelUserStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserState(state: ChannelUserStateEntity)

    @Query("UPDATE channel_user_state SET lastWatchedAt = 0")
    suspend fun clearAllWatchHistory()

    @Query("DELETE FROM channels WHERE LOWER(streamUrl) LIKE '%.m3u' OR LOWER(name) = 'tam'")
    suspend fun deleteInvalidPlaylistChannels()

    @Query("DELETE FROM channels")
    suspend fun clearChannels()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Transaction
    suspend fun replacePlaylist(channels: List<ChannelEntity>) {
        clearChannels()
        insertChannels(channels)
    }
}
