package com.velvet.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
    // Auth & Server
    val serverUrl: String = "",
    val serverName: String = "",
    val accessToken: String = "",
    val userId: String = "",
    val username: String = "",
    val deviceId: String = "",

    // Jellyseerr
    val jellyseerrUrl: String = "",
    val jellyseerrApiKey: String = "",
    val jellyseerrCookie: String = "",
    val jellyseerrUsername: String = "",

    // Appearance
    val themeId: String = VelvetThemePreset.VELVET_OLED.id,
    val enableScanlines: Boolean = true,
    val fullSplashAnimation: Boolean = true,
    val showPosterRatings: Boolean = true,

    // Playback & Controls
    val preferDirectPlay: Boolean = true,
    val maxBitrateMbps: Int = 40,
    val seekForwardSec: Int = 15,
    val seekBackwardSec: Int = 10,
    val gestureHorizontalSeek: Boolean = true,
    val gestureLeftBrightness: Boolean = true,
    val gestureRightVolume: Boolean = true,
    val gestureHoldSpeed: Boolean = true,
    val holdPlaybackSpeed: Float = 2.0f,
    val defaultPlaybackSpeed: Float = 1.0f,
    val playerOrientation: String = "landscape", // landscape, auto, portrait
    val askResumeOrRestart: Boolean = false,
    val autoPlayNextEpisode: Boolean = true,
    val enableHaptics: Boolean = true,
    val bufferForwardSec: Int = 15,
    val bufferBackSec: Int = 10,

    // Audio & Subtitles (Cinema Yellow Defaults)
    val preferredAudioLang: String = "system", // system, por, eng, jpn, spa, original
    val forceStereoAudio: Boolean = false,
    val preferredSubtitleLang: String = "por", // off, por, eng, spa
    val subtitleMode: String = "default", // default, always, forced, off
    val subtitleSizeScale: Float = 1.05f, // 0.85, 1.05, 1.25, 1.45
    val subtitleBackground: String = "outline", // outline, shadow, box, none
    val subtitleColor: String = "yellow", // yellow, white, amber, cyan
    val subtitleFont: String = "sans_bold", // sans_bold, serif, sans, mono
    val subtitleBottomPaddingFraction: Float = 0.08f, // 0.00..0.45 (vertical position)
    val playerResizeMode: String = "fit", // fit, zoom, fill
    val externalPlayer: String = "internal", // internal, vlc, mxplayer, chooser

    // Downloads & Updates
    val downloadQualityMbps: Int = 0, // 0 = Original
    val downloadWifiOnly: Boolean = true,
    val autoCheckUpdates: Boolean = true,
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

        val JELLYSEERR_URL = stringPreferencesKey("jellyseerr_url")
        val JELLYSEERR_API_KEY = stringPreferencesKey("jellyseerr_api_key")
        val JELLYSEERR_COOKIE = stringPreferencesKey("jellyseerr_cookie")
        val JELLYSEERR_USERNAME = stringPreferencesKey("jellyseerr_username")

        val THEME_ID = stringPreferencesKey("theme_id")
        val ENABLE_SCANLINES = booleanPreferencesKey("enable_scanlines")
        val FULL_SPLASH_ANIMATION = booleanPreferencesKey("full_splash_animation")
        val SHOW_POSTER_RATINGS = booleanPreferencesKey("show_poster_ratings")

        val PREFER_DIRECT_PLAY = booleanPreferencesKey("prefer_direct_play")
        val MAX_BITRATE_MBPS = intPreferencesKey("max_bitrate_mbps")
        val SEEK_FORWARD_SEC = intPreferencesKey("seek_forward_sec")
        val SEEK_BACKWARD_SEC = intPreferencesKey("seek_backward_sec")
        val GESTURE_HORIZONTAL_SEEK = booleanPreferencesKey("gesture_horizontal_seek")
        val GESTURE_LEFT_BRIGHTNESS = booleanPreferencesKey("gesture_left_brightness")
        val GESTURE_RIGHT_VOLUME = booleanPreferencesKey("gesture_right_volume")
        val GESTURE_HOLD_SPEED = booleanPreferencesKey("gesture_hold_speed")
        val HOLD_PLAYBACK_SPEED = floatPreferencesKey("hold_playback_speed")
        val DEFAULT_PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        val PLAYER_ORIENTATION = stringPreferencesKey("player_orientation")
        val PLAYER_RESIZE_MODE = stringPreferencesKey("player_resize_mode")
        val EXTERNAL_PLAYER = stringPreferencesKey("external_player")
        val ASK_RESUME_OR_RESTART = booleanPreferencesKey("ask_resume_or_restart")
        val AUTO_PLAY_NEXT_EPISODE = booleanPreferencesKey("auto_play_next_episode")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val BUFFER_FORWARD_SEC = intPreferencesKey("buffer_forward_sec")
        val BUFFER_BACK_SEC = intPreferencesKey("buffer_back_sec")

        val PREFERRED_AUDIO_LANG = stringPreferencesKey("preferred_audio_lang")
        val FORCE_STEREO_AUDIO = booleanPreferencesKey("force_stereo_audio")
        val PREFERRED_SUBTITLE_LANG = stringPreferencesKey("preferred_subtitle_lang")
        val SUBTITLE_MODE = stringPreferencesKey("subtitle_mode")
        val SUBTITLE_SIZE_SCALE = floatPreferencesKey("subtitle_size_scale")
        val SUBTITLE_BACKGROUND = stringPreferencesKey("subtitle_background")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_FONT = stringPreferencesKey("subtitle_font")
        val SUBTITLE_BOTTOM_PADDING = floatPreferencesKey("subtitle_bottom_padding")

        val DOWNLOAD_QUALITY_MBPS = intPreferencesKey("download_quality_mbps")
        val DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
    }

    val sessionFlow: Flow<VelvetSessionState> = context.velvetDataStore.data.map { prefs ->
        VelvetSessionState(
            serverUrl = prefs[Keys.SERVER_URL].orEmpty(),
            serverName = prefs[Keys.SERVER_NAME].orEmpty(),
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            userId = prefs[Keys.USER_ID].orEmpty(),
            username = prefs[Keys.USERNAME].orEmpty(),
            deviceId = prefs[Keys.DEVICE_ID].orEmpty(),
            jellyseerrUrl = prefs[Keys.JELLYSEERR_URL].orEmpty(),
            jellyseerrApiKey = prefs[Keys.JELLYSEERR_API_KEY].orEmpty(),
            jellyseerrCookie = prefs[Keys.JELLYSEERR_COOKIE].orEmpty(),
            jellyseerrUsername = prefs[Keys.JELLYSEERR_USERNAME].orEmpty(),
            themeId = prefs[Keys.THEME_ID] ?: VelvetThemePreset.VELVET_OLED.id,
            enableScanlines = prefs[Keys.ENABLE_SCANLINES] ?: true,
            fullSplashAnimation = prefs[Keys.FULL_SPLASH_ANIMATION] ?: true,
            showPosterRatings = prefs[Keys.SHOW_POSTER_RATINGS] ?: true,
            preferDirectPlay = prefs[Keys.PREFER_DIRECT_PLAY] ?: true,
            maxBitrateMbps = prefs[Keys.MAX_BITRATE_MBPS] ?: 40,
            seekForwardSec = prefs[Keys.SEEK_FORWARD_SEC] ?: 15,
            seekBackwardSec = prefs[Keys.SEEK_BACKWARD_SEC] ?: 10,
            gestureHorizontalSeek = prefs[Keys.GESTURE_HORIZONTAL_SEEK] ?: true,
            gestureLeftBrightness = prefs[Keys.GESTURE_LEFT_BRIGHTNESS] ?: true,
            gestureRightVolume = prefs[Keys.GESTURE_RIGHT_VOLUME] ?: true,
            gestureHoldSpeed = prefs[Keys.GESTURE_HOLD_SPEED] ?: true,
            holdPlaybackSpeed = prefs[Keys.HOLD_PLAYBACK_SPEED] ?: 2.0f,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_PLAYBACK_SPEED] ?: 1.0f,
            playerOrientation = prefs[Keys.PLAYER_ORIENTATION] ?: "landscape",
            playerResizeMode = prefs[Keys.PLAYER_RESIZE_MODE] ?: "fit",
            externalPlayer = prefs[Keys.EXTERNAL_PLAYER] ?: "internal",
            askResumeOrRestart = prefs[Keys.ASK_RESUME_OR_RESTART] ?: false,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT_EPISODE] ?: true,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            bufferForwardSec = prefs[Keys.BUFFER_FORWARD_SEC] ?: 15,
            bufferBackSec = prefs[Keys.BUFFER_BACK_SEC] ?: 10,
            preferredAudioLang = prefs[Keys.PREFERRED_AUDIO_LANG] ?: "system",
            forceStereoAudio = prefs[Keys.FORCE_STEREO_AUDIO] ?: false,
            preferredSubtitleLang = prefs[Keys.PREFERRED_SUBTITLE_LANG] ?: "por",
            subtitleMode = prefs[Keys.SUBTITLE_MODE] ?: "default",
            subtitleSizeScale = prefs[Keys.SUBTITLE_SIZE_SCALE] ?: 1.05f,
            subtitleBackground = prefs[Keys.SUBTITLE_BACKGROUND] ?: "outline",
            subtitleColor = prefs[Keys.SUBTITLE_COLOR] ?: "yellow",
            subtitleFont = prefs[Keys.SUBTITLE_FONT] ?: "sans_bold",
            subtitleBottomPaddingFraction = (prefs[Keys.SUBTITLE_BOTTOM_PADDING] ?: 0.08f).coerceIn(0.00f, 0.45f),
            downloadQualityMbps = prefs[Keys.DOWNLOAD_QUALITY_MBPS] ?: 0,
            downloadWifiOnly = prefs[Keys.DOWNLOAD_WIFI_ONLY] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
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

    suspend fun updateAppearance(
        enableScanlines: Boolean? = null,
        fullSplashAnimation: Boolean? = null,
        showPosterRatings: Boolean? = null,
    ) {
        context.velvetDataStore.edit { p ->
            enableScanlines?.let { p[Keys.ENABLE_SCANLINES] = it }
            fullSplashAnimation?.let { p[Keys.FULL_SPLASH_ANIMATION] = it }
            showPosterRatings?.let { p[Keys.SHOW_POSTER_RATINGS] = it }
        }
    }

    suspend fun updatePlaybackSettings(
        preferDirectPlay: Boolean? = null,
        maxBitrateMbps: Int? = null,
        seekForwardSec: Int? = null,
        seekBackwardSec: Int? = null,
        gestureHorizontalSeek: Boolean? = null,
        gestureLeftBrightness: Boolean? = null,
        gestureRightVolume: Boolean? = null,
        gestureHoldSpeed: Boolean? = null,
        holdPlaybackSpeed: Float? = null,
        defaultPlaybackSpeed: Float? = null,
        playerOrientation: String? = null,
        playerResizeMode: String? = null,
        externalPlayer: String? = null,
        askResumeOrRestart: Boolean? = null,
        autoPlayNextEpisode: Boolean? = null,
        enableHaptics: Boolean? = null,
        bufferForwardSec: Int? = null,
        bufferBackSec: Int? = null,
    ) {
        context.velvetDataStore.edit { p ->
            preferDirectPlay?.let { p[Keys.PREFER_DIRECT_PLAY] = it }
            maxBitrateMbps?.let { p[Keys.MAX_BITRATE_MBPS] = it }
            seekForwardSec?.let { p[Keys.SEEK_FORWARD_SEC] = it.coerceIn(5, 60) }
            seekBackwardSec?.let { p[Keys.SEEK_BACKWARD_SEC] = it.coerceIn(5, 60) }
            gestureHorizontalSeek?.let { p[Keys.GESTURE_HORIZONTAL_SEEK] = it }
            gestureLeftBrightness?.let { p[Keys.GESTURE_LEFT_BRIGHTNESS] = it }
            gestureRightVolume?.let { p[Keys.GESTURE_RIGHT_VOLUME] = it }
            gestureHoldSpeed?.let { p[Keys.GESTURE_HOLD_SPEED] = it }
            holdPlaybackSpeed?.let { p[Keys.HOLD_PLAYBACK_SPEED] = it }
            defaultPlaybackSpeed?.let { p[Keys.DEFAULT_PLAYBACK_SPEED] = it }
            playerOrientation?.let { p[Keys.PLAYER_ORIENTATION] = it }
            playerResizeMode?.let { p[Keys.PLAYER_RESIZE_MODE] = it }
            externalPlayer?.let { p[Keys.EXTERNAL_PLAYER] = it }
            askResumeOrRestart?.let { p[Keys.ASK_RESUME_OR_RESTART] = it }
            autoPlayNextEpisode?.let { p[Keys.AUTO_PLAY_NEXT_EPISODE] = it }
            enableHaptics?.let { p[Keys.ENABLE_HAPTICS] = it }
            bufferForwardSec?.let { p[Keys.BUFFER_FORWARD_SEC] = it.coerceIn(5, 60) }
            bufferBackSec?.let { p[Keys.BUFFER_BACK_SEC] = it.coerceIn(5, 60) }
        }
    }

    suspend fun updateAudioSubtitleSettings(
        preferredAudioLang: String? = null,
        forceStereoAudio: Boolean? = null,
        preferredSubtitleLang: String? = null,
        subtitleMode: String? = null,
        subtitleSizeScale: Float? = null,
        subtitleBackground: String? = null,
        subtitleColor: String? = null,
        subtitleFont: String? = null,
        subtitleBottomPaddingFraction: Float? = null,
    ) {
        context.velvetDataStore.edit { p ->
            preferredAudioLang?.let { p[Keys.PREFERRED_AUDIO_LANG] = it }
            forceStereoAudio?.let { p[Keys.FORCE_STEREO_AUDIO] = it }
            preferredSubtitleLang?.let { p[Keys.PREFERRED_SUBTITLE_LANG] = it }
            subtitleMode?.let { p[Keys.SUBTITLE_MODE] = it }
            subtitleSizeScale?.let { p[Keys.SUBTITLE_SIZE_SCALE] = it }
            subtitleBackground?.let { p[Keys.SUBTITLE_BACKGROUND] = it }
            subtitleColor?.let { p[Keys.SUBTITLE_COLOR] = it }
            subtitleFont?.let { p[Keys.SUBTITLE_FONT] = it }
            subtitleBottomPaddingFraction?.let { p[Keys.SUBTITLE_BOTTOM_PADDING] = it.coerceIn(0.00f, 0.45f) }
        }
    }

    suspend fun updateDownloadAndSystem(
        downloadQualityMbps: Int? = null,
        downloadWifiOnly: Boolean? = null,
        autoCheckUpdates: Boolean? = null,
    ) {
        context.velvetDataStore.edit { p ->
            downloadQualityMbps?.let { p[Keys.DOWNLOAD_QUALITY_MBPS] = it }
            downloadWifiOnly?.let { p[Keys.DOWNLOAD_WIFI_ONLY] = it }
            autoCheckUpdates?.let { p[Keys.AUTO_CHECK_UPDATES] = it }
        }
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

    suspend fun clearJellyseerr() {
        context.velvetDataStore.edit {
            it.remove(Keys.JELLYSEERR_URL)
            it.remove(Keys.JELLYSEERR_API_KEY)
            it.remove(Keys.JELLYSEERR_COOKIE)
            it.remove(Keys.JELLYSEERR_USERNAME)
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
