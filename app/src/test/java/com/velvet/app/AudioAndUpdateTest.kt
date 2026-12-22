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
    fun `audio capability helper forces transcode for unsupported AC3 EAC3 DTS TrueHD codecs`() {
        val phoneDecoders = setOf("audio/mp4a-latm", "audio/mpeg", "audio/opus", "audio/flac")

        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("aac", 2, phoneDecoders))
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("opus", 2, phoneDecoders))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("ac3", 6, phoneDecoders))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("eac3", 6, phoneDecoders))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("dts", 6, phoneDecoders))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("truehd", 8, phoneDecoders))

        val tvDecodersWithDolby = phoneDecoders + setOf("audio/ac3", "audio/eac3", "audio/vnd.dts")
        assertTrue(AudioCapabilityHelper.isCodecDirectlyDecodable("ac3", 6, tvDecodersWithDolby))
        assertFalse(AudioCapabilityHelper.isCodecDirectlyDecodable("dts", 6, tvDecodersWithDolby))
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
        assertFalse(AudioCapabilityHelper.canDirectPlayAudio(source, null, setOf("audio/mp4a-latm")))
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
}
