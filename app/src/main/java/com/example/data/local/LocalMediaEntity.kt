package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType

@Entity(tableName = "local_media")
data class LocalMediaEntity(
    @PrimaryKey val id: String,
    val uriString: String,
    val title: String,
    val subtitle: String,
    val mediaTypeKey: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val addedAt: Long,
    val lastPlayedAt: Long
) {
    fun toDomain(): LocalMediaItem = LocalMediaItem(
        id = id,
        uriString = uriString,
        title = title,
        subtitle = subtitle,
        mediaType = LocalMediaType.fromKey(mediaTypeKey),
        mimeType = mimeType,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        addedAt = addedAt,
        lastPlayedAt = lastPlayedAt
    )
}
