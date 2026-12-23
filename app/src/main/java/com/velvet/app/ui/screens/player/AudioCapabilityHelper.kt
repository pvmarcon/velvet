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
        val fullSubs = subStreams.filter { !it.isForced }
        val forcedSubs = subStreams.filter { it.isForced }
        val defaultIdx = source?.defaultSubtitleStreamIndex

        fun pickBestFullForLang(): MediaStream? {
            val langFull = fullSubs.filter { matchesLanguage(it.language, preferredLanguage) }
            if (langFull.isEmpty()) return null
            return langFull.firstOrNull { it.isExternal }
                ?: langFull.firstOrNull { it.index == defaultIdx }
                ?: langFull.firstOrNull { it.isDefault }
                ?: langFull.first()
        }

        return when (mode) {
            "forced" -> forcedSubs.firstOrNull { matchesLanguage(it.language, preferredLanguage) }
                ?: forcedSubs.firstOrNull()
            "always" -> pickBestFullForLang()
                ?: forcedSubs.firstOrNull { matchesLanguage(it.language, preferredLanguage) }
                ?: fullSubs.firstOrNull { it.isDefault }
                ?: fullSubs.firstOrNull()
                ?: subStreams.first()
            else -> {
                pickBestFullForLang()
                    ?: defaultIdx?.let { idx -> fullSubs.firstOrNull { it.index == idx } }
                    ?: defaultIdx?.let { idx -> subStreams.firstOrNull { it.index == idx } }
                    ?: forcedSubs.firstOrNull { matchesLanguage(it.language, preferredLanguage) }
            }
        }
    }

    /**
     * Maps a Jellyfin embedded subtitle [MediaStream] to its 0-based ordinal among embedded
     * (`isExternal == false`) subtitle streams only, so external sidecars and audio tracks
     * never shift the ExoPlayer internal track index. Returns -1 for external subtitles.
     */
    fun embeddedSubtitleOrdinal(
        stream: MediaStream,
        allSubStreams: List<MediaStream>,
    ): Int {
        if (stream.isExternal) return -1
        return allSubStreams
            .filter { it.type == "Subtitle" && !it.isExternal }
            .indexOfFirst { it.index == stream.index }
    }

    /**
     * Returns only the subtitle streams that should be attached as HTTP sidecars.
     * In Direct Play, ONLY external subtitles (`isExternal == true`) are loaded via HTTP so
     * Jellyfin never runs FFmpeg to extract embedded MKV subtitle tracks.
     * In HLS transcode (where the container subtitles aren't present in the .ts segments),
     * external subtitles plus at most the single currently selected non-bitmap embedded track
     * are attached.
     */
    fun sidecarSubtitleStreams(
        allStreams: List<MediaStream>,
        useDirectPlay: Boolean,
        selectedSubIndex: Int?,
        isBitmapCodec: (String?) -> Boolean,
    ): List<MediaStream> {
        return allStreams.filter { sub ->
            if (sub.type != "Subtitle" || isBitmapCodec(sub.codec)) return@filter false
            if (sub.isExternal) return@filter true
            !useDirectPlay && selectedSubIndex != null && sub.index == selectedSubIndex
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
