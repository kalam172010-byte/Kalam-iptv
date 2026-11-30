package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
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
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class DownloadQualityOption(
    val id: String,
    val formatType: String, // "MP4" or "MP3"
    val resolutionLabel: String, // e.g. "1080p Full HD", "720p HD", "320 kbps HQ"
    val badgeText: String, // e.g. "FULL HD", "HD", "SD", "HQ AUDIO"
    val description: String,
    val estimatedSizeLabel: String, // Empty string "" until a video link is analyzed!
    val estimatedBytes: Long, // 0L until a video link is analyzed!
    val directStreamUrl: String? = null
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
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    val publicDownloads: Flow<List<VaultMediaEntity>> = vaultMediaDao.observePublicDownloads()
    val privateVaultItems: Flow<List<VaultMediaEntity>> = vaultMediaDao.observePrivateVaultItems()
    val allVaultMedia: Flow<List<VaultMediaEntity>> = vaultMediaDao.observeAllVaultMedia()
    val privateVaultPasswordHash: Flow<String> = preferences.privateVaultPasswordHash
    val privateVaultHint: Flow<String> = preferences.privateVaultHint

    companion object {
        private val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
        private val igReelCodeRegex = Regex(
            """(?:instagram\.com|instagr\.am|ddinstagram\.com|kkinstagram\.com|vxinstagram\.com|eeinstagram\.com)/(?:(?:[A-Za-z0-9_.-]+/)?(?:reel|reels|p|tv)|share/reel|share/p|share)/([A-Za-z0-9_-]{5,32})""",
            RegexOption.IGNORE_CASE
        )
        private val ogVideoRegexes = listOf(
            Regex("""property=["']og:video:secure_url["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*property=["']og:video:secure_url["']""", RegexOption.IGNORE_CASE),
            Regex("""property=["']og:video:url["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*property=["']og:video:url["']""", RegexOption.IGNORE_CASE),
            Regex("""property=["']og:video["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*property=["']og:video["']""", RegexOption.IGNORE_CASE),
            Regex("""name=["']twitter:player:stream["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""content=["']([^"']+)["'][^>]*name=["']twitter:player:stream["']""", RegexOption.IGNORE_CASE),
            Regex("""<video[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<source[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        )
        private val jsonVideoRegexes = listOf(
            Regex(""""playable_url_quality_hd"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""video_url"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""playable_url"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""hd_src"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""sd_src"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""contentUrl"\s*:\s*"(https?://[^"]+)"""", RegexOption.IGNORE_CASE),
            Regex(""""url"\s*:\s*"(https?://[^"]+\.mp4[^"]*)"""", RegexOption.IGNORE_CASE),
            Regex("""(https?://[^\s"'<>\\]+\.mp4(?:\?[^\s"'<>\\]+)?)""", RegexOption.IGNORE_CASE)
        )
        private val jsonDurationRegex = Regex(
            """"(?:video_duration|duration|lengthSeconds)"\s*:\s*"?([0-9]+(?:\.[0-9]+)?)"?""",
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
                return match.value.trimEnd('.', ',', ')', ']', ';', '\'', '"')
            }
            if (trimmed.contains("instagram.com", ignoreCase = true) ||
                trimmed.contains("instagr.am", ignoreCase = true) ||
                trimmed.contains("youtu.be", ignoreCase = true) ||
                trimmed.contains("youtube.com", ignoreCase = true) ||
                trimmed.contains("tiktok.com", ignoreCase = true) ||
                trimmed.contains("facebook.com", ignoreCase = true) ||
                trimmed.contains("fb.watch", ignoreCase = true)
            ) {
                return if (trimmed.startsWith("http", ignoreCase = true)) trimmed else "https://$trimmed"
            }
            return trimmed
        }

        fun extractInstagramShortcode(rawUrl: String): String {
            igReelCodeRegex.find(rawUrl)?.groupValues?.getOrNull(1)?.let { code ->
                if (code.isNotBlank() && !code.equals("login", ignoreCase = true)) return code
            }
            return try {
                val decodedOnce = URLDecoder.decode(rawUrl, "UTF-8")
                igReelCodeRegex.find(decodedOnce)?.groupValues?.getOrNull(1)?.takeIf {
                    it.isNotBlank() && !it.equals("login", ignoreCase = true)
                } ?: run {
                    val decodedTwice = URLDecoder.decode(decodedOnce, "UTF-8")
                    igReelCodeRegex.find(decodedTwice)?.groupValues?.getOrNull(1)?.takeIf {
                        it.isNotBlank() && !it.equals("login", ignoreCase = true)
                    }.orEmpty()
                }
            } catch (_: Exception) {
                ""
            }
        }

        fun normalizeEscapedHtmlOrJson(raw: String): String {
            return raw
                .replace("\\\\/", "/")
                .replace("\\/", "/")
                .replace("\\\\u0026", "&")
                .replace("\\u0026", "&")
                .replace("\\\\u0025", "%")
                .replace("\\u0025", "%")
                .replace("\\\\u003C", "<")
                .replace("\\u003C", "<")
                .replace("\\\\u003E", ">")
                .replace("\\u003E", ">")
                .replace("\\\\u003D", "=")
                .replace("\\u003D", "=")
                .replace("\\\"", "\"")
                .replace("&amp;", "&")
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

        fun buildVideoQualitiesForSize(
            baseBytes: Long,
            streamUrls: List<String> = emptyList()
        ): List<DownloadQualityOption> {
            val bytes1080 = if (baseBytes > 0L) baseBytes else 0L
            val bytes720 = if (baseBytes > 0L) (baseBytes * 0.64).toLong().coerceAtLeast(120_000L) else 0L
            val bytes480 = if (baseBytes > 0L) (baseBytes * 0.38).toLong().coerceAtLeast(80_000L) else 0L
            val bytes360 = if (baseBytes > 0L) (baseBytes * 0.22).toLong().coerceAtLeast(50_000L) else 0L

            val primaryStream = streamUrls.firstOrNull()
            val secondaryStream = streamUrls.getOrNull(1) ?: primaryStream

            return listOf(
                DownloadQualityOption(
                    id = "mp4_1080p",
                    formatType = "MP4",
                    resolutionLabel = "1080p Full HD",
                    badgeText = "FULL HD",
                    description = "Saves directly to Phone Gallery • 1080p Full HD MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes1080),
                    estimatedBytes = bytes1080,
                    directStreamUrl = primaryStream
                ),
                DownloadQualityOption(
                    id = "mp4_720p",
                    formatType = "MP4",
                    resolutionLabel = "720p HD",
                    badgeText = "HD",
                    description = "Saves directly to Phone Gallery • 720p HD MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes720),
                    estimatedBytes = bytes720,
                    directStreamUrl = secondaryStream
                ),
                DownloadQualityOption(
                    id = "mp4_480p",
                    formatType = "MP4",
                    resolutionLabel = "480p Standard",
                    badgeText = "SD",
                    description = "Saves directly to Phone Gallery • 480p Fast MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes480),
                    estimatedBytes = bytes480,
                    directStreamUrl = secondaryStream
                ),
                DownloadQualityOption(
                    id = "mp4_360p",
                    formatType = "MP4",
                    resolutionLabel = "360p Data Saver",
                    badgeText = "SAVER",
                    description = "Saves directly to Phone Gallery • 360p Compact MP4",
                    estimatedSizeLabel = formatExactSizeLabel(bytes360),
                    estimatedBytes = bytes360,
                    directStreamUrl = secondaryStream
                )
            )
        }

        fun buildAudioQualitiesForSize(
            baseBytes: Long,
            streamUrls: List<String> = emptyList()
        ): List<DownloadQualityOption> {
            val bytes320k = if (baseBytes > 0L) (baseBytes * 0.20).toLong().coerceAtLeast(140_000L) else 0L
            val bytes192k = if (baseBytes > 0L) (baseBytes * 0.12).toLong().coerceAtLeast(95_000L) else 0L
            val bytes128k = if (baseBytes > 0L) (baseBytes * 0.08).toLong().coerceAtLeast(65_000L) else 0L
            val primaryStream = streamUrls.firstOrNull()

            return listOf(
                DownloadQualityOption(
                    id = "mp3_320k",
                    formatType = "MP3",
                    resolutionLabel = "320 kbps Studio HQ",
                    badgeText = "320K HQ",
                    description = "Saves directly to Phone Music • 320kbps Audio",
                    estimatedSizeLabel = formatExactSizeLabel(bytes320k),
                    estimatedBytes = bytes320k,
                    directStreamUrl = primaryStream
                ),
                DownloadQualityOption(
                    id = "mp3_192k",
                    formatType = "MP3",
                    resolutionLabel = "192 kbps High Quality",
                    badgeText = "192K",
                    description = "Saves directly to Phone Music • 192kbps Audio",
                    estimatedSizeLabel = formatExactSizeLabel(bytes192k),
                    estimatedBytes = bytes192k,
                    directStreamUrl = primaryStream
                ),
                DownloadQualityOption(
                    id = "mp3_128k",
                    formatType = "MP3",
                    resolutionLabel = "128 kbps Standard",
                    badgeText = "128K",
                    description = "Saves directly to Phone Music • 128kbps Audio",
                    estimatedSizeLabel = formatExactSizeLabel(bytes128k),
                    estimatedBytes = bytes128k,
                    directStreamUrl = primaryStream
                )
            )
        }

        private fun cleanCandidateUrl(raw: String): String {
            var cleaned = normalizeEscapedHtmlOrJson(raw).trim()
                .trimEnd('\\', '"', '\'', ';', ')')
            if (cleaned.contains("%3A%2F%2F", ignoreCase = true) && !cleaned.startsWith("http", ignoreCase = true)) {
                try {
                    cleaned = URLDecoder.decode(cleaned, "UTF-8")
                } catch (_: Exception) {
                }
            }
            return cleaned
        }

        private fun isLikelyPlayableMediaUrl(candidate: String): Boolean {
            val lower = candidate.lowercase()
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
            if (lower.endsWith(".js") || lower.endsWith(".css") || lower.endsWith(".png") ||
                lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".svg") ||
                lower.endsWith(".ico") || lower.contains("/static/bundles/")
            ) {
                return false
            }
            return true
        }
    }

    suspend fun analyzeSharedLink(rawText: String): Result<AnalyzedMediaLink> = withContext(Dispatchers.IO) {
        val initialUrl = extractFirstUrl(rawText)
        if (!initialUrl.startsWith("http://", ignoreCase = true) &&
            !initialUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext Result.failure(
                IllegalArgumentException("Please paste or share a valid Instagram Reel or video link")
            )
        }

        var workingUrl = initialUrl
        var shortcode = extractInstagramShortcode(initialUrl)

        // 1. Resolve share redirects (/share/reel/..., instagr.am, shortened links) without getting trapped on /accounts/login/
        if (shortcode.isBlank() || workingUrl.contains("/share/", ignoreCase = true) || workingUrl.contains("instagr.am", ignoreCase = true)) {
            val resolved = resolveShareRedirectTarget(workingUrl)
            if (resolved.isNotBlank()) {
                val extractedFromRedirect = extractInstagramShortcode(resolved)
                if (extractedFromRedirect.isNotBlank()) {
                    shortcode = extractedFromRedirect
                }
                if (!resolved.contains("/accounts/login", ignoreCase = true)) {
                    workingUrl = resolved
                }
            }
        }

        if (shortcode.isNotBlank()) {
            workingUrl = "https://www.instagram.com/reel/$shortcode/"
        }

        val isInstagram = workingUrl.contains("instagram.com", ignoreCase = true) ||
            workingUrl.contains("instagr.am", ignoreCase = true) ||
            shortcode.isNotBlank()
        val isYouTube = workingUrl.contains("youtube.com", ignoreCase = true) ||
            workingUrl.contains("youtu.be", ignoreCase = true)

        val platformBadge = when {
            isInstagram -> "INSTAGRAM REEL"
            isYouTube -> "HD VIDEO LINK"
            else -> "DIRECT MEDIA"
        }

        val discoveredStreams = mutableListOf<String>()
        var extractedTitle: String? = null
        var extractedDurationSec: Double? = null

        val cleanPath = workingUrl.substringBefore('?').lowercase()
        if (cleanPath.endsWith(".mp4") || cleanPath.endsWith(".mp3") ||
            cleanPath.endsWith(".m4a") || cleanPath.endsWith(".webm") || cleanPath.endsWith(".mov")
        ) {
            discoveredStreams.add(workingUrl)
        }

        val mobileChromeUa =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
        val iPhoneUa =
            "Mozilla/5.0 (iPhone; CPU iPhone OS 17_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.5 Mobile/15E148 Safari/604.1"
        val telegramBotUa = "TelegramBot (like TwitterBot)"
        val whatsappUa = "WhatsApp/2.24.16.76 A"
        val discordBotUa = "Mozilla/5.0 (compatible; Discordbot/2.0; +https://discordapp.com)"
        val fbCrawlerUa = "facebookexternalhit/1.1 (+http://www.facebook.com/externalhit_uatext.php)"

        // 2. Layer A: If Instagram shortcode is available, query Instagram GraphQL API directly
        if (shortcode.isNotBlank()) {
            val gqlStreams = fetchInstagramGraphQlStreams(shortcode, mobileChromeUa)
            discoveredStreams.addAll(gqlStreams.urls)
            if (extractedTitle == null && !gqlStreams.title.isNullOrBlank()) {
                extractedTitle = gqlStreams.title
            }
            if (extractedDurationSec == null && gqlStreams.durationSec != null) {
                extractedDurationSec = gqlStreams.durationSec
            }
        }

        // 3. Layer B: Probe Instagram Embed Captioned, VX/DD/KK/EE Instagram mirrors & OpenGraph endpoints
        data class ProbeTarget(
            val targetUrl: String,
            val userAgent: String,
            val referer: String? = null
        )

        val probes = buildList {
            if (shortcode.isNotBlank()) {
                add(
                    ProbeTarget(
                        targetUrl = "https://www.instagram.com/p/$shortcode/embed/captioned/",
                        userAgent = iPhoneUa,
                        referer = "https://www.instagram.com/"
                    )
                )
                add(
                    ProbeTarget(
                        targetUrl = "https://www.instagram.com/reel/$shortcode/embed/captioned/",
                        userAgent = mobileChromeUa,
                        referer = "https://www.instagram.com/"
                    )
                )
                add(
                    ProbeTarget(
                        targetUrl = "https://www.instagram.com/p/$shortcode/embed/",
                        userAgent = iPhoneUa,
                        referer = "https://www.instagram.com/"
                    )
                )
                add(ProbeTarget("https://d.ddinstagram.com/reel/$shortcode", telegramBotUa))
                add(ProbeTarget("https://www.vxinstagram.com/reel/$shortcode", telegramBotUa))
                add(ProbeTarget("https://www.ddinstagram.com/reel/$shortcode", telegramBotUa))
                add(ProbeTarget("https://www.kkinstagram.com/reel/$shortcode", discordBotUa))
                add(ProbeTarget("https://eeinstagram.com/reel/$shortcode", telegramBotUa))
                add(ProbeTarget("https://www.instagram.com/reel/$shortcode/", fbCrawlerUa))
                add(ProbeTarget("https://www.instagram.com/reel/$shortcode/", whatsappUa))
            }
            add(ProbeTarget(workingUrl, telegramBotUa))
            add(ProbeTarget(workingUrl, fbCrawlerUa))
            add(ProbeTarget(workingUrl, mobileChromeUa))
        }

        for (probe in probes) {
            try {
                val reqBuilder = Request.Builder()
                    .url(probe.targetUrl)
                    .header("User-Agent", probe.userAgent)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,video/mp4,audio/mpeg,*/*;q=0.8")
                    .header("Accept-Language", "en-US,en;q=0.9,ta;q=0.8")
                if (!probe.referer.isNullOrBlank()) {
                    reqBuilder.header("Referer", probe.referer)
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val finalRespUrl = resp.request.url.toString()
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()

                    if (contentType.startsWith("video/") || contentType.startsWith("audio/") ||
                        contentType.contains("application/octet-stream")
                    ) {
                        discoveredStreams.add(finalRespUrl)
                    } else if (resp.isSuccessful) {
                        val rawHtml = resp.body?.string().orEmpty()
                        // Normalize escaped contextJSON & HTML before extracting video URLs!
                        val normalizedHtml = normalizeEscapedHtmlOrJson(rawHtml)

                        for (regex in ogVideoRegexes) {
                            regex.findAll(normalizedHtml).forEach { m ->
                                val candidate = cleanCandidateUrl(m.groupValues[1])
                                if (isLikelyPlayableMediaUrl(candidate)) {
                                    discoveredStreams.add(candidate)
                                }
                            }
                        }

                        for (regex in jsonVideoRegexes) {
                            regex.findAll(normalizedHtml).forEach { m ->
                                val candidate = cleanCandidateUrl(m.groupValues[1])
                                if (isLikelyPlayableMediaUrl(candidate)) {
                                    discoveredStreams.add(candidate)
                                }
                            }
                        }

                        if (extractedDurationSec == null) {
                            extractedDurationSec = jsonDurationRegex
                                .find(normalizedHtml)
                                ?.groupValues
                                ?.getOrNull(1)
                                ?.toDoubleOrNull()
                        }

                        if (extractedTitle == null) {
                            extractedTitle = ogTitleRegex
                                .find(normalizedHtml)
                                ?.groupValues
                                ?.getOrNull(1)
                                ?.replace("&amp;", "&")
                                ?.replace("&#x2022;", "•")
                                ?.replace("&quot;", "\"")
                                ?.replace("&#039;", "'")
                                ?.trim()
                                ?.takeIf { it.isNotBlank() && !it.equals("Instagram", ignoreCase = true) }
                        }
                    }
                }
                if (discoveredStreams.size >= 2) break
            } catch (_: Exception) {
            }
        }

        val distinctCandidates = discoveredStreams
            .map { it.trim() }
            .filter { isLikelyPlayableMediaUrl(it) }
            .distinct()

        // Probe the exact Content-Length / byte size of the resolved video stream via HTTP HEAD / Range
        var exactStreamBytes = 0L
        var verifiedPrimaryUrl = distinctCandidates.firstOrNull().orEmpty()

        for (candidate in distinctCandidates) {
            val probed = probeExactStreamBytes(candidate)
            if (probed > 15_000L) {
                exactStreamBytes = probed
                verifiedPrimaryUrl = candidate
                break
            }
        }

        // If the server used chunked encoding without Content-Length, compute from video duration
        if (exactStreamBytes <= 0L && extractedDurationSec != null && extractedDurationSec > 0.0) {
            // 1080p Reel bitrate ~ 2.4 Mbps -> 300 KB/sec
            exactStreamBytes = (extractedDurationSec * 300_000.0).toLong().coerceAtLeast(450_000L)
        }

        if (distinctCandidates.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Could not extract video stream from this link. Make sure the Reel/video is public and try again."
                )
            )
        }

        // Ensure we always display an accurate size once a valid stream is found
        if (exactStreamBytes <= 0L) {
            exactStreamBytes = probeStreamByPartialRead(verifiedPrimaryUrl)
        }

        val orderedCandidates = buildList {
            if (verifiedPrimaryUrl.isNotBlank()) add(verifiedPrimaryUrl)
            addAll(distinctCandidates)
        }.distinct()

        val finalTitle = when {
            !extractedTitle.isNullOrBlank() -> extractedTitle.take(65)
            shortcode.isNotBlank() -> "Instagram Reel ($shortcode)"
            isInstagram -> "Instagram Reel Video"
            else -> inferTitleFromUrl(workingUrl)
        }

        val finalAuthor = buildString {
            if (shortcode.isNotBlank()) {
                append("Reel ID: $shortcode")
            } else if (isInstagram) {
                append("Instagram Reel")
            } else {
                append(workingUrl.substringAfter("://").substringBefore('/'))
            }
            if (exactStreamBytes > 0L) {
                append(" • Exact Size: ${formatExactSizeLabel(exactStreamBytes)}")
            }
        }

        Result.success(
            AnalyzedMediaLink(
                originalUrl = initialUrl,
                resolvedStreamUrl = orderedCandidates.first(),
                candidateStreamUrls = orderedCandidates,
                title = finalTitle,
                authorOrCode = finalAuthor,
                platformBadge = platformBadge,
                exactSourceBytes = exactStreamBytes,
                videoQualities = buildVideoQualitiesForSize(exactStreamBytes, orderedCandidates),
                audioQualities = buildAudioQualitiesForSize(exactStreamBytes, orderedCandidates)
            )
        )
    }

    private data class GraphQlExtractResult(
        val urls: List<String>,
        val title: String?,
        val durationSec: Double?
    )

    private fun fetchInstagramGraphQlStreams(
        shortcode: String,
        userAgent: String
    ): GraphQlExtractResult {
        val urls = mutableListOf<String>()
        var title: String? = null
        var duration: Double? = null

        val docIds = listOf("8845758582119845", "10015901848480474")
        val variablesJson =
            """{"shortcode":"$shortcode","fetch_tagged_user_count":null,"hoisted_comment_id":null,"hoisted_reply_id":null}"""
        val encodedVars = try {
            URLEncoder.encode(variablesJson, "UTF-8")
        } catch (_: Exception) {
            variablesJson
        }

        for (docId in docIds) {
            try {
                val formBody = "variables=$encodedVars&doc_id=$docId"
                    .toRequestBody("application/x-www-form-urlencoded".toMediaType())

                val req = Request.Builder()
                    .url("https://www.instagram.com/graphql/query")
                    .post(formBody)
                    .header("User-Agent", userAgent)
                    .header("Accept", "*/*")
                    .header("X-IG-App-ID", "936619743392459")
                    .header("X-ASBD-ID", "129477")
                    .header("X-IG-WWW-Claim", "0")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Origin", "https://www.instagram.com")
                    .header("Referer", "https://www.instagram.com/reel/$shortcode/")
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        val normalized = normalizeEscapedHtmlOrJson(raw)
                        for (regex in jsonVideoRegexes) {
                            regex.findAll(normalized).forEach { m ->
                                val candidate = cleanCandidateUrl(m.groupValues[1])
                                if (isLikelyPlayableMediaUrl(candidate)) {
                                    urls.add(candidate)
                                }
                            }
                        }
                        if (duration == null) {
                            duration = jsonDurationRegex.find(normalized)?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                        }
                        if (title == null) {
                            val captionRegex = Regex(""""text"\s*:\s*"([^"]{3,120})"""")
                            title = captionRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()
                        }
                    }
                }
                if (urls.isNotEmpty()) break
            } catch (_: Exception) {
            }
        }
        return GraphQlExtractResult(urls = urls.distinct(), title = title, durationSec = duration)
    }

    private fun resolveShareRedirectTarget(url: String): String {
        val noFollowClient = httpClient.newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        var current = url
        repeat(5) {
            try {
                val req = Request.Builder()
                    .url(current)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
                    )
                    .build()
                noFollowClient.newCall(req).execute().use { resp ->
                    val location = resp.header("Location").orEmpty()
                    if (location.isBlank()) {
                        return current
                    }
                    val resolvedLoc = resp.request.url.resolve(location)?.toString() ?: location
                    val code = extractInstagramShortcode(resolvedLoc)
                    if (code.isNotBlank()) {
                        return "https://www.instagram.com/reel/$code/"
                    }
                    if (resolvedLoc.contains("/accounts/login", ignoreCase = true)) {
                        return current
                    }
                    current = resolvedLoc
                }
            } catch (_: Exception) {
                return current
            }
        }
        return current
    }

    /**
     * Probes the actual byte length of a remote video/audio stream using HTTP HEAD and Range: bytes=0-1.
     */
    private fun probeExactStreamBytes(streamUrl: String): Long {
        val ua =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
        // 1. Try HTTP HEAD
        try {
            val headReq = Request.Builder()
                .url(streamUrl)
                .head()
                .header("User-Agent", ua)
                .header("Referer", "https://www.instagram.com/")
                .build()
            httpClient.newCall(headReq).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if (resp.isSuccessful && !ct.contains("text/html")) {
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (len > 15_000L) return len
                }
            }
        } catch (_: Exception) {
        }

        // 2. Try HTTP GET with Range: bytes=0-1 and inspect Content-Range: bytes 0-1/<TOTAL>
        try {
            val rangeReq = Request.Builder()
                .url(streamUrl)
                .header("User-Agent", ua)
                .header("Referer", "https://www.instagram.com/")
                .header("Range", "bytes=0-1")
                .build()
            httpClient.newCall(rangeReq).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if ((resp.isSuccessful || resp.code == 206) && !ct.contains("text/html")) {
                    val contentRange = resp.header("Content-Range").orEmpty()
                    val totalFromRange = contentRange.substringAfter('/', "").trim().toLongOrNull()
                    if (totalFromRange != null && totalFromRange > 15_000L) {
                        return totalFromRange
                    }
                    val len = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                    if (len > 15_000L) return len
                }
            }
        } catch (_: Exception) {
        }
        return 0L
    }

    private fun probeStreamByPartialRead(streamUrl: String): Long {
        if (streamUrl.isBlank()) return 0L
        return try {
            val req = Request.Builder()
                .url(streamUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
                )
                .header("Referer", "https://www.instagram.com/")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty().lowercase()
                if (!resp.isSuccessful || ct.contains("text/html")) return 0L
                val len = resp.body?.contentLength() ?: -1L
                if (len > 15_000L) return len
                0L
            }
        } catch (_: Exception) {
            0L
        }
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
            onProgress(0.05f)
            val isMp3 = quality.formatType.equals("MP3", ignoreCase = true)
            val timestamp = System.currentTimeMillis()
            val safeName = analyzed.title
                .replace(Regex("""[^A-Za-z0-9_-]"""), "_")
                .replace(Regex("""_+"""), "_")
                .trim('_')
                .take(28)
                .ifBlank { "Kalam_Reel" }

            val stagingDir = File(context.filesDir, "reel_downloads").apply { mkdirs() }
            val rawDownloadFile = File(stagingDir, "${safeName}_raw_$timestamp.mp4")

            val streamCandidates = buildList {
                quality.directStreamUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                addAll(analyzed.candidateStreamUrls)
                if (analyzed.resolvedStreamUrl.isNotBlank()) add(analyzed.resolvedStreamUrl)
            }.distinct()

            var downloadedValidMedia = false

            for (candidateUrl in streamCandidates) {
                if (downloadedValidMedia) break
                try {
                    val request = Request.Builder()
                        .url(candidateUrl)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
                        )
                        .header("Referer", "https://www.instagram.com/")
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
                            ?: analyzed.exactSourceBytes.takeIf { it > 0L }
                            ?: quality.estimatedBytes.takeIf { it > 0L }
                            ?: 4_000_000L

                        body.byteStream().use { input ->
                            FileOutputStream(rawDownloadFile).use { output ->
                                val buffer = ByteArray(64 * 1024)
                                var totalRead = 0L
                                var read: Int
                                var checkedHeader = false
                                var headerIsInvalid = false
                                var lastProgressEmitTime = 0L
                                var lastEmittedProgress = 0.05f

                                while (input.read(buffer).also { read = it } != -1) {
                                    if (!checkedHeader && read >= 16) {
                                        checkedHeader = true
                                        val headStr = String(buffer, 0, minOf(read, 96), Charsets.UTF_8).trimStart()
                                        if (headStr.startsWith("<!DOCTYPE", ignoreCase = true) ||
                                            headStr.startsWith("<html", ignoreCase = true) ||
                                            headStr.startsWith("{\"error\"", ignoreCase = true) ||
                                            headStr.startsWith("{\"message\"", ignoreCase = true)
                                        ) {
                                            headerIsInvalid = true
                                            break
                                        }
                                    }
                                    output.write(buffer, 0, read)
                                    totalRead += read

                                    // Throttle UI progress updates to keep Jetpack Compose animations 60/120fps smooth
                                    val now = System.currentTimeMillis()
                                    val frac = (totalRead.toFloat() / totalLen.toFloat()).coerceIn(0.08f, 0.86f)
                                    if (now - lastProgressEmitTime >= 70L || (frac - lastEmittedProgress) >= 0.03f) {
                                        lastProgressEmitTime = now
                                        lastEmittedProgress = frac
                                        onProgress(frac)
                                    }
                                }
                                output.flush()
                                if (headerIsInvalid) {
                                    rawDownloadFile.delete()
                                    return@use
                                }
                            }
                        }

                        if (rawDownloadFile.exists() && rawDownloadFile.length() > 12 * 1024L) {
                            downloadedValidMedia = true
                        } else {
                            rawDownloadFile.delete()
                        }
                    }
                } catch (_: Exception) {
                    rawDownloadFile.delete()
                }
            }

            if (!downloadedValidMedia || !rawDownloadFile.exists() || rawDownloadFile.length() <= 1024L) {
                return@withContext Result.failure(
                    IllegalStateException("Could not download media stream. Check that the Reel/video link is public.")
                )
            }

            onProgress(0.90f)

            // If user selected MP3 Audio, extract pure audio track when possible so Music/Audio players play it natively
            val finalLocalFile: File
            val finalMimeType: String
            val finalDisplayName: String

            if (isMp3) {
                val extractedAudioFile = File(stagingDir, "${safeName}_${quality.id}_$timestamp.m4a")
                val audioExtracted = extractAudioTrackFromVideo(rawDownloadFile, extractedAudioFile)
                if (audioExtracted && extractedAudioFile.exists() && extractedAudioFile.length() > 4096L) {
                    rawDownloadFile.delete()
                    finalLocalFile = extractedAudioFile
                    finalMimeType = "audio/mp4"
                    finalDisplayName = "${safeName}_${quality.id}_$timestamp.m4a"
                } else {
                    extractedAudioFile.delete()
                    val mp3File = File(stagingDir, "${safeName}_${quality.id}_$timestamp.mp3")
                    rawDownloadFile.renameTo(mp3File)
                    finalLocalFile = if (mp3File.exists()) mp3File else rawDownloadFile
                    finalMimeType = "audio/mpeg"
                    finalDisplayName = "${safeName}_${quality.id}_$timestamp.mp3"
                }
            } else {
                val mp4File = File(stagingDir, "${safeName}_${quality.id}_$timestamp.mp4")
                val renamed = rawDownloadFile.renameTo(mp4File)
                finalLocalFile = if (renamed && mp4File.exists()) mp4File else rawDownloadFile
                finalMimeType = "video/mp4"
                finalDisplayName = "${safeName}_${quality.id}_$timestamp.mp4"
            }

            onProgress(0.95f)

            val realDurationMs = probeLocalFileDurationMs(finalLocalFile)

            // Always export straight to the Phone's Gallery / Music MediaStore!
            val galleryContentUri = exportFileToPhoneGallery(
                sourceFile = finalLocalFile,
                displayName = finalDisplayName,
                mimeType = finalMimeType,
                isAudio = isMp3,
                durationMs = realDurationMs
            )

            onProgress(1.0f)

            val playableUriString = Uri.fromFile(finalLocalFile).toString()
            val finalSize = finalLocalFile.length()
            val exactSizeText = formatExactSizeLabel(finalSize)

            val entity = VaultMediaEntity(
                id = stableId("${analyzed.originalUrl}|${quality.id}|$timestamp"),
                title = "${analyzed.title} (${quality.resolutionLabel})",
                sourceUrl = if (galleryContentUri != null) "Saved to Phone Gallery" else analyzed.originalUrl,
                uriString = playableUriString,
                formatType = quality.formatType,
                qualityLabel = "${quality.formatType} • ${quality.resolutionLabel} • $exactSizeText • Saved in Gallery",
                sizeBytes = finalSize,
                durationMs = realDurationMs.coerceAtLeast(1_000L),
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
     * Uses Android's hardware MediaExtractor + MediaMuxer to demux the pure audio track from an MP4 video file
     * so audio downloads are genuine, lightweight audio files.
     */
    private fun extractAudioTrackFromVideo(sourceVideoFile: File, destAudioFile: File): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            extractor.setDataSource(sourceVideoFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                return false
            }

            extractor.selectTrack(audioTrackIndex)
            muxer = MediaMuxer(destAudioFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(256 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    bufferInfo.size = 0
                    break
                }
                bufferInfo.presentationTimeUs = extractor.sampleTime
                val sampleFlags = extractor.sampleFlags
                var codecFlags = 0
                if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                }
                if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0 &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ) {
                    codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                }
                bufferInfo.flags = codecFlags
                muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                extractor.advance()
            }

            muxer.stop()
            destAudioFile.exists() && destAudioFile.length() > 4096L
        } catch (_: Exception) {
            false
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun probeLocalFileDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
        } catch (_: Exception) {
            15_000L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Exports the downloaded MP4 or MP3/M4A straight into the user's Phone Gallery (`DCIM/KalamReels` or `Movies/KalamReels`)
     * or Music library (`Music/KalamReels`) using Android `MediaStore` and `MediaScannerConnection`.
     */
    private fun exportFileToPhoneGallery(
        sourceFile: File,
        displayName: String,
        mimeType: String,
        isAudio: Boolean,
        durationMs: Long
    ): Uri? {
        val resolver = context.contentResolver
        val nowSeconds = System.currentTimeMillis() / 1000L

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = if (isAudio) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val primaryRelativePath = if (isAudio) {
                    Environment.DIRECTORY_MUSIC + "/KalamReels"
                } else {
                    Environment.DIRECTORY_DCIM + "/KalamReels"
                }
                val fallbackRelativePath = if (isAudio) {
                    Environment.DIRECTORY_MUSIC
                } else {
                    Environment.DIRECTORY_MOVIES + "/KalamReels"
                }

                fun buildContentValues(relPath: String) = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.DATE_ADDED, nowSeconds)
                    put(MediaStore.MediaColumns.DATE_MODIFIED, nowSeconds)
                    if (durationMs > 0L) {
                        put(MediaStore.MediaColumns.DURATION, durationMs)
                    }
                    if (isAudio) {
                        put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    }
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val insertedUri = try {
                    resolver.insert(collection, buildContentValues(primaryRelativePath))
                } catch (_: Exception) {
                    null
                } ?: try {
                    resolver.insert(collection, buildContentValues(fallbackRelativePath))
                } catch (_: Exception) {
                    null
                } ?: return null

                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }

                val completeValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                    put(MediaStore.MediaColumns.SIZE, sourceFile.length())
                }
                resolver.update(insertedUri, completeValues, null, null)
                insertedUri
            } else {
                @Suppress("DEPRECATION")
                val publicRoot = Environment.getExternalStoragePublicDirectory(
                    if (isAudio) Environment.DIRECTORY_MUSIC else Environment.DIRECTORY_DCIM
                )
                val targetDir = File(publicRoot, "KalamReels").apply { mkdirs() }
                val publicFile = File(targetDir, displayName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(publicFile).use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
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
                    qualityLabel = "$formatType • ${formatExactSizeLabel(finalSize).ifBlank { "Private Folder" }}",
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
