package com.velvet.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.velvet.app.ui.theme.VelvetThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.velvetDataStore: DataStore<Preferences> by preferencesDataStore(name = "velvet_prefs")

data class VelvetSessionState(
    val serverUrl: String = "",
    val serverName: String = "",
    val accessToken: String = "",
    val userId: String = "",
    val username: String = "",
    val deviceId: String = "",
    val themeId: String = VelvetThemePreset.VELVET_OLED.id,
    val jellyseerrUrl: String = "",
    val jellyseerrApiKey: String = "",
    val jellyseerrCookie: String = "",
    val jellyseerrUsername: String = "",
    val preferDirectPlay: Boolean = true,
    val maxBitrateMbps: Int = 40,
    val downloadQualityMbps: Int = 0, // 0 = Original Direct Download
) {
    val isAuthenticated: Boolean
        get() = serverUrl.isNotBlank() && accessToken.isNotBlank() && userId.isNotBlank()

    val isJellyseerrConfigured: Boolean
        get() = jellyseerrUrl.isNotBlank() && (jellyseerrApiKey.isNotBlank() || jellyseerrCookie.isNotBlank())

    val themePreset: VelvetThemePreset
        get() = VelvetThemePreset.fromId(themeId)
}

class PreferencesStore(private val context: Context) {

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val SERVER_NAME = stringPreferencesKey("server_name")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USERNAME = stringPreferencesKey("username")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val THEME_ID = stringPreferencesKey("theme_id")
        val JELLYSEERR_URL = stringPreferencesKey("jellyseerr_url")
        val JELLYSEERR_API_KEY = stringPreferencesKey("jellyseerr_api_key")
        val JELLYSEERR_COOKIE = stringPreferencesKey("jellyseerr_cookie")
        val JELLYSEERR_USERNAME = stringPreferencesKey("jellyseerr_username")
        val PREFER_DIRECT_PLAY = booleanPreferencesKey("prefer_direct_play")
        val MAX_BITRATE_MBPS = intPreferencesKey("max_bitrate_mbps")
        val DOWNLOAD_QUALITY_MBPS = intPreferencesKey("download_quality_mbps")
    }

    val sessionFlow: Flow<VelvetSessionState> = context.velvetDataStore.data.map { prefs ->
        VelvetSessionState(
            serverUrl = prefs[Keys.SERVER_URL].orEmpty(),
            serverName = prefs[Keys.SERVER_NAME].orEmpty(),
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            username = prefs[Keys.USERNAME].orEmpty(),
            deviceId = prefs[Keys.DEVICE_ID].orEmpty(),
            themeId = prefs[Keys.THEME_ID] ?: VelvetThemePreset.VELVET_OLED.id,
            jellyseerrUrl = prefs[Keys.JELLYSEERR_URL].orEmpty(),
            jellyseerrApiKey = prefs[Keys.JELLYSEERR_API_KEY].orEmpty(),
            jellyseerrCookie = prefs[Keys.JELLYSEERR_COOKIE].orEmpty(),
            jellyseerrUsername = prefs[Keys.JELLYSEERR_USERNAME].orEmpty(),
            preferDirectPlay = prefs[Keys.PREFER_DIRECT_PLAY] ?: true,
            maxBitrateMbps = prefs[Keys.MAX_BITRATE_MBPS] ?: 40,
            downloadQualityMbps = prefs[Keys.DOWNLOAD_QUALITY_MBPS] ?: 0,
        )
    }

    suspend fun getOrCreateDeviceId(): String {
        val existing = context.velvetDataStore.data.first()[Keys.DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = "velvet-${UUID.randomUUID()}"
        context.velvetDataStore.edit { it[Keys.DEVICE_ID] = generated }
        return generated
    }

    suspend fun currentSession(): VelvetSessionState {
        val deviceId = getOrCreateDeviceId()
        return sessionFlow.first().copy(deviceId = deviceId)
    }

    suspend fun saveServer(serverUrl: String, serverName: String) {
        context.velvetDataStore.edit {
            it[Keys.SERVER_URL] = normalizeUrl(serverUrl)
            it[Keys.SERVER_NAME] = serverName
        }
    }

    suspend fun saveAuth(
        serverUrl: String,
        serverName: String,
        accessToken: String,
        userId: String,
        username: String,
    ) {
        context.velvetDataStore.edit {
            it[Keys.SERVER_URL] = normalizeUrl(serverUrl)
            it[Keys.SERVER_NAME] = serverName
            it[Keys.ACCESS_TOKEN] = accessToken
            it[Keys.USER_ID] = userId
            it[Keys.USERNAME] = username
        }
    }

    suspend fun clearAuth() {
        context.velvetDataStore.edit {
            it.remove(Keys.ACCESS_TOKEN)
            it.remove(Keys.USER_ID)
            it.remove(Keys.USERNAME)
        }
    }

    suspend fun setTheme(preset: VelvetThemePreset) {
        context.velvetDataStore.edit { it[Keys.THEME_ID] = preset.id }
    }

    suspend fun saveJellyseerrConfig(
        url: String,
        apiKey: String = "",
        cookie: String = "",
        username: String = "",
    ) {
        context.velvetDataStore.edit {
            it[Keys.JELLYSEERR_URL] = normalizeUrl(url)
            it[Keys.JELLYSEERR_API_KEY] = apiKey.trim()
            if (cookie.isNotBlank()) it[Keys.JELLYSEERR_COOKIE] = cookie
            if (username.isNotBlank()) it[Keys.JELLYSEERR_USERNAME] = username
        }
    }

    suspend fun saveJellyseerrCookie(cookie: String) {
        context.velvetDataStore.edit { it[Keys.JELLYSEERR_COOKIE] = cookie }
    }

    suspend fun clearJellyseerr() {
        context.velvetDataStore.edit {
            it.remove(Keys.JELLYSEERR_URL)
            it.remove(Keys.JELLYSEERR_API_KEY)
            it.remove(Keys.JELLYSEERR_COOKIE)
            it.remove(Keys.JELLYSEERR_USERNAME)
        }
    }

    suspend fun updatePlaybackPreferences(
        preferDirectPlay: Boolean,
        maxBitrateMbps: Int,
        downloadQualityMbps: Int,
    ) {
        context.velvetDataStore.edit {
            it[Keys.PREFER_DIRECT_PLAY] = preferDirectPlay
            it[Keys.MAX_BITRATE_MBPS] = maxBitrateMbps
            it[Keys.DOWNLOAD_QUALITY_MBPS] = downloadQualityMbps
        }
    }

    companion object {
        fun normalizeUrl(raw: String): String {
            var trimmed = raw.trim().trimEnd('/')
            if (trimmed.isNotEmpty() && !trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "http://$trimmed"
            }
            return trimmed
        }
    }
}
