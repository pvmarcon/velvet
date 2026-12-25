package com.velvet.app.data.remote.jellyfin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PublicSystemInfo(
    @SerialName("ServerName") val serverName: String = "Jellyfin",
    @SerialName("Version") val version: String = "",
    @SerialName("Id") val id: String = "",
    @SerialName("LocalAddress") val localAddress: String? = null,
    @SerialName("StartupWizardCompleted") val startupWizardCompleted: Boolean? = null,
)

@Serializable
data class AuthenticateByNameRequest(
    @SerialName("Username") val username: String,
    @SerialName("Pw") val password: String,
)

@Serializable
data class QuickConnectAuthRequest(
    @SerialName("Secret") val secret: String,
)

@Serializable
data class QuickConnectResult(
    @SerialName("Authenticated") val authenticated: Boolean = false,
    @SerialName("Secret") val secret: String = "",
    @SerialName("Code") val code: String = "",
    @SerialName("DateAdded") val dateAdded: String? = null,
)

@Serializable
data class AuthResponse(
    @SerialName("User") val user: JellyfinUser? = null,
    @SerialName("AccessToken") val accessToken: String = "",
    @SerialName("ServerId") val serverId: String? = null,
)

@Serializable
data class JellyfinUser(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("PrimaryImageTag") val primaryImageTag: String? = null,
)

@Serializable
data class ItemsResponse(
    @SerialName("Items") val items: List<BaseItemDto> = emptyList(),
    @SerialName("TotalRecordCount") val totalRecordCount: Int = 0,
    @SerialName("StartIndex") val startIndex: Int = 0,
)

@Serializable
data class BaseItemDto(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String = "",
    @SerialName("OriginalTitle") val originalTitle: String? = null,
    @SerialName("Type") val type: String = "",
    @SerialName("CollectionType") val collectionType: String? = null,
    @SerialName("Overview") val overview: String? = null,
    @SerialName("Taglines") val taglines: List<String> = emptyList(),
    @SerialName("ProductionYear") val productionYear: Int? = null,
    @SerialName("OfficialRating") val officialRating: String? = null,
    @SerialName("CommunityRating") val communityRating: Double? = null,
    @SerialName("CriticRating") val criticRating: Float? = null,
    @SerialName("RunTimeTicks") val runTimeTicks: Long? = null,
    @SerialName("SeriesName") val seriesName: String? = null,
    @SerialName("SeriesId") val seriesId: String? = null,
    @SerialName("SeasonId") val seasonId: String? = null,
    @SerialName("SeasonName") val seasonName: String? = null,
    @SerialName("IndexNumber") val indexNumber: Int? = null,
    @SerialName("ParentIndexNumber") val parentIndexNumber: Int? = null,
    @SerialName("Genres") val genres: List<String> = emptyList(),
    @SerialName("Studios") val studios: List<NameGuidPair> = emptyList(),
    @SerialName("People") val people: List<PersonDto> = emptyList(),
    @SerialName("ImageTags") val imageTags: Map<String, String> = emptyMap(),
    @SerialName("BackdropImageTags") val backdropImageTags: List<String> = emptyList(),
    @SerialName("ParentBackdropImageTags") val parentBackdropImageTags: List<String> = emptyList(),
    @SerialName("ParentBackdropItemId") val parentBackdropItemId: String? = null,
    @SerialName("SeriesPrimaryImageTag") val seriesPrimaryImageTag: String? = null,
    @SerialName("UserData") val userData: UserItemDataDto? = null,
    @SerialName("MediaSources") val mediaSources: List<MediaSourceInfo> = emptyList(),
    @SerialName("MediaStreams") val mediaStreams: List<MediaStream> = emptyList(),
    @SerialName("ChildCount") val childCount: Int? = null,
) {
    val runtimeMinutes: Int?
        get() = runTimeTicks?.let { (it / 600_000_000L).toInt() }?.takeIf { it > 0 }

    val playbackProgressFraction: Float
        get() {
            val total = runTimeTicks ?: return 0f
            val pos = userData?.playbackPositionTicks ?: return 0f
            if (total <= 0L) return 0f
            return (pos.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    val remainingMinutesLabel: String?
        get() {
            val total = runTimeTicks ?: return null
            val pos = userData?.playbackPositionTicks ?: 0L
            val remMin = ((total - pos).coerceAtLeast(0L) / 600_000_000L).toInt()
            if (remMin <= 0) return null
            val h = remMin / 60
            val m = remMin % 60
            return if (h > 0) "${h}h ${m}m rest." else "${m}m rest."
        }

    val episodeCode: String?
        get() = if (parentIndexNumber != null && indexNumber != null) {
            "T${parentIndexNumber} • E${indexNumber}"
        } else if (indexNumber != null) {
            "Ep. $indexNumber"
        } else {
            null
        }
}

@Serializable
data class NameGuidPair(
    @SerialName("Name") val name: String = "",
    @SerialName("Id") val id: String? = null,
)

@Serializable
data class PersonDto(
    @SerialName("Name") val name: String = "",
    @SerialName("Id") val id: String = "",
    @SerialName("Role") val role: String? = null,
    @SerialName("Type") val type: String? = null,
    @SerialName("PrimaryImageTag") val primaryImageTag: String? = null,
)

@Serializable
data class UserItemDataDto(
    @SerialName("PlaybackPositionTicks") val playbackPositionTicks: Long = 0L,
    @SerialName("PlayCount") val playCount: Int = 0,
    @SerialName("IsFavorite") val isFavorite: Boolean = false,
    @SerialName("Played") val played: Boolean = false,
    @SerialName("UnplayedItemCount") val unplayedItemCount: Int? = null,
)

@Serializable
data class PlaybackInfoRequest(
    @SerialName("UserId") val userId: String,
    @SerialName("MaxStreamingBitrate") val maxStreamingBitrate: Long = 40_000_000L,
    @SerialName("StartTimeTicks") val startTimeTicks: Long = 0L,
    @SerialName("AutoOpenLiveStream") val autoOpenLiveStream: Boolean = true,
    @SerialName("DeviceProfile") val deviceProfile: DeviceProfileDto = DeviceProfileDto.defaultAndroid(),
)

@Serializable
data class DeviceProfileDto(
    @SerialName("Name") val name: String = "Velvet Android",
    @SerialName("MaxStreamingBitrate") val maxStreamingBitrate: Long = 120_000_000L,
    @SerialName("DirectPlayProfiles") val directPlayProfiles: List<DirectPlayProfile> = emptyList(),
    @SerialName("TranscodingProfiles") val transcodingProfiles: List<TranscodingProfile> = emptyList(),
    @SerialName("CodecProfiles") val codecProfiles: List<CodecProfile> = emptyList(),
    @SerialName("SubtitleProfiles") val subtitleProfiles: List<SubtitleProfile> = emptyList(),
) {
    companion object {
        fun defaultAndroid(): DeviceProfileDto = DeviceProfileDto(
            directPlayProfiles = listOf(
                DirectPlayProfile(
                    container = "mkv,mp4,m4v,webm,mov,ts,mpegts",
                    type = "Video",
                    videoCodec = "h264,hevc,vp9,av1,mpeg4",
                    audioCodec = "aac,mp3,opus,flac,vorbis,ac3,eac3,dts,dca,truehd,mlp,alac,pcm",
                ),
            ),
            transcodingProfiles = listOf(
                TranscodingProfile(
                    container = "mp4",
                    type = "Video",
                    videoCodec = "hevc",
                    audioCodec = "aac,mp3,ac3,eac3,opus,flac",
                    protocol = "hls",
                    context = "Streaming",
                    segmentLength = 6,
                ),
                TranscodingProfile(
                    container = "ts",
                    type = "Video",
                    videoCodec = "h264",
                    audioCodec = "aac,mp3",
                    protocol = "hls",
                    context = "Streaming",
                    segmentLength = 6,
                ),
            ),
            codecProfiles = listOf(
                CodecProfile(
                    type = "VideoAudio",
                    codec = "aac,opus,flac,vorbis,ac3,eac3,dts,dca,truehd,mlp,alac,pcm",
                    conditions = listOf(
                        ProfileCondition(
                            condition = "LessThanEqual",
                            property = "AudioChannels",
                            value = "8",
                            isRequired = false,
                        ),
                    ),
                ),
            ),
            subtitleProfiles = listOf(
                SubtitleProfile(format = "srt", method = "External"),
                SubtitleProfile(format = "vtt", method = "External"),
                SubtitleProfile(format = "ass", method = "External"),
                SubtitleProfile(format = "ssa", method = "External"),
                SubtitleProfile(format = "subrip", method = "Embed"),
            ),
        )
    }
}

@Serializable
data class CodecProfile(
    @SerialName("Type") val type: String,
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Conditions") val conditions: List<ProfileCondition> = emptyList(),
)

@Serializable
data class ProfileCondition(
    @SerialName("Condition") val condition: String,
    @SerialName("Property") val property: String,
    @SerialName("Value") val value: String,
    @SerialName("IsRequired") val isRequired: Boolean = false,
)

@Serializable
data class DirectPlayProfile(
    @SerialName("Container") val container: String,
    @SerialName("Type") val type: String,
    @SerialName("VideoCodec") val videoCodec: String? = null,
    @SerialName("AudioCodec") val audioCodec: String? = null,
)

@Serializable
data class TranscodingProfile(
    @SerialName("Container") val container: String,
    @SerialName("Type") val type: String,
    @SerialName("VideoCodec") val videoCodec: String,
    @SerialName("AudioCodec") val audioCodec: String,
    @SerialName("Protocol") val protocol: String,
    @SerialName("Context") val context: String,
    @SerialName("SegmentLength") val segmentLength: Int = 6,
)

@Serializable
data class SubtitleProfile(
    @SerialName("Format") val format: String,
    @SerialName("Method") val method: String,
)

@Serializable
data class PlaybackInfoResponse(
    @SerialName("MediaSources") val mediaSources: List<MediaSourceInfo> = emptyList(),
    @SerialName("PlaySessionId") val playSessionId: String? = null,
)

@Serializable
data class MediaSourceInfo(
    @SerialName("Id") val id: String = "",
    @SerialName("Name") val name: String? = null,
    @SerialName("Container") val container: String? = null,
    @SerialName("Size") val size: Long? = null,
    @SerialName("Bitrate") val bitrate: Long? = null,
    @SerialName("SupportsDirectPlay") val supportsDirectPlay: Boolean = true,
    @SerialName("SupportsDirectStream") val supportsDirectStream: Boolean = true,
    @SerialName("SupportsTranscoding") val supportsTranscoding: Boolean = true,
    @SerialName("TranscodingUrl") val transcodingUrl: String? = null,
    @SerialName("DefaultAudioStreamIndex") val defaultAudioStreamIndex: Int? = null,
    @SerialName("DefaultSubtitleStreamIndex") val defaultSubtitleStreamIndex: Int? = null,
    @SerialName("MediaStreams") val mediaStreams: List<MediaStream> = emptyList(),
)

@Serializable
data class MediaStream(
    @SerialName("Index") val index: Int = 0,
    @SerialName("Type") val type: String = "", // Video, Audio, Subtitle
    @SerialName("Codec") val codec: String? = null,
    @SerialName("Language") val language: String? = null,
    @SerialName("DisplayTitle") val displayTitle: String? = null,
    @SerialName("Title") val title: String? = null,
    @SerialName("IsDefault") val isDefault: Boolean = false,
    @SerialName("IsForced") val isForced: Boolean = false,
    @SerialName("IsExternal") val isExternal: Boolean = false,
    @SerialName("DeliveryUrl") val deliveryUrl: String? = null,
    @SerialName("Width") val width: Int? = null,
    @SerialName("Height") val height: Int? = null,
    @SerialName("Channels") val channels: Int? = null,
    @SerialName("VideoRange") val videoRange: String? = null,
) {
    val friendlyLabel: String
        get() {
            val base = displayTitle?.takeIf { it.isNotBlank() }
                ?: listOfNotNull(
                    title?.takeIf { it.isNotBlank() },
                    language?.uppercase(),
                    codec?.uppercase(),
                ).joinToString(" • ").ifBlank { "Faixa #$index" }
            if (!isForced) return base
            val hasForcedTag = base.contains("forçad", ignoreCase = true) ||
                base.contains("forced", ignoreCase = true)
            return if (hasForcedTag) {
                base.replace(Regex("""\[?forced\]?|\(forced\)""", RegexOption.IGNORE_CASE), "[Forçada]")
            } else {
                "$base [Forçada]"
            }
        }
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class PlaybackStartInfo(
    @SerialName("ItemId") val itemId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String? = null,
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("PositionTicks") val positionTicks: Long = 0L,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("IsPaused") val isPaused: Boolean = false,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("CanSeek") val canSeek: Boolean = true,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("PlayMethod") val playMethod: String = "DirectPlay",
    @SerialName("AudioStreamIndex") val audioStreamIndex: Int? = null,
    @SerialName("SubtitleStreamIndex") val subtitleStreamIndex: Int? = null,
)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class PlaybackStopInfo(
    @SerialName("ItemId") val itemId: String,
    @SerialName("MediaSourceId") val mediaSourceId: String? = null,
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("PositionTicks") val positionTicks: Long = 0L,
)
