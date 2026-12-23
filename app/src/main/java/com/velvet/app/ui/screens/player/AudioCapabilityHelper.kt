package com.velvet.app.ui.screens.player

import android.media.MediaCodecList
import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.remote.jellyfin.MediaStream
import java.util.Locale

object AudioCapabilityHelper {

    private val universallySupportedCodecs = setOf(
        "aac", "mp3", "mp4a", "opus", "vorbis", "flac", "pcm", "pcm_s16le", "pcm_s24le",
    )

    // Decoded locally in software via bundled org.jellyfin.media3:media3-ffmpeg-decoder
    private val ffmpegExtensionCodecs = setOf(
        "ac3", "eac3", "ec-3", "dts", "dca", "truehd", "mlp", "alac", "wmav2",
    )

    fun codecToMimeType(codec: String?): String? {
        return when (codec?.lowercase()?.trim()) {
            "aac", "mp4a" -> "audio/mp4a-latm"
            "mp3" -> "audio/mpeg"
            "opus" -> "audio/opus"
            "vorbis" -> "audio/vorbis"
            "flac" -> "audio/flac"
            "ac3" -> "audio/ac3"
            "eac3", "ec-3" -> "audio/eac3"
            "dts", "dca" -> "audio/vnd.dts"
            "truehd", "mlp" -> "audio/true-hd"
            "alac" -> "audio/alac"
            else -> null
        }
    }

    fun matchesLanguage(streamLang: String?, preferred: String): Boolean {
        if (streamLang.isNullOrBlank()) return false
        val norm = streamLang.lowercase()
        return when (preferred.lowercase()) {
            "por", "pt", "pt-br" -> norm.startsWith("por") || norm.startsWith("pt") || norm.contains("pob")
            "eng", "en" -> norm.startsWith("eng") || norm == "en"
            "jpn", "ja" -> norm.startsWith("jpn") || norm == "ja"
            "spa", "es" -> norm.startsWith("spa") || norm == "es"
            "system" -> {
                val sys = Locale.getDefault().isO3Language.lowercase()
                val sys2 = Locale.getDefault().language.lowercase()
                norm.startsWith(sys) || norm.startsWith(sys2)
            }
            else -> false
        }
    }

    fun resolveAudioStream(
        source: MediaSourceInfo?,
        requestedIndex: Int?,
        preferredLanguage: String = "original",
    ): MediaStream? {
        val audioStreams = source?.mediaStreams.orEmpty().filter { it.type == "Audio" }
        if (audioStreams.isEmpty()) return null
        if (requestedIndex != null) {
            audioStreams.firstOrNull { it.index == requestedIndex }?.let { return it }
        }
        if (preferredLanguage != "original") {
            audioStreams.firstOrNull { matchesLanguage(it.language, preferredLanguage) }?.let { return it }
        }
        val defaultIdx = source?.defaultAudioStreamIndex
        if (defaultIdx != null) {
            audioStreams.firstOrNull { it.index == defaultIdx }?.let { return it }
        }
        return audioStreams.firstOrNull { it.isDefault } ?: audioStreams.first()
    }

    fun resolveSubtitleStream(
        source: MediaSourceInfo?,
        requestedIndex: Int?,
        preferredLanguage: String = "por",
        mode: String = "default",
    ): MediaStream? {
        if (requestedIndex == -1 || mode == "off" || preferredLanguage == "off") return null
        val subStreams = source?.mediaStreams.orEmpty().filter { it.type == "Subtitle" }
        if (subStreams.isEmpty()) return null
        if (requestedIndex != null) {
            return subStreams.firstOrNull { it.index == requestedIndex }
        }
        return when (mode) {
            "forced" -> subStreams.firstOrNull { it.isForced && matchesLanguage(it.language, preferredLanguage) }
                ?: subStreams.firstOrNull { it.isForced }
            "always" -> subStreams.firstOrNull { matchesLanguage(it.language, preferredLanguage) }
                ?: subStreams.firstOrNull { it.isDefault }
                ?: subStreams.first()
            else -> {
                val defaultIdx = source?.defaultSubtitleStreamIndex
                if (defaultIdx != null) {
                    subStreams.firstOrNull { it.index == defaultIdx }
                } else {
                    subStreams.firstOrNull { matchesLanguage(it.language, preferredLanguage) && (it.isDefault || it.isForced) }
                        ?: subStreams.firstOrNull { matchesLanguage(it.language, preferredLanguage) }
                }
            }
        }
    }

    fun isCodecDirectlyDecodable(
        codec: String?,
        channels: Int? = null,
        deviceDecoderMimes: Set<String>? = null,
        forceStereo: Boolean = false,
        hasBundledFfmpeg: Boolean = true,
    ): Boolean {
        val normalized = codec?.lowercase()?.trim().orEmpty()
        if (normalized.isEmpty()) return false
        if (forceStereo && (channels ?: 2) > 2) return false
        if (normalized in universallySupportedCodecs) return true
        if (hasBundledFfmpeg && normalized in ffmpegExtensionCodecs) return true

        val mime = codecToMimeType(normalized) ?: return false
        val available = deviceDecoderMimes ?: queryDeviceAudioDecoderMimes()
        if (mime !in available) return false
        if (normalized in setOf("dts", "dca", "truehd", "mlp")) return false
        return (channels ?: 2) <= 6
    }

    fun canDirectPlayAudio(
        source: MediaSourceInfo?,
        requestedAudioIndex: Int?,
        deviceDecoderMimes: Set<String>? = null,
        preferredLanguage: String = "original",
        forceStereo: Boolean = false,
        hasBundledFfmpeg: Boolean = true,
    ): Boolean {
        val stream = resolveAudioStream(source, requestedAudioIndex, preferredLanguage) ?: return true
        return isCodecDirectlyDecodable(stream.codec, stream.channels, deviceDecoderMimes, forceStereo, hasBundledFfmpeg)
    }

    private fun queryDeviceAudioDecoderMimes(): Set<String> {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.ALL_CODECS)
            buildSet {
                for (info in list.codecInfos) {
                    if (info.isEncoder) continue
                    for (type in info.supportedTypes) {
                        if (type.startsWith("audio/", ignoreCase = true)) {
                            add(type.lowercase())
                        }
                    }
                }
            }
        }.getOrDefault(emptySet())
    }
}
