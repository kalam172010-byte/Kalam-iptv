package com.example.data.parser

import com.example.data.model.ChannelCategory
import java.security.MessageDigest

data class ParsedM3uChannel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val rawGroup: String,
    val category: ChannelCategory,
    val userAgent: String? = null,
    val referrer: String? = null
)

object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String): List<ParsedM3uChannel> {
        val normalized = content.removePrefix("\uFEFF")
        val results = mutableListOf<ParsedM3uChannel>()
        val seenUrls = HashSet<String>()

        var currentName: String? = null
        var currentLogo: String? = null
        var currentGroup = ""
        var currentTvgId = ""
        var currentUserAgent: String? = null
        var currentReferrer: String? = null

        val lines = normalized.lineSequence()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }

                    val commaIdx = line.lastIndexOf(',')
                    val trailingName = if (commaIdx != -1 && commaIdx < line.length - 1) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        ""
                    }

                    val cleanName = cleanChannelName(
                        trailingName.ifBlank { attrs["tvg-name"].orEmpty() }
                    )

                    currentName = cleanName.ifBlank { null }
                    currentLogo = attrs["tvg-logo"]?.takeIf {
                        it.startsWith("http://", ignoreCase = true) ||
                            it.startsWith("https://", ignoreCase = true)
                    }
                    currentGroup = attrs["group-title"].orEmpty()
                    currentTvgId = attrs["tvg-id"].orEmpty()
                    currentUserAgent = attrs["http-user-agent"]?.takeIf { it.isNotBlank() }
                    currentReferrer = attrs["http-referrer"]?.takeIf { it.isNotBlank() }
                }

                line.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                    val opt = line.substringAfter(":", "").trim()
                    when {
                        opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                            currentUserAgent = opt.substringAfter("=", "").trim().takeIf { it.isNotBlank() }
                        }
                        opt.startsWith("http-referrer=", ignoreCase = true) -> {
                            currentReferrer = opt.substringAfter("=", "").trim().takeIf { it.isNotBlank() }
                        }
                    }
                }

                line.startsWith("#") -> {
                    // Ignore #EXTM3U, #KODIPROP, comments
                    continue
                }

                else -> {
                    val url = line
                    val isValidHttp = url.startsWith("http://", ignoreCase = true) ||
                        url.startsWith("https://", ignoreCase = true)

                    val name = currentName
                    if (isValidHttp && !name.isNullOrBlank() && seenUrls.add(url)) {
                        val category = classifyCategory(currentGroup, name)
                        val id = stableChannelId(currentTvgId, name, url)
                        results.add(
                            ParsedM3uChannel(
                                id = id,
                                name = name,
                                streamUrl = url,
                                logoUrl = currentLogo,
                                rawGroup = currentGroup.ifBlank { category.displayLabel },
                                category = category,
                                userAgent = currentUserAgent,
                                referrer = currentReferrer
                            )
                        )
                    }

                    // Reset state for next entry
                    currentName = null
                    currentLogo = null
                    currentGroup = ""
                    currentTvgId = ""
                    currentUserAgent = null
                    currentReferrer = null
                }
            }
        }

        return results.sortedBy { it.name.lowercase() }
    }

    fun createDirectStreamChannel(url: String, customTitle: String = ""): ParsedM3uChannel {
        val cleanUrl = url.trim()
        val inferredName = customTitle.trim().ifBlank {
            inferChannelNameFromUrl(cleanUrl)
        }
        val category = classifyCategory("", inferredName)
        val id = stableChannelId("direct", inferredName, cleanUrl)
        return ParsedM3uChannel(
            id = id,
            name = inferredName,
            streamUrl = cleanUrl,
            logoUrl = null,
            rawGroup = "Live Stream",
            category = category
        )
    }

    private fun inferChannelNameFromUrl(url: String): String {
        val withoutQuery = url.substringBefore('?').trimEnd('/')
        val segment = withoutQuery.substringAfterLast('/')
            .removeSuffix(".m3u8")
            .removeSuffix(".m3u")
            .removeSuffix(".ts")
            .removeSuffix(".mp4")
            .replace(Regex("""[-_.]"""), " ")
            .trim()
        val genericNames = setOf("index", "master", "playlist", "live", "stream", "chunklist", "manifest", "")
        return if (segment.lowercase() !in genericNames && segment.length >= 2) {
            segment.split(" ").filter { it.isNotBlank() }
                .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
        } else {
            val host = withoutQuery.substringAfter("://", "").substringBefore('/').substringBefore(':')
            if (host.isNotBlank()) "Live Stream ($host)" else "Custom Live Stream"
        }
    }

    private fun cleanChannelName(raw: String): String {
        return raw
            .replace(Regex("""\s*\(\d+p\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[Geo-blocked]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\[Not 24/7]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    internal fun classifyCategory(rawGroup: String, name: String): ChannelCategory {
        val groupLower = rawGroup.lowercase()
        val nameLower = name.lowercase()

        // 1. Check explicit M3U group-title first
        if (groupLower.contains("news") || groupLower.contains("business") || groupLower.contains("weather")) {
            return ChannelCategory.NEWS
        }
        if (groupLower.contains("movie") || groupLower.contains("cinema") || groupLower.contains("film")) {
            return ChannelCategory.MOVIES
        }
        if (groupLower.contains("music")) {
            return ChannelCategory.MUSIC
        }
        if (groupLower.contains("entertainment") ||
            groupLower.contains("comedy") ||
            groupLower.contains("series") ||
            groupLower.contains("kids") ||
            groupLower.contains("lifestyle") ||
            groupLower.contains("sports")
        ) {
            return ChannelCategory.ENTERTAINMENT
        }

        // 2. Fallback keyword classification for Tamil channels with generic/blank group-title
        if (containsAny(nameLower, "news", "seithi", "seithigal", "polimer news", "puthiya thalaimurai", "thanthi", "news7", "news18", "news j", "sathiyam", "malar", "velicham", "win tv", "24x7", "live news")) {
            return ChannelCategory.NEWS
        }
        if (containsAny(nameLower, "movie", "movies", "cinema", "ktv", "j movie", "raj digital", "mega 24", "action", "films", "super tv", "murasu", "kalignar murasu")) {
            return ChannelCategory.MOVIES
        }
        if (containsAny(nameLower, "music", "isai", "isaiaruvi", "sun music", "jaya max", "raj musix", "tunz", "tunes", "songs", "hits", "melody", "fm", "radio", "sangeet", "7s music")) {
            return ChannelCategory.MUSIC
        }
        if (containsAny(nameLower, "sun tv", "vijay", "zee tamil", "colors tamil", "kalaignar", "jaya tv", "raj tv", "polimer", "makkal", "vasanth", "captain", "sirippoli", "adithya", "chutti", "peppers", "vendhar", "dd podhigai", "dd tamil", "mega tv", "tamilan", "imayam", "mk tv", "sankara", "entertainment", "comedy", "kids")) {
            return ChannelCategory.ENTERTAINMENT
        }

        return ChannelCategory.OTHER
    }

    private fun containsAny(target: String, vararg keywords: String): Boolean {
        return keywords.any { target.contains(it) }
    }

    private fun stableChannelId(tvgId: String, name: String, url: String): String {
        val seed = if (tvgId.isNotBlank()) "${tvgId.lowercase()}|${url.lowercase()}" else "${name.lowercase()}|${url.lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
