package com.velvet.app.data.remote.jellyfin

import android.os.Build
import com.velvet.app.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response

class JellyfinAuthInterceptor(
    private val deviceIdProvider: () -> String,
    private val tokenProvider: () -> String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val deviceId = deviceIdProvider().ifBlank { "velvet-android" }
        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".replace("\"", "").trim().ifBlank { "Android" }

        val authHeader = buildAuthHeader(
            client = "Velvet",
            device = deviceName,
            deviceId = deviceId,
            version = BuildConfig.VERSION_NAME,
            token = token,
        )

        val request = chain.request().newBuilder()
            .header("Authorization", authHeader)
            .header("Accept", "application/json")
            .build()
        return chain.proceed(request)
    }

    companion object {
        fun buildAuthHeader(
            client: String,
            device: String,
            deviceId: String,
            version: String,
            token: String,
        ): String {
            val base = "MediaBrowser Client=\"$client\", Device=\"$device\", DeviceId=\"$deviceId\", Version=\"$version\""
            return if (token.isNotBlank()) "$base, Token=\"$token\"" else base
        }
    }
}

object JellyfinUrlBuilder {

    fun primaryImage(
        serverUrl: String,
        itemId: String,
        tag: String? = null,
        maxWidth: Int = 460,
    ): String? {
        if (serverUrl.isBlank() || itemId.isBlank()) return null
        val base = serverUrl.trimEnd('/')
        val tagPart = if (!tag.isNullOrBlank()) "&tag=$tag" else ""
        return "$base/Items/$itemId/Images/Primary?fillWidth=$maxWidth&quality=90$tagPart"
    }

    fun backdropImage(
        serverUrl: String,
        item: BaseItemDto,
        maxWidth: Int = 1280,
    ): String? {
        if (serverUrl.isBlank()) return null
        val base = serverUrl.trimEnd('/')
        val ownTag = item.backdropImageTags.firstOrNull()
        if (!ownTag.isNullOrBlank()) {
            return "$base/Items/${item.id}/Images/Backdrop/0?maxWidth=$maxWidth&quality=88&tag=$ownTag"
        }
        val parentId = item.parentBackdropItemId ?: item.seriesId
        val parentTag = item.parentBackdropImageTags.firstOrNull()
        if (!parentId.isNullOrBlank() && !parentTag.isNullOrBlank()) {
            return "$base/Items/$parentId/Images/Backdrop/0?maxWidth=$maxWidth&quality=88&tag=$parentTag"
        }
        val primaryTag = item.imageTags["Primary"]
        if (!primaryTag.isNullOrBlank()) {
            return primaryImage(serverUrl, item.id, primaryTag, maxWidth)
        }
        return null
    }

    fun posterImage(
        serverUrl: String,
        item: BaseItemDto,
        maxWidth: Int = 420,
    ): String? {
        if (serverUrl.isBlank()) return null
        val tag = item.imageTags["Primary"]
        if (!tag.isNullOrBlank()) {
            return primaryImage(serverUrl, item.id, tag, maxWidth)
        }
        if (!item.seriesId.isNullOrBlank() && !item.seriesPrimaryImageTag.isNullOrBlank()) {
            return primaryImage(serverUrl, item.seriesId, item.seriesPrimaryImageTag, maxWidth)
        }
        return backdropImage(serverUrl, item, maxWidth)
    }

    fun personImage(
        serverUrl: String,
        person: PersonDto,
        maxWidth: Int = 240,
    ): String? {
        if (serverUrl.isBlank() || person.id.isBlank() || person.primaryImageTag.isNullOrBlank()) return null
        return primaryImage(serverUrl, person.id, person.primaryImageTag, maxWidth)
    }

    fun directStreamUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String?,
        accessToken: String,
    ): String {
        val base = serverUrl.trimEnd('/')
        val ms = mediaSourceId ?: itemId
        return "$base/Videos/$itemId/stream?static=true&mediaSourceId=$ms&api_key=$accessToken"
    }

    fun hlsTranscodeUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String?,
        accessToken: String,
        deviceId: String,
        playSessionId: String?,
        maxBitrateBps: Long,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null,
        sourceVideoCodec: String? = null,
        forceH264: Boolean = false,
    ): String {
        val base = serverUrl.trimEnd('/')
        val ms = mediaSourceId ?: itemId
        val useHevcFmp4 = !forceH264 && sourceVideoCodec?.lowercase()?.trim() in setOf("hevc", "h265")
        val params = buildList {
            add("MediaSourceId=$ms")
            add("DeviceId=$deviceId")
            add("api_key=$accessToken")
            add("VideoCodec=${if (useHevcFmp4) "hevc,h264" else "h264"}")
            add("AudioCodec=aac,mp3")
            add("VideoBitrate=${(maxBitrateBps - 384_000L).coerceAtLeast(1_000_000L)}")
            add("AudioBitrate=384000")
            add("MaxStreamingBitrate=$maxBitrateBps")
            add("TranscodingMaxAudioChannels=2")
            add("SegmentContainer=${if (useHevcFmp4) "mp4" else "ts"}")
            add("MinSegments=1")
            if (!playSessionId.isNullOrBlank()) add("PlaySessionId=$playSessionId")
            if (audioStreamIndex != null) add("AudioStreamIndex=$audioStreamIndex")
            if (subtitleStreamIndex != null) add("SubtitleStreamIndex=$subtitleStreamIndex")
        }.joinToString("&")
        return "$base/Videos/$itemId/main.m3u8?$params"
    }

    fun isBitmapSubtitleCodec(codec: String?): Boolean {
        val c = codec?.lowercase().orEmpty()
        return c in setOf("pgssub", "hdmv_pgs_subtitle", "dvdsub", "dvd_subtitle", "dvbsub", "dvb_subtitle", "vobsub")
    }

    fun subtitleUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String,
        stream: MediaStream,
        accessToken: String,
    ): String {
        val base = serverUrl.trimEnd('/')
        // Always request WebVTT (.vtt) from Jellyfin so Media3 WebvttParser decodes SRT/ASS/SSA/SubRip
        // cleanly AND allows applying Cinema Yellow styling without embedded ASS overrides.
        return "$base/Videos/$itemId/$mediaSourceId/Subtitles/${stream.index}/0/Stream.vtt?api_key=$accessToken"
    }

    fun downloadUrl(
        serverUrl: String,
        itemId: String,
        accessToken: String,
        maxBitrateMbps: Int = 0,
    ): String {
        val base = serverUrl.trimEnd('/')
        return if (maxBitrateMbps <= 0) {
            "$base/Items/$itemId/Download?api_key=$accessToken"
        } else {
            val bps = maxBitrateMbps * 1_000_000L
            "$base/Videos/$itemId/stream.mp4?videoCodec=h264&audioCodec=aac&maxStreamingBitrate=$bps&api_key=$accessToken"
        }
    }
}
