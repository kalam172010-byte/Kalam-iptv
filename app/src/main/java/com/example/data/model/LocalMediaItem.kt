package com.example.data.model

enum class LocalMediaType(val key: String, val badgeLabel: String) {
    VIDEO("video", "MP4"),
    AUDIO("audio", "MP3"),
    PHOTO("photo", "PHOTO");

    companion object {
        fun fromKey(key: String?): LocalMediaType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: VIDEO
    }
}

data class LocalMediaItem(
    val id: String,
    val uriString: String,
    val title: String,
    val subtitle: String,
    val mediaType: LocalMediaType,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val addedAt: Long,
    val lastPlayedAt: Long
)
