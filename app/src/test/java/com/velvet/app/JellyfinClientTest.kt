package com.velvet.app

import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinApi
import com.velvet.app.data.remote.jellyfin.JellyfinAuthInterceptor
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.remote.jellyfin.UserItemDataDto
import com.velvet.app.ui.theme.VelvetThemePreset
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class JellyfinClientTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    @Test
    fun `auth header follows Jellyfin 10_9+ MediaBrowser spec`() {
        val withoutToken = JellyfinAuthInterceptor.buildAuthHeader(
            client = "Velvet",
            device = "Pixel 9",
            deviceId = "velvet-123",
            version = "1.0.0",
            token = "",
        )
        assertEquals(
            "MediaBrowser Client=\"Velvet\", Device=\"Pixel 9\", DeviceId=\"velvet-123\", Version=\"1.0.0\"",
            withoutToken,
        )

        val withToken = JellyfinAuthInterceptor.buildAuthHeader(
            client = "Velvet",
            device = "Pixel 9",
            deviceId = "velvet-123",
            version = "1.0.0",
            token = "secret-tok",
        )
        assertTrue(withToken.endsWith(", Token=\"secret-tok\""))
    }

    @Test
    fun `url builder builds direct stream, hls transcode, and download URLs`() {
        val direct = JellyfinUrlBuilder.directStreamUrl(
            serverUrl = "https://jf.example.com/",
            itemId = "abc123",
            mediaSourceId = "ms1",
            accessToken = "tok1",
        )
        assertEquals(
            "https://jf.example.com/Videos/abc123/stream?static=true&mediaSourceId=ms1&api_key=tok1",
            direct,
        )

        val hls = JellyfinUrlBuilder.hlsTranscodeUrl(
            serverUrl = "https://jf.example.com",
            itemId = "abc123",
            mediaSourceId = "ms1",
            accessToken = "tok1",
            deviceId = "dev1",
            playSessionId = "ps1",
            maxBitrateBps = 20_000_000L,
            audioStreamIndex = 2,
        )
        assertTrue(hls.startsWith("https://jf.example.com/Videos/abc123/main.m3u8?"))
        assertTrue(hls.contains("PlaySessionId=ps1"))
        assertTrue(hls.contains("AudioStreamIndex=2"))

        val dlOrig = JellyfinUrlBuilder.downloadUrl("https://jf.example.com", "abc123", "tok1", 0)
        assertEquals("https://jf.example.com/Items/abc123/Download?api_key=tok1", dlOrig)

        val dlTrans = JellyfinUrlBuilder.downloadUrl("https://jf.example.com", "abc123", "tok1", 8)
        assertTrue(dlTrans.contains("maxStreamingBitrate=8000000"))
    }

    @Test
    fun `jellyfin api parses future server payload with extra unknown fields`() = runTest {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ServerName": "Casa Velvet",
                  "Version": "10.11.2",
                  "Id": "srv-999",
                  "SomeFutureField2027": { "nested": true }
                }
                """.trimIndent(),
            ),
        )
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(JellyfinApi::class.java)

            val info = api.getPublicSystemInfo()
            assertEquals("Casa Velvet", info.serverName)
            assertEquals("10.11.2", info.version)
            assertEquals("srv-999", info.id)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `base item calculates runtime, progress, and episode code`() {
        val item = BaseItemDto(
            id = "ep1",
            name = "Pilot",
            type = "Episode",
            parentIndexNumber = 2,
            indexNumber = 5,
            runTimeTicks = 36_000_000_000L, // 60 minutes
            userData = UserItemDataDto(playbackPositionTicks = 18_000_000_000L), // 30 minutes
        )
        assertEquals(60, item.runtimeMinutes)
        assertEquals(0.5f, item.playbackProgressFraction, 0.01f)
        assertEquals("30m rest.", item.remainingMinutesLabel)
        assertEquals("T2 • E5", item.episodeCode)
    }

    @Test
    fun `normalizeUrl and theme presets work predictably`() {
        assertEquals("http://192.168.1.5:8096", PreferencesStore.normalizeUrl("192.168.1.5:8096/"))
        assertEquals("https://media.site.com", PreferencesStore.normalizeUrl("  https://media.site.com/// "))
        assertEquals(VelvetThemePreset.VELVET_OLED, VelvetThemePreset.fromId("unknown"))
        assertEquals(VelvetThemePreset.CRIMSON_NOIR, VelvetThemePreset.fromId("crimson_noir"))
        assertEquals(5, VelvetThemePreset.entries.size)
        assertNotNull(VelvetThemePreset.OBSIDIAN_MONO.accent)
    }

    @Test
    fun `player duration and download byte formatters format cleanly`() {
        assertEquals("00:00", com.velvet.app.ui.screens.player.formatDuration(0L))
        assertEquals("05:09", com.velvet.app.ui.screens.player.formatDuration(309_000L))
        assertEquals("1:05:09", com.velvet.app.ui.screens.player.formatDuration(3_909_000L))

        assertEquals("0 MB", com.velvet.app.ui.screens.downloads.formatBytes(0L))
        assertTrue(com.velvet.app.ui.screens.downloads.formatBytes(524_288_000L).contains("MB"))
        assertTrue(com.velvet.app.ui.screens.downloads.formatBytes(2_147_483_648L).contains("GB"))
    }

    @Test
    fun `hls url omits BreakOnNonKeyFrames, DirectPlayProfile advertises mkv ac3 eac3, and ActiveEncodings DELETE works`() = runTest {
        val hls = JellyfinUrlBuilder.hlsTranscodeUrl(
            serverUrl = "https://jf.example.com",
            itemId = "m1",
            mediaSourceId = "ms1",
            accessToken = "tok",
            deviceId = "dev-9",
            playSessionId = "ps-42",
            maxBitrateBps = 20_000_000L,
        )
        assertTrue(!hls.contains("BreakOnNonKeyFrames", ignoreCase = true))

        val profile = com.velvet.app.data.remote.jellyfin.DeviceProfileDto.defaultAndroid()
        val dp = profile.directPlayProfiles.first()
        assertTrue(dp.container.contains("mkv"))
        assertTrue(dp.audioCodec!!.contains("ac3"))
        assertTrue(dp.audioCodec!!.contains("eac3"))
        assertTrue(dp.audioCodec!!.contains("dts"))

        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(204))
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(JellyfinApi::class.java)

            api.stopActiveEncodings(deviceId = "dev-9", playSessionId = "ps-42")
            val recorded = server.takeRequest()
            assertEquals("DELETE", recorded.method)
            assertEquals("/Videos/ActiveEncodings?deviceId=dev-9&playSessionId=ps-42", recorded.path)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `subtitle url always requests WebVTT, detects bitmap subtitle codecs, and logoutSession posts to Sessions Logout`() = runTest {
        val embeddedSrt = com.velvet.app.data.remote.jellyfin.MediaStream(
            index = 3,
            type = "Subtitle",
            codec = "subrip",
            language = "por",
            isExternal = false,
            deliveryUrl = null,
        )
        val externalAss = com.velvet.app.data.remote.jellyfin.MediaStream(
            index = 4,
            type = "Subtitle",
            codec = "ass",
            language = "eng",
            isExternal = true,
            deliveryUrl = "/Videos/item1/ms1/Subtitles/4/0/Stream.ass",
        )
        assertEquals(
            "https://jf.example.com/Videos/item1/ms1/Subtitles/3/0/Stream.vtt?api_key=tok",
            JellyfinUrlBuilder.subtitleUrl("https://jf.example.com/", "item1", "ms1", embeddedSrt, "tok"),
        )
        assertEquals(
            "https://jf.example.com/Videos/item1/ms1/Subtitles/4/0/Stream.vtt?api_key=tok",
            JellyfinUrlBuilder.subtitleUrl("https://jf.example.com", "item1", "ms1", externalAss, "tok"),
        )

        assertTrue(JellyfinUrlBuilder.isBitmapSubtitleCodec("pgssub"))
        assertTrue(JellyfinUrlBuilder.isBitmapSubtitleCodec("dvdsub"))
        assertTrue(JellyfinUrlBuilder.isBitmapSubtitleCodec("vobsub"))
        assertTrue(!JellyfinUrlBuilder.isBitmapSubtitleCodec("subrip"))
        assertTrue(!JellyfinUrlBuilder.isBitmapSubtitleCodec("ass"))
        assertTrue(!JellyfinUrlBuilder.isBitmapSubtitleCodec("webvtt"))

        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(204))
        server.start()
        try {
            val api = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(JellyfinApi::class.java)

            api.logoutSession()
            val req = server.takeRequest()
            assertEquals("POST", req.method)
            assertEquals("/Sessions/Logout", req.path)
        } finally {
            server.shutdown()
        }
    }
}
