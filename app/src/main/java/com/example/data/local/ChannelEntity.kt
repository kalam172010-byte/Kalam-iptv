package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Channel
import com.example.data.model.ChannelCategory

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val rawGroup: String,
    val categoryKey: String,
    val userAgent: String? = null,
    val referrer: String? = null
)

@Entity(tableName = "channel_user_state")
data class ChannelUserStateEntity(
    @PrimaryKey val channelId: String,
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L
)

data class ChannelWithState(
    @Embedded val channel: ChannelEntity,
    val isFavorite: Boolean?,
    val lastWatchedAt: Long?
) {
    fun toDomain(): Channel = Channel(
        id = channel.id,
        name = channel.name,
        streamUrl = channel.streamUrl,
        logoUrl = channel.logoUrl,
        rawGroup = channel.rawGroup,
        category = ChannelCategory.fromKey(channel.categoryKey) ?: ChannelCategory.OTHER,
        userAgent = channel.userAgent,
        referrer = channel.referrer,
        isFavorite = isFavorite == true,
        lastWatchedAt = lastWatchedAt ?: 0L
    )
}
