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
        assertEquals("fit", defaults.playerResizeMode)
    }
}
