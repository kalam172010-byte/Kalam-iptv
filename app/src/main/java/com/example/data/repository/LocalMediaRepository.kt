package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.LocalMediaDao
import com.example.data.local.LocalMediaEntity
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest

class LocalMediaRepository(
    private val context: Context,
    private val localMediaDao: LocalMediaDao
) {

    val allLocalMedia: Flow<List<LocalMediaItem>> = localMediaDao.observeAllLocalMedia().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun importUris(uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        val resolver = context.contentResolver
        val now = System.currentTimeMillis()
        val entities = mutableListOf<LocalMediaEntity>()

        for (uri in uris) {
            try {
                resolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable provider URIs still work for the active session
            } catch (_: Exception) {
                // Ignore unsupported providers
            }

            val mimeType = resolver.getType(uri).orEmpty()
            var displayName = ""
            var sizeBytes = 0L

            try {
                resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx != -1) displayName = cursor.getString(nameIdx).orEmpty()
                        if (sizeIdx != -1) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            } catch (_: Exception) {
                // Fallback to URI last path segment
            }

            if (displayName.isBlank()) {
                displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null }
                    ?: "Phone Media File"
            }

            var durationMs = 0L
            var artist = ""
            var metaTitle = ""
            var hasVideoTrack = false

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                artist = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_ARTIST
                ).orEmpty().trim()
                metaTitle = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_TITLE
                ).orEmpty().trim()
                hasVideoTrack = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO
                )?.equals("yes", ignoreCase = true) == true
            } catch (_: Exception) {
                // Keep basic metadata if retriever cannot inspect this format
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                    // Ignore release error
                }
            }

            val lowerName = displayName.lowercase()
            val mediaType = when {
                mimeType.startsWith("audio/", ignoreCase = true) -> LocalMediaType.AUDIO
                mimeType.startsWith("video/", ignoreCase = true) -> LocalMediaType.VIDEO
                lowerName.endsWith(".mp3") ||
                    lowerName.endsWith(".m4a") ||
                    lowerName.endsWith(".wav") ||
                    lowerName.endsWith(".aac") ||
                    lowerName.endsWith(".ogg") ||
                    lowerName.endsWith(".flac") -> LocalMediaType.AUDIO
                hasVideoTrack -> LocalMediaType.VIDEO
                else -> LocalMediaType.VIDEO
            }

            val cleanFileName = displayName
                .substringBeforeLast('.')
                .ifBlank { displayName }

            val finalTitle = if (mediaType == LocalMediaType.AUDIO && metaTitle.isNotBlank()) {
                metaTitle
            } else {
                cleanFileName
            }

            val finalSubtitle = when {
                artist.isNotBlank() -> artist
                mediaType == LocalMediaType.AUDIO -> "Phone Audio (${extensionLabel(displayName, "MP3")})"
                else -> "Phone Video (${extensionLabel(displayName, "MP4")})"
            }

            val uriString = uri.toString()
            entities.add(
                LocalMediaEntity(
                    id = stableUriId(uriString),
                    uriString = uriString,
                    title = finalTitle,
                    subtitle = finalSubtitle,
                    mediaTypeKey = mediaType.key,
                    mimeType = mimeType.ifBlank {
                        if (mediaType == LocalMediaType.AUDIO) "audio/mpeg" else "video/mp4"
                    },
                    durationMs = durationMs,
                    sizeBytes = sizeBytes,
                    addedAt = now,
                    lastPlayedAt = 0L
                )
            )
        }

        if (entities.isNotEmpty()) {
            localMediaDao.upsertAll(entities)
        }
        entities.map { it.id }
    }

    suspend fun recordPlayed(id: String) = withContext(Dispatchers.IO) {
        localMediaDao.updateLastPlayed(id, System.currentTimeMillis())
    }

    suspend fun removeItem(id: String) = withContext(Dispatchers.IO) {
        localMediaDao.deleteById(id)
    }

    private fun extensionLabel(fileName: String, fallback: String): String {
        val ext = fileName.substringAfterLast('.', "").uppercase()
        return if (ext.length in 2..5) ext else fallback
    }

    private fun stableUriId(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
