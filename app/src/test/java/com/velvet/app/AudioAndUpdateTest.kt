package com.velvet.app

import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.remote.jellyfin.MediaStream
import com.velvet.app.data.update.AppUpdateManager
import com.velvet.app.data.update.GitHubReleaseAssetDto
import com.velvet.app.data.update.GitHubReleaseDto
import com.velvet.app.ui.screens.player.AudioCapabilityHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioAndUpdateTest {

    @Test
    fun `audio capability helper enables AC3 EAC3 DTS TrueHD direct play with bundled FFmpeg and falls back without it`() {
        val phoneDecoders = setOf("audio/mp4a-latm", "audio/mpeg", "audio/opus", "audio/flac")

        // With bundled Jellyfin Media3 FFmpeg decoder: Direct Play works locally (0 server FFmpeg!)
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("aac", 2, phoneDecoders, hasBundledFfmpeg = true))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("ac3", 6, phoneDecoders, hasBundledFfmpeg = true))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("eac3", 6, phoneDecoders, hasBundledFfmpeg = true))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("dts", 6, phoneDecoders, hasBundledFfmpeg = true))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("truehd", 8, phoneDecoders, hasBundledFfmpeg = true))

        // Without FFmpeg decoder: safely falls back to server audio transcode on phones lacking Dolby/DTS
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("ac3", 6, phoneDecoders, hasBundledFfmpeg = false))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("eac3", 6, phoneDecoders, hasBundledFfmpeg = false))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("dts", 6, phoneDecoders, hasBundledFfmpeg = false))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("truehd", 8, phoneDecoders, hasBundledFfmpeg = false))

        val tvDecodersWithDolby = phoneDecoders + setOf("audio/ac3", "audio/eac3", "audio/vnd.dts")
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("ac3", 6, tvDecodersWithDolby, hasBundledFfmpeg = false))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("dts", 6, tvDecodersWithDolby, hasBundledFfmpeg = false))
    }

    @Test
    fun `audio capability helper resolves default audio stream cleanly`() {
        val source = MediaSourceInfo(
            id = "ms1",
            defaultAudioStreamIndex = 2,
            mediaStreams = listOf(
                MediaStream(index = 0, type = "Video", codec = "hevc"),
                MediaStream(index = 1, type = "Audio", codec = "ac3", language = "eng"),
                MediaStream(index = 2, type = "Audio", codec = "eac3", language = "por", isDefault = true),
            ),
        )
        assertEquals(2, AudioCapabilityHelper.resolveAudioStream(source, null)?.index)
        assertEquals(1, AudioCapabilityHelper.resolveAudioStream(source, 1)?.index)
        assertTrue(AudioCapabilityHelper.canDirectPlayAudio(source, null, setOf("audio/mp4a-latm"), hasBundledFfmpeg = true))
        assertFalse(AudioCapabilityHelper.canDirectPlayAudio(source, null, setOf("audio/mp4a-latm"), hasBundledFfmpeg = false))
    }

    @Test
    fun `app update manager compares versions and picks latest release APK`() {
        assertTrue(AppUpdateManager.isNewerVersion("1.0.3", "1.0.2"))
        assertTrue(AppUpdateManager.isNewerVersion("1.1.0", "1.0.9"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0.2", "1.0.2"))
        assertFalse(AppUpdateManager.isNewerVersion("1.0.1", "1.0.2"))

        val releases = listOf(
            GitHubReleaseDto(
                tagName = "nightly-latest",
                name = "Velvet Latest Build (1.0.5)",
                body = "Audio fix + Linear UI",
                htmlUrl = "https://github.com/pvmarcon/velvet/releases/tag/nightly-latest",
                prerelease = true,
                assets = listOf(
                    GitHubReleaseAssetDto("velvet-1.0.5-debug.apk", 22_000_000L, "https://example.com/debug.apk"),
                    GitHubReleaseAssetDto("velvet-1.0.5-release.apk", 3_000_000L, "https://example.com/release.apk"),
                ),
            ),
        )

        val update = AppUpdateManager.findBestUpdate(releases, "1.0.2")
        assertNotNull(update)
        assertEquals("1.0.5", update!!.latestVersion)
        assertEquals("https://example.com/release.apk", update.apkDownloadUrl)

        assertNull(AppUpdateManager.findBestUpdate(releases, "1.0.5"))
        assertNull(AppUpdateManager.findBestUpdate(releases, "1.0.6"))
    }

    @Test
    fun `audio and subtitle resolvers honor language preferences, modes, and force stereo`() {
        val source = MediaSourceInfo(
            id = "ms2",
            mediaStreams = listOf(
                MediaStream(index = 1, type = "Audio", codec = "aac", channels = 6, language = "eng", isDefault = true),
                MediaStream(index = 2, type = "Audio", codec = "aac", channels = 2, language = "por"),
                MediaStream(index = 3, type = "Subtitle", codec = "srt", language = "eng", isDefault = true),
                MediaStream(index = 4, type = "Subtitle", codec = "srt", language = "por", isForced = true),
            ),
        )

        assertEquals(2, AudioCapabilityHelper.resolveAudioStream(source, null, preferredLanguage = "por")?.index)
        assertEquals(1, AudioCapabilityHelper.resolveAudioStream(source, null, preferredLanguage = "eng")?.index)

        // Force stereo rejects 6ch direct play
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("aac", 6, forceStereo = true))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("aac", 2, forceStereo = true))

        // Subtitle modes
        assertEquals(4, AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "forced")?.index)
        assertNull(AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "off"))
        assertEquals(4, AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "always")?.index)

        val stats = com.velvet.app.data.repository.StorageStats(
            totalDeviceBytes = 100_000L,
            usedDeviceBytes = 80_000L,
            appDownloadsBytes = 10_000L,
            appCacheBytes = 5_000L,
        )
        assertEquals(0.15f, stats.appFraction, 0.001f)
        assertEquals(0.65f, stats.otherUsedFraction, 0.001f)
    }

    @Test
    fun `session defaults use Cinema Yellow subtitles and fit resize mode`() {
        val defaults = com.velvet.app.data.local.VelvetSessionState()
        assertEquals("yellow", defaults.subtitleColor)
        assertEquals("sans_bold", defaults.subtitleFont)
        assertEquals("outline", defaults.subtitleBackground)
        assertEquals(1.05f, defaults.subtitleSizeScale, 0.001f)
        assertEquals(0.08f, defaults.subtitleBottomPaddingFraction, 0.001f)
        assertEquals("fit", defaults.playerResizeMode)
        assertEquals("landscape", defaults.playerOrientation)
    }

    @Test
    fun `subtitle auto-selection prioritizes full non-forced track and formats forced label`() {
        // Mirrors real MKV layout: idx=3 is PT-BR Forced (marked default), idx=4 is PT-BR Full, idx=5 is Czech
        val source = MediaSourceInfo(
            id = "ms_home_alone",
            defaultSubtitleStreamIndex = 3,
            mediaStreams = listOf(
                MediaStream(index = 0, type = "Video", codec = "h264"),
                MediaStream(index = 1, type = "Audio", codec = "ac3", language = "eng"),
                MediaStream(index = 2, type = "Audio", codec = "ac3", language = "por"),
                MediaStream(index = 3, type = "Subtitle", codec = "subrip", language = "por", displayTitle = "Portuguese (Brazil)", isDefault = true, isForced = true),
                MediaStream(index = 4, type = "Subtitle", codec = "subrip", language = "por", displayTitle = "Portuguese (Brazil)", isForced = false),
                MediaStream(index = 5, type = "Subtitle", codec = "subrip", language = "ces", displayTitle = "Czech", isForced = false),
            ),
        )

        // Default and Always modes MUST pick idx=4 (full), NOT idx=3 (forced)
        assertEquals(4, AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "default")?.index)
        assertEquals(4, AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "always")?.index)
        // Forced mode explicitly picks idx=3
        assertEquals(3, AudioCapabilityHelper.resolveSubtitleStream(source, null, preferredLanguage = "por", mode = "forced")?.index)

        // Forced label clearly shows [Forçada]
        assertEquals("Portuguese (Brazil) [Forçada]", source.mediaStreams[3].friendlyLabel)
        assertEquals("Portuguese (Brazil)", source.mediaStreams[4].friendlyLabel)
    }

    @Test
    fun `direct play only attaches external sidecars and embedded ordinal ignores external tracks`() {
        // Mirrors Rio (2011): idx=0 external .srt, idx=1 video, idx=2..3 audio, idx=4..5 embedded MKV subs
        val streams = listOf(
            MediaStream(index = 0, type = "Subtitle", codec = "srt", language = "por", isExternal = true),
            MediaStream(index = 1, type = "Video", codec = "h264"),
            MediaStream(index = 2, type = "Audio", codec = "dts", language = "eng"),
            MediaStream(index = 3, type = "Audio", codec = "ac3", language = "por"),
            MediaStream(index = 4, type = "Subtitle", codec = "subrip", language = "por", isExternal = false),
            MediaStream(index = 5, type = "Subtitle", codec = "subrip", language = "eng", isExternal = false),
        )

        // Direct Play: ONLY external subtitle idx=0 gets an HTTP sidecar (0 embedded FFmpeg extraction!)
        val directSidecars = AudioCapabilityHelper.sidecarSubtitleStreams(
            allStreams = streams,
            useDirectPlay = true,
            selectedSubIndex = 4,
            isBitmapCodec = { false },
        )
        assertEquals(listOf(0), directSidecars.map { it.index })

        // HLS: external idx=0 + ONLY the single selected embedded subtitle idx=4 (never idx=5!)
        val hlsSidecars = AudioCapabilityHelper.sidecarSubtitleStreams(
            allStreams = streams,
            useDirectPlay = false,
            selectedSubIndex = 4,
            isBitmapCodec = { false },
        )
        assertEquals(listOf(0, 4), hlsSidecars.map { it.index })

        // Embedded ordinal mapping: external returns -1, first embedded (idx=4) returns 0, second (idx=5) returns 1
        val subStreams = streams.filter { it.type == "Subtitle" }
        assertEquals(-1, AudioCapabilityHelper.embeddedSubtitleOrdinal(streams[0], subStreams))
        assertEquals(0, AudioCapabilityHelper.embeddedSubtitleOrdinal(streams[4], subStreams))
        assertEquals(1, AudioCapabilityHelper.embeddedSubtitleOrdinal(streams[5], subStreams))
    }

    @Test
    fun `HEVC HLS transcoding profile and URL use fMP4 container while H264 uses ts`() {
        val profile = com.velvet.app.data.remote.jellyfin.DeviceProfileDto.defaultAndroid()
        val hevcProfile = profile.transcodingProfiles.firstOrNull { it.videoCodec.contains("hevc") }
        assertNotNull(hevcProfile)
        assertEquals("mp4", hevcProfile!!.container)
        assertEquals("hls", hevcProfile.protocol)

        val hevcUrl = com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder.hlsTranscodeUrl(
            serverUrl = "https://jf.example.com",
            itemId = "item1",
            mediaSourceId = "ms1",
            accessToken = "tok",
            deviceId = "dev1",
            playSessionId = "ps1",
            maxBitrateBps = 40_000_000L,
            sourceVideoCodec = "hevc",
        )
        assertTrue(hevcUrl.contains("SegmentContainer=mp4"))
        assertTrue(hevcUrl.contains("VideoCodec=hevc,h264"))

        val h264Url = com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder.hlsTranscodeUrl(
            serverUrl = "https://jf.example.com",
            itemId = "item1",
            mediaSourceId = "ms1",
            accessToken = "tok",
            deviceId = "dev1",
            playSessionId = "ps1",
            maxBitrateBps = 40_000_000L,
            sourceVideoCodec = "h264",
        )
        assertTrue(h264Url.contains("SegmentContainer=ts"))
        assertTrue(h264Url.contains("VideoCodec=h264"))

        // Video decoder failure forces H.264 even when source is HEVC
        val forcedH264Url = com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder.hlsTranscodeUrl(
            serverUrl = "https://jf.example.com",
            itemId = "item1",
            mediaSourceId = "ms1",
            accessToken = "tok",
            deviceId = "dev1",
            playSessionId = "ps1",
            maxBitrateBps = 40_000_000L,
            sourceVideoCodec = "hevc",
            forceH264 = true,
        )
        assertTrue(forcedH264Url.contains("VideoCodec=h264"))
        assertFalse(forcedH264Url.contains("VideoCodec=hevc"))

        // DeviceProfile allows AAC 5.1 (up to 8ch) DirectPlay
        assertTrue(profile.codecProfiles.any { it.codec?.contains("aac") == true })
    }

    @Test
    fun `playback telemetry always serializes PositionTicks and PlayMethod even at default values`() {
        val json = kotlinx.serialization.json.Json { encodeDefaults = false }
        val stopJson = json.encodeToString(
            com.velvet.app.data.remote.jellyfin.PlaybackStopInfo.serializer(),
            com.velvet.app.data.remote.jellyfin.PlaybackStopInfo(
                itemId = "item1",
                mediaSourceId = "ms1",
                playSessionId = "ps1",
                positionTicks = 0L,
            ),
        )
        assertTrue(stopJson.contains("\"PositionTicks\":0"))

        val startJson = json.encodeToString(
            com.velvet.app.data.remote.jellyfin.PlaybackStartInfo.serializer(),
            com.velvet.app.data.remote.jellyfin.PlaybackStartInfo(
                itemId = "item1",
                mediaSourceId = "ms1",
                playSessionId = "ps1",
                positionTicks = 0L,
                playMethod = "Transcode",
            ),
        )
        assertTrue(startJson.contains("\"PositionTicks\":0"))
        assertTrue(startJson.contains("\"PlayMethod\":\"Transcode\""))
    }

    @Test
    fun `external player target parsing and SRT subtitle URL work cleanly`() {
        assertEquals("internal", com.velvet.app.data.local.VelvetSessionState().externalPlayer)
        assertEquals(
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.VLC,
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.fromId("vlc"),
        )
        assertEquals(
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.MX_PLAYER,
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.fromId("mxplayer"),
        )
        assertEquals(
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.INTERNAL,
            com.velvet.app.ui.screens.player.ExternalPlayerTarget.fromId("unknown"),
        )

        val srtUrl = com.velvet.app.ui.screens.player.ExternalPlayerLauncher.buildExternalSubtitleSrtUrl(
            serverUrl = "https://jf.example.com/",
            itemId = "item42",
            mediaSourceId = "ms42",
            subIndex = 0,
            accessToken = "tok123",
        )
        assertEquals("https://jf.example.com/Videos/item42/ms42/Subtitles/0/0/Stream.srt?api_key=tok123", srtUrl)
    }
}
