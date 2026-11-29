package com.example.data.repository

import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelUserStateEntity
import com.example.data.model.Channel
import com.example.data.parser.M3uParser
import com.example.data.parser.ParsedM3uChannel
import com.example.data.preferences.AppPreferences
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class IptvRepository(
    private val channelDao: ChannelDao,
    private val preferences: AppPreferences,
    private val httpClient: OkHttpClient = defaultHttpClient()
) {

    companion object {
        const val TAMIL_M3U_URL = AppPreferences.DEFAULT_TAMIL_M3U_URL

        private val TAMIL_M3U_MIRRORS = listOf(
            "https://iptv-org.github.io/iptv/languages/tam.m3u",
            "https://cdn.jsdelivr.net/gh/iptv-org/iptv@gh-pages/languages/tam.m3u",
            "https://fastly.jsdelivr.net/gh/iptv-org/iptv@gh-pages/languages/tam.m3u"
        )

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        internal fun isPlaylistContentType(contentType: String): Boolean {
            val lower = contentType.lowercase()
            return lower.contains("mpegurl") ||
                lower.contains("m3u") ||
                lower.contains("text/") ||
                lower.contains("octet-stream")
        }

        internal fun isBinaryMediaStream(contentType: String, url: String): Boolean {
            val lowerUrl = url.lowercase().substringBefore('?')
            if (lowerUrl.endsWith(".m3u") || lowerUrl.endsWith(".m3u8")) {
                return false
            }
            val lowerType = contentType.lowercase()
            if (isPlaylistContentType(lowerType)) {
                return false
            }
            return lowerType.startsWith("video/") || lowerType.startsWith("audio/")
        }
    }

    val allChannels: Flow<List<Channel>> = channelDao.observeAllChannels().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteChannels: Flow<List<Channel>> = channelDao.observeFavoriteChannels().map { list ->
        list.map { it.toDomain() }
    }

    val recentlyWatchedChannels: Flow<List<Channel>> = channelDao.observeRecentlyWatched().map { list ->
        list.map { it.toDomain() }
    }

    val themeMode: Flow<AppThemeMode> = preferences.themeMode
    val lastSyncedAt: Flow<Long> = preferences.lastSyncedAt
    val activeStreamingUrl: Flow<String> = preferences.streamingUrl
    val customStreamTitle: Flow<String> = preferences.customStreamTitle

    suspend fun hasCachedChannels(): Boolean = withContext(Dispatchers.IO) {
        channelDao.deleteInvalidPlaylistChannels()
        channelDao.countChannels() > 0
    }

    suspend fun updateStreamingLinkAndLoad(
        rawUrl: String,
        customTitle: String = ""
    ): Result<Int> = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeInputUrl(rawUrl)
        if (!normalizedUrl.startsWith("http://", ignoreCase = true) &&
            !normalizedUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(
                IllegalArgumentException("Please enter a valid http:// or https:// streaming link")
            )
        }

        val loadResult = fetchAndSaveFromUrl(
            targetUrl = normalizedUrl,
            customTitle = customTitle
        )
        if (loadResult.isSuccess) {
            preferences.setStreamingSource(normalizedUrl, customTitle)
        }
        loadResult
    }

    suspend fun refreshPlaylist(): Result<Int> = withContext(Dispatchers.IO) {
        channelDao.deleteInvalidPlaylistChannels()
        val activeUrl = preferences.getActiveStreamingUrl()
        val savedTitle = preferences.getCustomStreamTitle()
        fetchAndSaveFromUrl(targetUrl = activeUrl, customTitle = savedTitle)
    }

    private suspend fun fetchAndSaveFromUrl(
        targetUrl: String,
        customTitle: String
    ): Result<Int> {
        val candidateUrls = if (targetUrl.equals(TAMIL_M3U_URL, ignoreCase = true)) {
            TAMIL_M3U_MIRRORS
        } else {
            listOf(targetUrl)
        }

        var lastError: Exception? = null
        for (url in candidateUrls) {
            try {
                val parsedChannels = loadChannelsFromUrl(url, customTitle)
                if (parsedChannels.isNotEmpty()) {
                    val entities = parsedChannels.map { item ->
                        ChannelEntity(
                            id = item.id,
                            name = item.name,
                            streamUrl = item.streamUrl,
                            logoUrl = item.logoUrl,
                            rawGroup = item.rawGroup,
                            categoryKey = item.category.key,
                            userAgent = item.userAgent,
                            referrer = item.referrer
                        )
                    }

                    channelDao.replacePlaylist(entities)
                    preferences.setLastSyncedAt(System.currentTimeMillis())
                    return Result.success(entities.size)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        return Result.failure(
            lastError ?: IOException("No playable channels found at the provided link")
        )
    }

    private fun loadChannelsFromUrl(
        targetUrl: String,
        customTitle: String
    ): List<ParsedM3uChannel> {
        val lowerUrl = targetUrl.lowercase().substringBefore('?')

        // Direct binary media stream extensions (e.g. .ts, .mp4, .mp3, .mkv)
        if (lowerUrl.endsWith(".ts") ||
            lowerUrl.endsWith(".mp4") ||
            lowerUrl.endsWith(".mp3") ||
            lowerUrl.endsWith(".mkv")
        ) {
            return listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
        }

        val request = Request.Builder()
            .url(targetUrl)
            .header("User-Agent", "KalamIPTV/1.0 (Android)")
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (lowerUrl.endsWith(".m3u8")) {
                        return listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
                    }
                    throw IOException("Streaming server returned HTTP ${response.code}")
                }

                val contentType = response.header("Content-Type").orEmpty()
                // Note: .m3u playlists are commonly served as "audio/x-mpegurl" — never treat them as binary audio!
                if (isBinaryMediaStream(contentType, targetUrl)) {
                    return listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
                }

                val bodyText = response.body?.string().orEmpty().trim()
                if (bodyText.isBlank()) {
                    throw IOException("Received an empty response from the streaming link")
                }

                when {
                    // Case 1: An HLS master/chunklist manifest (.m3u8 live video stream)
                    isHlsStreamManifest(bodyText) -> {
                        listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
                    }

                    // Case 2: Standard M3U IPTV channel playlist (#EXTINF...)
                    else -> {
                        val parsed = M3uParser.parse(bodyText)
                        if (parsed.isNotEmpty()) {
                            parsed
                        } else if (lowerUrl.endsWith(".m3u")) {
                            throw IOException("No valid channels found inside this M3U playlist")
                        } else {
                            // Direct live stream URL without .m3u8 extension
                            listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            if (lowerUrl.endsWith(".m3u8")) {
                listOf(M3uParser.createDirectStreamChannel(targetUrl, customTitle))
            } else {
                throw e
            }
        }
    }

    private fun isHlsStreamManifest(content: String): Boolean {
        val hasHlsTags = content.contains("#EXT-X-TARGETDURATION", ignoreCase = true) ||
            content.contains("#EXT-X-STREAM-INF", ignoreCase = true) ||
            content.contains("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true)
        val hasIptvChannelMetadata = content.contains("tvg-", ignoreCase = true) ||
            content.contains("group-title=", ignoreCase = true)
        return hasHlsTags && !hasIptvChannelMetadata
    }

    private fun normalizeInputUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    suspend fun toggleFavorite(channelId: String) = withContext(Dispatchers.IO) {
        val current = channelDao.getUserState(channelId)
        val updated = if (current == null) {
            ChannelUserStateEntity(channelId = channelId, isFavorite = true, lastWatchedAt = 0L)
        } else {
            current.copy(isFavorite = !current.isFavorite)
        }
        channelDao.upsertUserState(updated)
    }

    suspend fun recordWatched(channelId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val current = channelDao.getUserState(channelId)
        val updated = if (current == null) {
            ChannelUserStateEntity(channelId = channelId, isFavorite = false, lastWatchedAt = now)
        } else {
            current.copy(lastWatchedAt = now)
        }
        channelDao.upsertUserState(updated)
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        channelDao.clearAllWatchHistory()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        preferences.setThemeMode(mode)
    }
}
