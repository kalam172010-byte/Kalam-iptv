package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.kalamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kalam_iptv_preferences"
)

class AppPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_TAMIL_M3U_URL = "https://iptv-org.github.io/iptv/languages/tam.m3u"

        fun hashPassword(rawPassword: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(rawPassword.trim().toByteArray())
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val STREAMING_URL = stringPreferencesKey("streaming_url")
        val CUSTOM_STREAM_TITLE = stringPreferencesKey("custom_stream_title")
        val PRIVATE_VAULT_PASSWORD_HASH = stringPreferencesKey("private_vault_password_hash")
        val PRIVATE_VAULT_HINT = stringPreferencesKey("private_vault_hint")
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

    val privateVaultPasswordHash: Flow<String> = context.kalamDataStore.data.map { prefs ->
        prefs[Keys.PRIVATE_VAULT_PASSWORD_HASH].orEmpty()
    }

    val privateVaultHint: Flow<String> = context.kalamDataStore.data.map { prefs ->
        prefs[Keys.PRIVATE_VAULT_HINT].orEmpty()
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

    suspend fun setPrivateVaultPassword(rawPassword: String, hint: String = "") {
        val hashed = hashPassword(rawPassword)
        context.kalamDataStore.edit { prefs ->
            prefs[Keys.PRIVATE_VAULT_PASSWORD_HASH] = hashed
            prefs[Keys.PRIVATE_VAULT_HINT] = hint.trim()
        }
    }

    suspend fun verifyPrivateVaultPassword(rawPassword: String): Boolean {
        val savedHash = privateVaultPasswordHash.first()
        if (savedHash.isBlank()) return false
        return savedHash == hashPassword(rawPassword)
    }
}
