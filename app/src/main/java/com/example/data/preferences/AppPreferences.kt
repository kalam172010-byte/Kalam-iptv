package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.kalamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kalam_iptv_preferences"
)

class AppPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_TAMIL_M3U_URL = "https://iptv-org.github.io/iptv/languages/tam.m3u"
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val STREAMING_URL = stringPreferencesKey("streaming_url")
        val CUSTOM_STREAM_TITLE = stringPreferencesKey("custom_stream_title")
    }

    val themeMode: Flow<AppThemeMode> = context.kalamDataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val lastSyncedAt: Flow<Long> = context.kalamDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNCED_AT] ?: 0L
    }

    val streamingUrl: Flow<String> = context.kalamDataStore.data.map { prefs ->
        prefs[Keys.STREAMING_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_TAMIL_M3U_URL
    }

    val customStreamTitle: Flow<String> = context.kalamDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_STREAM_TITLE].orEmpty()
    }

    suspend fun getActiveStreamingUrl(): String = streamingUrl.first()

    suspend fun getCustomStreamTitle(): String = customStreamTitle.first()

    suspend fun setStreamingSource(url: String, customTitle: String = "") {
        context.kalamDataStore.edit { prefs ->
            prefs[Keys.STREAMING_URL] = url.trim()
            prefs[Keys.CUSTOM_STREAM_TITLE] = customTitle.trim()
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.kalamDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setLastSyncedAt(timestamp: Long) {
        context.kalamDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }
}
