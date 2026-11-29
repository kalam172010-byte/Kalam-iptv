package com.example.data.repository

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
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

    companion object {
        fun requiredPermissions(): Array<String> {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                )
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_IMAGES
                )
                else -> arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            }
        }

        fun hasMediaPermission(context: Context): Boolean {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                    isGranted(context, Manifest.permission.READ_MEDIA_VIDEO) ||
                        isGranted(context, Manifest.permission.READ_MEDIA_AUDIO) ||
                        isGranted(context, Manifest.permission.READ_MEDIA_IMAGES) ||
                        isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    isGranted(context, Manifest.permission.READ_MEDIA_VIDEO) ||
                        isGranted(context, Manifest.permission.READ_MEDIA_AUDIO) ||
                        isGranted(context, Manifest.permission.READ_MEDIA_IMAGES)
                }
                else -> {
                    isGranted(context, Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }
        }

        private fun isGranted(context: Context, permission: String): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    val allLocalMedia: Flow<List<LocalMediaItem>> = localMediaDao.observeAllLocalMedia().map { list ->
        list.map { it.toDomain() }
    }

    fun hasPermission(): Boolean = hasMediaPermission(context)

    /**
     * Automatically scans the device's MediaStore for all MP4/videos, MP3/audio files,
     * and Photos without requiring the user to manually import files one by one.
     */
    suspend fun scanDeviceMedia(): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()

        val discovered = LinkedHashMap<String, LocalMediaEntity>()

        queryDeviceVideos().forEach { entity ->
            discovered[entity.id] = entity
        }
        queryDeviceAudio().forEach { entity ->
            discovered[entity.id] = entity
        }
        queryDevicePhotos().forEach { entity ->
            discovered[entity.id] = entity
        }

        val finalEntities = discovered.values.toList()
        localMediaDao.clearAll()
        if (finalEntities.isNotEmpty()) {
            localMediaDao.upsertAll(finalEntities)
        }
        finalEntities.map { it.toDomain() }
    }

    private fun queryDeviceVideos(): List<LocalMediaEntity> {
        val list = mutableListOf<LocalMediaEntity>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

        try {
            resolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val displayName = if (nameCol != -1) cursor.getString(nameCol).orEmpty() else ""
                    val rawTitle = if (titleCol != -1) cursor.getString(titleCol).orEmpty() else ""
                    val durationMs = if (durCol != -1) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val sizeBytes = if (sizeCol != -1) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateModifiedSec = if (dateCol != -1) cursor.getLong(dateCol) else 0L
                    val mimeType = if (mimeCol != -1) cursor.getString(mimeCol).orEmpty() else "video/mp4"
                    val bucket = if (bucketCol != -1) cursor.getString(bucketCol).orEmpty() else ""

                    val title = displayName.substringBeforeLast('.').ifBlank {
                        rawTitle.ifBlank { "Video $id" }
                    }
                    val subtitle = bucket.ifBlank { "Phone Video" }
                    val uriString = contentUri.toString()

                    list.add(
                        LocalMediaEntity(
                            id = stableUriId(uriString),
                            uriString = uriString,
                            title = title,
                            subtitle = subtitle,
                            mediaTypeKey = LocalMediaType.VIDEO.key,
                            mimeType = mimeType.ifBlank { "video/mp4" },
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            addedAt = if (dateModifiedSec > 0L) dateModifiedSec * 1000L else System.currentTimeMillis(),
                            lastPlayedAt = 0L
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission for video not granted or provider unavailable
        }
        return list
    }

    private fun queryDeviceAudio(): List<LocalMediaEntity> {
        val list = mutableListOf<LocalMediaEntity>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.MIME_TYPE
        )

        val selection = "${MediaStore.Audio.Media.SIZE} > 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

        try {
            resolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val displayName = if (nameCol != -1) cursor.getString(nameCol).orEmpty() else ""
                    val rawTitle = if (titleCol != -1) cursor.getString(titleCol).orEmpty() else ""
                    val artist = if (artistCol != -1) cursor.getString(artistCol).orEmpty() else ""
                    val durationMs = if (durCol != -1) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val sizeBytes = if (sizeCol != -1) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateModifiedSec = if (dateCol != -1) cursor.getLong(dateCol) else 0L
                    val mimeType = if (mimeCol != -1) cursor.getString(mimeCol).orEmpty() else "audio/mpeg"

                    val cleanName = displayName.substringBeforeLast('.').ifBlank { rawTitle }
                    val title = cleanName.ifBlank { "Audio $id" }
                    val cleanArtist = artist.takeIf {
                        it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true)
                    } ?: "Phone Audio"
                    val uriString = contentUri.toString()

                    list.add(
                        LocalMediaEntity(
                            id = stableUriId(uriString),
                            uriString = uriString,
                            title = title,
                            subtitle = cleanArtist,
                            mediaTypeKey = LocalMediaType.AUDIO.key,
                            mimeType = mimeType.ifBlank { "audio/mpeg" },
                            durationMs = durationMs,
                            sizeBytes = sizeBytes,
                            addedAt = if (dateModifiedSec > 0L) dateModifiedSec * 1000L else System.currentTimeMillis(),
                            lastPlayedAt = 0L
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission for audio not granted or provider unavailable
        }
        return list
    }

    private fun queryDevicePhotos(): List<LocalMediaEntity> {
        val list = mutableListOf<LocalMediaEntity>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.TITLE,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_MODIFIED,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )

        val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"

        try {
            resolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.Images.Media.TITLE)
                val sizeCol = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val displayName = if (nameCol != -1) cursor.getString(nameCol).orEmpty() else ""
                    val rawTitle = if (titleCol != -1) cursor.getString(titleCol).orEmpty() else ""
                    val sizeBytes = if (sizeCol != -1) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateModifiedSec = if (dateCol != -1) cursor.getLong(dateCol) else 0L
                    val mimeType = if (mimeCol != -1) cursor.getString(mimeCol).orEmpty() else "image/jpeg"
                    val bucket = if (bucketCol != -1) cursor.getString(bucketCol).orEmpty() else ""

                    val title = displayName.substringBeforeLast('.').ifBlank {
                        rawTitle.ifBlank { "Photo $id" }
                    }
                    val subtitle = bucket.ifBlank { "Phone Photos" }
                    val uriString = contentUri.toString()

                    list.add(
                        LocalMediaEntity(
                            id = stableUriId(uriString),
                            uriString = uriString,
                            title = title,
                            subtitle = subtitle,
                            mediaTypeKey = LocalMediaType.PHOTO.key,
                            mimeType = mimeType.ifBlank { "image/jpeg" },
                            durationMs = 0L,
                            sizeBytes = sizeBytes,
                            addedAt = if (dateModifiedSec > 0L) dateModifiedSec * 1000L else System.currentTimeMillis(),
                            lastPlayedAt = 0L
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission for photos not granted or provider unavailable
        }
        return list
    }

    suspend fun recordPlayed(id: String) = withContext(Dispatchers.IO) {
        localMediaDao.updateLastPlayed(id, System.currentTimeMillis())
    }

    private fun stableUriId(uriString: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uriString.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
