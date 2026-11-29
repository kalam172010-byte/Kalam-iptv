package com.example.data.model

enum class ChannelCategory(val key: String, val displayLabel: String) {
    NEWS("news", "News"),
    MOVIES("movies", "Movies"),
    MUSIC("music", "Music"),
    ENTERTAINMENT("entertainment", "Entertainment"),
    OTHER("other", "Devotional & General");

    companion object {
        val primaryCategories: List<ChannelCategory> = listOf(
            NEWS,
            MOVIES,
            MUSIC,
            ENTERTAINMENT
        )

        fun fromKey(key: String?): ChannelCategory? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

data class Channel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String?,
    val rawGroup: String,
    val category: ChannelCategory,
    val userAgent: String? = null,
    val referrer: String? = null,
    val isFavorite: Boolean = false,
    val lastWatchedAt: Long = 0L
)
