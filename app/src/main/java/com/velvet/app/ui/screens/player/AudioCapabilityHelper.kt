package com.velvet.app.ui.screens.player

import android.media.MediaCodecList
import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.remote.jellyfin.MediaStream

object AudioCapabilityHelper {

    private val universallySupportedCodecs = setOf(
        "aac", "mp3", "mp4a", "opus", "vorbis", "flac", "pcm", "pcm_s16le", "pcm_s24le",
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
            else -> null
        }
    }

    fun resolveAudioStream(source: MediaSourceInfo?, requestedIndex: Int?): MediaStream? {
        val audioStreams = source?.mediaStreams.orEmpty().filter { it.type == "Audio" }
        if (audioStreams.isEmpty()) return null
        if (requestedIndex != null) {
            audioStreams.firstOrNull { it.index == requestedIndex }?.let { return it }
        }
        val defaultIdx = source?.defaultAudioStreamIndex
        if (defaultIdx != null) {
            audioStreams.firstOrNull { it.index == defaultIdx }?.let { return it }
        }
        return audioStreams.firstOrNull { it.isDefault } ?: audioStreams.first()
    }

    fun isCodecDirectlyDecodable(
        codec: String?,
        channels: Int? = null,
        deviceDecoderMimes: Set<String>? = null,
    ): Boolean {
        val normalized = codec?.lowercase()?.trim().orEmpty()
        if (normalized.isEmpty()) return false
        if (normalized in universallySupportedCodecs) {
            // Multi-channel (>2ch) AAC/FLAC/Opus is generally downmixed cleanly by Android MediaCodec
            return true
        }
        // AC3 / EAC3 / DTS / TrueHD often fail silently on phones without Dolby/DTS decoders
        val mime = codecToMimeType(normalized) ?: return false
        val available = deviceDecoderMimes ?: queryDeviceAudioDecoderMimes()
        if (mime !in available) return false
        // Even if listed, >6 channels or TrueHD/DTS frequently require passthrough hardware
        if (normalized in setOf("dts", "dca", "truehd", "mlp")) return false
        return (channels ?: 2) <= 6
    }

    fun canDirectPlayAudio(
        source: MediaSourceInfo?,
        requestedAudioIndex: Int?,
        deviceDecoderMimes: Set<String>? = null,
    ): Boolean {
        val stream = resolveAudioStream(source, requestedAudioIndex) ?: return true
        return isCodecDirectlyDecodable(stream.codec, stream.channels, deviceDecoderMimes)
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
