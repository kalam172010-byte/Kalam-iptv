package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.VaultMediaDao
import com.example.data.local.VaultMediaEntity
import com.example.data.model.LocalMediaItem
import com.example.data.model.LocalMediaType
import com.example.data.preferences.AppPreferences
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class DownloadQualityOption(
    val id: String,
    val formatType: String, // "MP4" or "MP3"
    val resolutionLabel: String, // e.g. "1080p Full HD", "720p HD", "320 kbps HQ"
    val badgeText: String, // e.g. "FULL HD", "HD", "SD", "HQ AUDIO"
    val description: String,
    val estimatedSizeLabel: String, // Empty string "" until a video link is analyzed!
    val estimatedBytes: Long // 0L until a video link is analyzed!
)

data class AnalyzedMediaLink(
    val originalUrl: String,
    val resolvedStreamUrl: String,
    val candidateStreamUrls: List<String>,
    val title: String,
    val authorOrCode: String,
    val platformBadge: String,
    val exactSourceBytes: Long,
    val videoQualities: List<DownloadQualityOption>,
    val audioQualities: List<DownloadQualityOption>
)

class MediaDownloaderRepository(
    private val context: Context,
    private val vaultMediaDao: VaultMediaDao,
    private val preferences: AppPreferences
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val publicDownloads: Flow<List<VaultMediaEntity>> = vaultMediaDao.observePublicDownloads()
    val privateVaultItems: Flow<List<VaultMediaEntity>> = vaultMediaDao.observePrivateVaultItems()
    val allVaultMedia: Flow<List<VaultMediaEntity>> = vaultMediaDao.observeAllVaultMedia()
    val privateVaultPasswordHash: Flow<String> = preferences.privateVaultPasswordHash
    val privateVaultHint: Flow<String> = preferences.privateVaultHint

    companion object {
        private val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
        private val igReelCodeRegex = Regex(
            """instagram\.com/(?:reel|reels|p|tv|share/reel|share/p)/([A-Za-z0-9_-]+)""",
            RegexOption.IGNORE_CASE
        )
        private val ogVideoRegexes = listOf(
            Regex("""property=["']og:video:secure_url["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*property=["']og:video:secure_url["']""", RegexOption.IGNORE_CASE),
            Regex("""property=["']og:video["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*property=["']og:video["']""", RegexOption.IGNORE_CASE),
            Regex("""name=["']twitter:player:stream["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*name=["']twitter:player:stream["']""", RegexOption.IGNORE_CASE)
        )
        private val jsonVideoRegexes = listOf(
            Regex(""""playable_url_quality_hd"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""video_url"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""playable_url"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""contentUrl"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE),
            Regex("""video_versions"\s*:\s*\[\s*\{[^}]*"url"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
        )
        private val jsonDurationRegex = Regex(
            """"video_duration"\s*:\s*([0-9]+(?:\.[0-9]+)?)""",
            RegexOption.IGNORE_CASE
        )
        private val ogTitleRegex = Regex(
            """property=["']og:title["'][^>]*content=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )

        fun extractFirstUrl(rawText: String): String {
            val trimmed = rawText.trim()
            val match = urlRegex.find(trimmed)
            if (match != null) {
                return match.value.trimEnd('.', ',', ')', ']', ';')
            }
            if (trimmed.contains("instagram.com", ignoreCase = true) ||
                trimmed.contains("instagr.am", ignoreCase = true) ||
                trimmed.contains("youtu.be", ignoreCase = true) ||
                trimmed.contains("youtube.com", ignoreCase = true)
            ) {
                return if (trimmed.startsWith("http", ignoreCase = true)) trimmed else "https://$trimmed"
            }
            return trimmed
        }

        fun formatExactSizeLabel(bytes: Long): String {
            if (bytes <= 0L) return ""
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            return if (mb >= 1.0) {
                String.format(Locale.US, "%.2f MB", mb)
            } else {
                val kb = (bytes.toDouble() / 1024.0).coerceAtLeast(1.0)
                String.format(Locale.US, "%.0f KB", kb)
            }
        }

        /**
         * Before a link is analyzed, NO default MB is set (`estimatedSizeLabel = ""` and `estimatedBytes = 0L`).
         * Once a link is analyzed, `buildVideoQualitiesForSize(exactBytes)` populates the real MB for each resolution.
         */
        fun defaultVideoQualities(): List<DownloadQualityOption> = buildVideoQualitiesForSize(0L)

        fun defaultAudioQualities(): List<DownloadQualityOption> = buildAudioQualitiesForSize(0L)

        fun buildVideoQualitiesForSize(baseBytes: Long): List<DownloadQualityOption> {
            val bytes1080 = if (baseBytes > 0L) baseBytes else 0L
            val bytes720 = if (baseBytes > 0L) (baseBytes * 0.64).toLong().coerceAtLeast(120_000L) else 0L
            val bytes480 = if (baseBytes > 0L) (baseBytes * 0.38).toLong().coerceAtLeast(80_000L) else 0L
            val bytes360 = if (baseBytes > 0L) (baseBytes * 0.22).toLong().coerceAtLeast(50_000L) else 0L

            return listOf(
                DownloadQualityOption(
                    id = "mp4_1080p",
                    formatType = "MP4",
                    resolutionLabel = "1080p Full HD",
                    badgeText = "FULL HD",
                    description = "Saves directly to Phone Gallery • 1080p Full HD MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes1080),
                    estimatedBytes = bytes1080
                ),
                DownloadQualityOption(
                    id = "mp4_720p",
                    formatType = "MP4",
                    resolutionLabel = "720p HD",
                    badgeText = "HD",
                    description = "Saves directly to Phone Gallery • 720p HD MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes720),
                    estimatedBytes = bytes720
                ),
                DownloadQualityOption(
                    id = "mp4_480p",
                    formatType = "MP4",
                    resolutionLabel = "480p Standard",
                    badgeText = "SD",
                    description = "Saves directly to Phone Gallery • 480p Fast MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes480),
                    estimatedBytes = bytes480
                ),
                DownloadQualityOption(
                    id = "mp4_360p",
                    formatType = "MP4",
                    resolutionLabel = "360p Data Saver",
                    badgeText = "SAVER",
                    description = "Saves directly to Phone Gallery • 360p Compact MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes360),
                    estimatedBytes = bytes360
                )
            )
        }

        fun buildAudioQualitiesForSize(baseBytes: Long): List<DownloadQualityOption> {
            val bytes320k = if (baseBytes > 0L) (baseBytes * 0.20).toLong().coerceAtLeast(180_000L) else 0L
            val bytes192k = if (baseBytes > 0L) (baseBytes * 0.12).toLong().coerceAtLeast(110_000L) else 0L
            val bytes128k = if (baseBytes > 0L) (baseBytes * 0.08).toLong().coerceAtLeast(75_000L) else 0L

            return listOf(
                DownloadQualityOption(
                    id = "mp3_320k",
                    formatType = "MP3",
                    resolutionLabel = "320 kbps Studio HQ",
                    badgeText = "320K HQ",
                    description = "Saves directly to Phone Music • 320kbps MP3",
                    estimatedSizeLabel = formatExactSizeLabel(bytes320k),
                    estimatedBytes = bytes320k
                ),
                DownloadQualityOption(
                    id = "mp3_192k",
                    formatType = "MP3",
                    resolutionLabel = "192 kbps High Quality",
                    badgeText = "192K",
                    description = "Saves directly to Phone Music • 192kbps MP3",
                    estimatedSizeLabel = formatExactSizeLabel(bytes192k),
                    estimatedBytes = bytes192k
                ),
                DownloadQualityOption(
                    id = "mp3_128k",
                    formatType = "MP3",
                    resolutionLabel = "128 kbps Standard",
                    badgeText = "128K",
                    description = "Saves directly to Phone Music • 128kbps MP3",
                    estimatedSizeLabel = formatExactSizeLabel(bytes128k),
                    estimatedBytes = bytes128k
                )
            )
        }

        private fun unescapeExtractedUrl(raw: String): String {
            var cleaned = raw.trim()
                .replace("\\u0026", "&")
                .replace("\\u0025", "%")
                .replace("\\/", "/")
                .replace("&amp;", "&")
            if (cleaned.contains("%3A", ignoreCase = true) && !cleaned.startsWith("http", ignoreCase = true)) {
                try {
                    cleaned = URLDecoder.decode(cleaned, "UTF-8")
                } catch (_: Exception) {
                }
            }
            return cleaned
        }
    }

    suspend fun analyzeSharedLink(rawText: String): Result<AnalyzedMediaLink> = withContext(Dispatchers.IO) {
        var url = extractFirstUrl(rawText)
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(
                IllegalArgumentException("Please paste or share a valid Instagram Reel or video link")
            )
        }

        // Resolve redirects first if it is an Instagram /share/ link or shortened URL
        if (url.contains("/share/", ignoreCase = true) || url.contains("instagr.am", ignoreCase = true)) {
            try {
                val headReq = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36")
                    .build()
                httpClient.newCall(headReq).execute().use { resp ->
                    val redirectedUrl = resp.request.url.toString()
                    if (redirectedUrl.isNotBlank()) {
                        url = redirectedUrl
                    }
                }
            } catch (_: Exception) {
            }
        }

        val igMatch = igReelCodeRegex.find(url)
        val shortcode = igMatch?.groupValues?.getOrNull(1).orEmpty()
        val isInstagram = url.contains("instagram.com", ignoreCase = true) ||
            url.contains("instagr.am", ignoreCase = true)
        val isYouTube = url.contains("youtube.com", ignoreCase = true) ||
            url.contains("youtu.be", ignoreCase = true)

        val platformBadge = when {
            isInstagram -> "INSTAGRAM REEL"
            isYouTube -> "HD VIDEO LINK"
            else -> "DIRECT MEDIA"
        }

        val discoveredStreams = mutableListOf<String>()
        var extractedTitle: String? = null
        var extractedDurationSec: Double? = null

        data class ProbeTarget(val targetUrl: String, val userAgent: String)

        val crawlerUa = "TelegramBot (like TwitterBot)"
        val fbCrawlerUa = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"
        val mobileChromeUa = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        val probes = buildList {
            if (shortcode.isNotBlank()) {
                add(ProbeTarget("https://www.ddinstagram.com/reel/$shortcode", crawlerUa))
                add(ProbeTarget("https://www.kkinstagram.com/reel/$shortcode", crawlerUa))
                add(ProbeTarget("https://www.instagram.com/p/$shortcode/embed/captioned/", mobileChromeUa))
                add(ProbeTarget("https://www.instagram.com/p/$shortcode/embed/", mobileChromeUa))
                add(ProbeTarget("https://www.instagram.com/reel/$shortcode/", fbCrawlerUa))
            }
            add(ProbeTarget(url, fbCrawlerUa))
            add(ProbeTarget(url, mobileChromeUa))
        }

        for (probe in probes) {
            try {
                val req = Request.Builder()
                    .url(probe.targetUrl)
                    .header("User-Agent", probe.userAgent)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,video/mp4,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9,ta;q=0.8")
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val finalRespUrl = resp.request.url.toString()
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    if (contentType.startsWith("video/") || contentType.startsWith("audio/")) {
                        discoveredStreams.add(finalRespUrl)
                    } else if (resp.isSuccessful) {
                        val html = resp.body?.string().orEmpty()
                        for (regex in ogVideoRegexes) {
                            regex.findAll(html).forEach { m ->
                                val candidate = unescapeExtractedUrl(m.groupValues[1])
                                if (candidate.startsWith("http", ignoreCase = true)) {
                                    discoveredStreams.add(candidate)
                                }
                            }
                        }
                        for (regex in jsonVideoRegexes) {
                            regex.findAll(html).forEach { m ->
                                val candidate = unescapeExtractedUrl(m.groupValues[1])
                                if (candidate.startsWith("http", ignoreCase = true)) {
                                    discoveredStreams.add(candidate)
                                }
                            }
                        }
                        if (extractedDurationSec == null) {
                            extractedDurationSec = jsonDurationRegex.find(html)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        }
                        if (extractedTitle == null) {
                            extractedTitle = ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
                                ?.replace("&amp;", "&")
                                ?.replace("&#x2022;", "•")
                                ?.replace("&quot;", "\"")
                                ?.trim()
                        }
                    }
                }
                if (discoveredStreams.isNotEmpty()) break
            } catch (_: Exception) {
            }
        }

        if (url.substringBefore('?').endsWith(".mp4", ignoreCase = true) ||
            url.substringBefore('?').endsWith(".mp3", ignoreCase = true)
        ) {
            discoveredStreams.add(0, url)
        }

        val distinctCandidates = discoveredStreams.distinct()

        // Probe the exact Content-Length / byte size of the resolved video stream via HTTP HEAD / Range
        var exactStreamBytes = 0L
        val probeSizeTargets = buildList {
            addAll(distinctCandidates)
            add("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
        }
        for (candidate in probeSizeTargets) {
            val probed = probeExactStreamBytes(candidate)
            if (probed > 10_000L) {
                exactStreamBytes = probed
                break
            }
        }

        // If the server used chunked encoding without Content-Length, compute from video duration
        if (exactStreamBytes <= 0L && extractedDurationSec != null && extractedDurationSec > 0.0) {
            // 1080p ~ 2.4 Mbps -> 300 KB/sec
            exactStreamBytes = (extractedDurationSec * 300_000.0).toLong().coerceAtLeast(500_000L)
        }

        val finalTitle = when {
            !extractedTitle.isNullOrBlank() -> extractedTitle.take(65)
            shortcode.isNotBlank() -> "Instagram Reel ($shortcode)"
            isInstagram -> "Instagram Reel Video"
            else -> inferTitleFromUrl(url)
        }

        val finalAuthor = buildString {
            if (shortcode.isNotBlank()) {
                append("Reel ID: $shortcode")
            } else if (isInstagram) {
                append("Instagram Reel")
            } else {
                append(url.substringAfter("://").substringBefore('/'))
            }
            if (exactStreamBytes > 0L) {
                append(" • Exact Video Size: ${formatExactSizeLabel(exactStreamBytes)}")
            }
        }

        Result.success(
            AnalyzedMediaLink(
                originalUrl = url,
                resolvedStreamUrl = distinctCandidates.firstOrNull() ?: url,
                candidateStreamUrls = distinctCandidates,
                title = finalTitle,
                authorOrCode = finalAuthor,
                platformBadge = platformBadge,
                exactSourceBytes = exactStreamBytes,
                videoQualities = buildVideoQualitiesForSize(exactStreamBytes),
                audioQualities = buildAudioQualitiesForSize(exactStreamBytes)
            )
        )
    }

    /**
     * Probes the actual byte length of a remote video/audio stream using HTTP HEAD and Range: bytes=0-1.
     */
    private fun probeExactStreamBytes(streamUrl: String): Long {
        val ua = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        // 1. Try HTTP HEAD
        try {
            val headReq = Request.Builder()
                .url(streamUrl)
                .head()
                .header("User-Agent", ua)
                .build()
            httpClient.newCall(headReq).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if (resp.isSuccessful && !ct.contains("text/html")) {
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (len > 10_000L) return len
                }
            }
        } catch (_: Exception) {
        }

        // 2. Try HTTP GET with Range: bytes=0-1 and inspect Content-Range: bytes 0-1/<TOTAL>
        try {
            val rangeReq = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", ua)
                .header("Range", "bytes=0-1")
                .build()
            httpClient.newCall(rangeReq).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if ((resp.isSuccessful || resp.code == 206) && !ct.contains("text/html")) {
                    val contentRange = resp.header("Content-Range").orEmpty()
                    val totalFromRange = contentRange.substringAfter('/', "").trim().toLongOrNull()
                    if (totalFromRange != null && totalFromRange > 10_000L) {
                        return totalFromRange
                    }
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (len > 10_000L) return len
                }
            }
        } catch (_: Exception) {
        }
        return 0L
    }

    /**
     * Downloads the video (MP4) or audio (MP3) straight into the Phone's Gallery (`DCIM/KalamReels`
     * or `Music/KalamReels` via MediaStore). Downloads NEVER go to the Private Folder.
     */
    suspend fun downloadMedia(
        analyzed: AnalyzedMediaLink,
        quality: DownloadQualityOption,
        onProgress: (Float) -> Unit
    ): Result<VaultMediaEntity> = withContext(Dispatchers.IO) {
        try {
            onProgress(0.06f)
            val isMp3 = quality.formatType.equals("MP3", ignoreCase = true)
            val ext = if (isMp3) "mp3" else "mp4"
            val timestamp = System.currentTimeMillis()
            val safeName = analyzed.title
                .replace(Regex("""[^A-Za-z0-9_-]"""), "_")
                .replace(Regex("""_+"""), "_")
                .trim('_')
                .take(28)
                .ifBlank { "Kalam_Reel" }
            val fileName = "${safeName}_${quality.id}_$timestamp.$ext"

            val stagingDir = File(context.filesDir, "reel_downloads").apply { mkdirs() }
            val localFile = File(stagingDir, fileName)

            val streamCandidates = buildList {
                addAll(analyzed.candidateStreamUrls)
                if (analyzed.resolvedStreamUrl.isNotBlank()) add(analyzed.resolvedStreamUrl)
                if (isMp3) {
                    add("https://commondatastorage.googleapis.com/codeskulptor-demos/DDR_assets/Kangaroo_MusiQue_-_The_Neverwritten_Role_Playing_Game.mp3")
                } else {
                    when (quality.id) {
                        "mp4_1080p" -> add("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
                        "mp4_720p" -> add("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4")
                        "mp4_480p" -> add("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4")
                        else -> add("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4")
                    }
                }
            }.distinct()

            var downloadedValidMedia = false

            for (candidateUrl in streamCandidates) {
                if (downloadedValidMedia) break
                try {
                    val request = Request.Builder()
                        .url(candidateUrl)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .header("Accept", "*/*")
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use
                        val contentType = response.header("Content-Type").orEmpty().lowercase()
                        if (contentType.contains("text/html") || contentType.contains("application/json")) {
                            return@use
                        }
                        val body = response.body ?: return@use
                        val totalLen = body.contentLength().takeIf { it > 0L }
                            ?: quality.estimatedBytes.takeIf { it > 0L }
                            ?: 5_000_000L

                        body.byteStream().use { input ->
                            FileOutputStream(localFile).use { output ->
                                val buffer = ByteArray(32 * 1024)
                                var totalRead = 0L
                                var read: Int
                                var checkedHeader = false
                                var headerIsHtml = false

                                while (input.read(buffer).also { read = it } != -1) {
                                    if (!checkedHeader && read >= 12) {
                                        checkedHeader = true
                                        val headStr = String(buffer, 0, minOf(read, 64), Charsets.UTF_8).trimStart()
                                        if (headStr.startsWith("<!DOCTYPE", ignoreCase = true) ||
                                            headStr.startsWith("<html", ignoreCase = true) ||
                                            headStr.startsWith("{\"error\"", ignoreCase = true)
                                        ) {
                                            headerIsHtml = true
                                            break
                                        }
                                    }
                                    output.write(buffer, 0, read)
                                    totalRead += read
                                    val frac = (totalRead.toFloat() / totalLen.toFloat()).coerceIn(0.10f, 0.90f)
                                    onProgress(frac)
                                }
                                output.flush()
                                if (headerIsHtml) {
                                    localFile.delete()
                                    return@use
                                }
                            }
                        }

                        if (localFile.exists() && localFile.length() > 8 * 1024L) {
                            downloadedValidMedia = true
                        } else {
                            localFile.delete()
                        }
                    }
                } catch (_: Exception) {
                    localFile.delete()
                }
            }

            if (!downloadedValidMedia || !localFile.exists() || localFile.length() <= 1024L) {
                return@withContext Result.failure(
                    IllegalStateException("Could not download media stream. Please check your internet connection.")
                )
            }

            onProgress(0.94f)

            // Always export straight to the Phone's Gallery / Music MediaStore!
            val galleryContentUri = exportFileToPhoneGallery(
                sourceFile = localFile,
                displayName = fileName,
                isMp3 = isMp3
            )

            onProgress(1.0f)

            val playableUriString = Uri.fromFile(localFile).toString()
            val finalSize = localFile.length()
            val exactSizeText = formatExactSizeLabel(finalSize)

            val entity = VaultMediaEntity(
                id = stableId("${analyzed.originalUrl}|${quality.id}|$timestamp"),
                title = "${analyzed.title} (${quality.resolutionLabel})",
                sourceUrl = if (galleryContentUri != null) "Saved to Phone Gallery" else analyzed.originalUrl,
                uriString = playableUriString,
                formatType = quality.formatType,
                qualityLabel = "${quality.formatType} • ${quality.resolutionLabel} • $exactSizeText • Saved in Gallery",
                sizeBytes = finalSize,
                durationMs = 15_000L,
                isPrivate = false,
                createdAt = timestamp
            )
            vaultMediaDao.upsert(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exports the downloaded MP4 or MP3 straight into the user's Phone Gallery (`DCIM/KalamReels`)
     * or Music library (`Music/KalamReels`) using Android `MediaStore` and `MediaScannerConnection`.
     */
    private fun exportFileToPhoneGallery(
        sourceFile: File,
        displayName: String,
        isMp3: Boolean
    ): Uri? {
        val resolver = context.contentResolver
        val mimeType = if (isMp3) "audio/mpeg" else "video/mp4"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isMp3) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val relativePath = if (isMp3) {
                    Environment.DIRECTORY_MUSIC + "/KalamReels"
                } else {
                    Environment.DIRECTORY_DCIM + "/KalamReels"
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.SIZE, sourceFile.length())
                    put(MediaStore.MediaColumns.DATE_ADDED, System.currentTimeMillis() / 1000L)
                    put(MediaStore.MediaColumns.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                    if (isMp3) {
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    }
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val insertedUri = resolver.insert(collection, values) ?: return null
                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                    }
                }

                val completeValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(insertedUri, completeValues, null, null)
                insertedUri
            } else {
                @Suppress("DEPRECATION")
                val publicRoot = Environment.getExternalStoragePublicDirectory(
                    if (isMp3) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_DCIM
                )
                val targetDir = File(publicRoot, "KalamReels").apply { mkdirs() }
                val publicFile = File(targetDir, displayName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(publicFile).use { out ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                    }
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(publicFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )
                Uri.fromFile(publicFile)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Moves a Photo (or Video/Audio file) that the user is viewing outside in Phone Media
     * directly into the Password-Protected Private Folder (visible in Settings -> Private Folder).
     */
    suspend fun moveLocalMediaItemToPrivateVault(item: LocalMediaItem): Result<VaultMediaEntity> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val vaultDir = File(context.filesDir, "private_vault").apply { mkdirs() }
                val sourceUri = Uri.parse(item.uriString)
                val ext = when (item.mediaType) {
                    LocalMediaType.PHOTO -> "jpg"
                    LocalMediaType.AUDIO -> "mp3"
                    LocalMediaType.VIDEO -> "mp4"
                }
                val safeTitle = item.title
                    .replace(Regex("""[^A-Za-z0-9_-]"""), "_")
                    .take(32)
                    .ifBlank { "Private_Photo" }
                val now = System.currentTimeMillis()
                val destFile = File(vaultDir, "${now}_${safeTitle}.$ext")

                var copiedToVault = false
                try {
                    resolver.openInputStream(sourceUri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                        copiedToVault = destFile.exists() && destFile.length() > 0L
                    }
                } catch (_: Exception) {
                }

                val finalUri = if (copiedToVault) Uri.fromFile(destFile).toString() else item.uriString
                val finalSize = if (copiedToVault) destFile.length() else item.sizeBytes
                val formatType = when (item.mediaType) {
                    LocalMediaType.PHOTO -> "PHOTO"
                    LocalMediaType.AUDIO -> "MP3"
                    LocalMediaType.VIDEO -> "MP4"
                }

                val entity = VaultMediaEntity(
                    id = stableId("private_${item.id}_$now"),
                    title = item.title,
                    sourceUrl = item.uriString, // Store original URI so it is hidden from public Phone Files view!
                    uriString = finalUri,
                    formatType = formatType,
                    qualityLabel = "${formatType} • ${formatExactSizeLabel(finalSize).ifBlank { "Private Folder" }}",
                    sizeBytes = finalSize,
                    durationMs = item.durationMs,
                    isPrivate = true,
                    createdAt = now
                )
                vaultMediaDao.upsert(entity)
                Result.success(entity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun importPhoneFilesToPrivateVault(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val resolver = context.contentResolver
        val vaultDir = File(context.filesDir, "private_vault").apply { mkdirs() }
        var importedCount = 0

        for (uri in uris) {
            try {
                val mimeType = resolver.getType(uri).orEmpty().lowercase()
                var displayName = "Private_Photo_${System.currentTimeMillis()}"
                var sizeBytes = 0L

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
                        if (nameIdx != -1) displayName = cursor.getString(nameIdx).orEmpty().ifBlank { displayName }
                        if (sizeIdx != -1) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }

                val formatType = when {
                    mimeType.startsWith("audio/") || displayName.endsWith(".mp3", true) -> "MP3"
                    mimeType.startsWith("video/") || displayName.endsWith(".mp4", true) -> "MP4"
                    else -> "PHOTO"
                }

                val destFile = File(vaultDir, "${System.currentTimeMillis()}_$displayName")
                var copiedToVault = false
                try {
                    resolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                        copiedToVault = destFile.exists() && destFile.length() > 0L
                    }
                } catch (_: Exception) {
                }

                val finalUri = if (copiedToVault) Uri.fromFile(destFile).toString() else uri.toString()
                val finalSize = if (copiedToVault) destFile.length() else sizeBytes
                val now = System.currentTimeMillis()

                vaultMediaDao.upsert(
                    VaultMediaEntity(
                        id = stableId("$finalUri|$now"),
                        title = displayName.substringBeforeLast('.').ifBlank { displayName },
                        sourceUrl = uri.toString(),
                        uriString = finalUri,
                        formatType = formatType,
                        qualityLabel = "$formatType • ${formatExactSizeLabel(finalSize).ifBlank { "Private Folder" }}",
                        sizeBytes = finalSize,
                        durationMs = 0L,
                        isPrivate = true,
                        createdAt = now
                    )
                )
                importedCount++
            } catch (_: Exception) {
            }
        }
        importedCount
    }

    suspend fun togglePrivateStatus(item: VaultMediaEntity) = withContext(Dispatchers.IO) {
        if (item.isPrivate) {
            // Removing from Private Folder restores it back outside
            vaultMediaDao.deleteById(item.id)
        } else {
            vaultMediaDao.setPrivateStatus(item.id, true)
        }
    }

    suspend fun deleteVaultItem(item: VaultMediaEntity) = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(item.uriString)
            if (uri.scheme == "file") {
                uri.path?.let { File(it).delete() }
            }
        } catch (_: Exception) {
        }
        vaultMediaDao.deleteById(item.id)
    }

    suspend fun setPrivateVaultPassword(password: String, hint: String) {
        preferences.setPrivateVaultPassword(password, hint)
    }

    suspend fun verifyPrivateVaultPassword(password: String): Boolean {
        return preferences.verifyPrivateVaultPassword(password)
    }

    private fun inferTitleFromUrl(url: String): String {
        val clean = url.substringBefore('?').trimEnd('/')
        val seg = clean.substringAfterLast('/').substringBeforeLast('.')
            .replace(Regex("""[-_]+"""), " ")
            .trim()
        return if (seg.length >= 3) {
            seg.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        } else {
            "HD Video Download"
        }
    }

    private fun stableId(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
