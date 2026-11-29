package com.example.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val LIVE_TV = "live_tv"
    const val CATEGORIES = "categories"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val LOCAL_MEDIA = "local_media"
    const val DOWNLOADER = "downloader"
    const val PLAYER_BASE = "player"
    const val PLAYER_ARG_CHANNEL_ID = "channelId"
    const val PLAYER_ROUTE = "$PLAYER_BASE/{$PLAYER_ARG_CHANNEL_ID}"
    const val LOCAL_PLAYER_BASE = "local_player"
    const val LOCAL_PLAYER_ARG_ID = "mediaId"
    const val LOCAL_PLAYER_ROUTE = "$LOCAL_PLAYER_BASE/{$LOCAL_PLAYER_ARG_ID}"

    fun playerRoute(channelId: String): String = "$PLAYER_BASE/$channelId"
    fun localPlayerRoute(mediaId: String): String = "$LOCAL_PLAYER_BASE/$mediaId"
}
