package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType

@Entity(tableName = "vault_media")
data class VaultMediaEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUrl: String,
    val uriString: String,
    val formatType: String, // "MP4", "MP3", "PHOTO"
    val qualityLabel: String, // e.g. "1080p Full HD", "720p HD", "320 kbps MP3"
    val sizeBytes: Long,
    val durationMs: Long,
    val isPrivate: Boolean,
    val createdAt: Long
) {
    fun toLocalMediaItem(): LocalMediaItem {
        val type = when {
            formatType.equals("MP3", ignoreCase = true) ||
                formatType.equals("AUDIO", ignoreCase = true) -> LocalMediaType.AUDIO
            formatType.equals("PHOTO", ignoreCase = true) -> LocalMediaType.PHOTO
            else -> LocalMediaType.VIDEO
        }
        val mime = when (type) {
            LocalMediaType.AUDIO -> "audio/mpeg"
            LocalMediaType.PHOTO -> "image/jpeg"
            LocalMediaType.VIDEO -> "video/mp4"
        }
        return LocalMediaItem(
            id = id,
            uriString = uriString,
            title = title,
            subtitle = if (isPrivate) "Private Folder • $qualityLabel" else "Downloaded • $qualityLabel",
            mediaType = type,
            mimeType = mime,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            addedAt = createdAt,
            lastPlayedAt = 0L
        )
    }
}
