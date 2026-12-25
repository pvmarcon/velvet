package com.velvet.app.ui.screens.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.remote.jellyfin.MediaStream
import com.velvet.app.data.remote.jellyfin.PlaybackStartInfo
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.math.abs

private class ActivePlaybackTracker {
    var itemId: String? = null
    var mediaSourceId: String? = null
    var playSessionId: String? = null
    var playMethod: String = "DirectPlay"
    var isOffline: Boolean = false
    var isStarted: Boolean = false
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    itemId: String,
    jellyfinRepository: JellyfinRepository,
    downloadRepository: DownloadRepository,
    preferencesStore: PreferencesStore,
    onBack: () -> Unit,
    onPlayNextEpisode: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val palette = VelvetColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings by preferencesStore.sessionFlow.collectAsState(initial = VelvetSessionState())

    var currentItemId by remember(itemId) { mutableStateOf(itemId) }
    var currentDetail by remember { mutableStateOf<BaseItemDto?>(null) }
    var title by remember { mutableStateOf("Carregando...") }
    var subtitle by remember { mutableStateOf("") }
    var playModeLabel by remember { mutableStateOf("Direct Play") }
    var mediaSource by remember { mutableStateOf<MediaSourceInfo?>(null) }
    var playSessionId by remember { mutableStateOf<String?>(null) }
    var isOffline by remember { mutableStateOf(false) }
    var isHlsFallback by remember { mutableStateOf(false) }
    var hasTriggeredAudioFallback by remember { mutableStateOf(false) }
    var hasTriggeredH264Fallback by remember { mutableStateOf(false) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showTracksSheet by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var selectedAudioIndex by remember { mutableStateOf<Int?>(null) }
    var selectedSubIndex by remember { mutableStateOf<Int?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isFormatIncompatibleError by remember { mutableStateOf(false) }

    // Resume prompt & gesture HUD feedback
    var pendingResumeMs by remember { mutableStateOf<Long?>(null) }
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var isHoldBoosting by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val sessionTracker = remember { ActivePlaybackTracker() }
    val streamMutex = remember { Mutex() }
    var appliedInitialDirectAudio by remember { mutableStateOf(false) }
    var appliedInitialSubtitle by remember { mutableStateOf(false) }
    var manualOrientation by remember { mutableStateOf<String?>(null) }
    var resizeMode by remember(settings.playerResizeMode) { mutableStateOf(settings.playerResizeMode) }
    var hudToastJob by remember { mutableStateOf<Job?>(null) }
    var currentCues by remember { mutableStateOf<List<Cue>>(emptyList()) }
    var tracksSheetTab by remember { mutableStateOf("tracks") } // "tracks" or "style"
    var subtitleBottomPadding by remember(settings.subtitleBottomPaddingFraction) {
        mutableFloatStateOf(settings.subtitleBottomPaddingFraction.coerceIn(0.00f, 0.45f))
    }
    var isAdjustingSubPosition by remember { mutableStateOf(false) }
    var showExternalPicker by remember { mutableStateOf(false) }
    var forceInternalPlayer by remember { mutableStateOf(false) }

    fun flashHud(message: String) {
        hudToastJob?.cancel()
        gestureHudLabel = message
        hudToastJob = scope.launch {
            delay(1400)
            if (gestureHudLabel == message) {
                gestureHudLabel = null
            }
        }
    }

    BackHandler(enabled = showTracksSheet) {
        showTracksSheet = false
    }

    val exoPlayer = remember {
        val minBufMs = (settings.bufferForwardSec.coerceIn(5, 60) * 1000)
        val maxBufMs = (minBufMs * 2).coerceAtLeast(30_000)
        val backBufMs = (settings.bufferBackSec.coerceIn(5, 60) * 1000)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(minBufMs, maxBufMs, 1_500, 3_000)
            .setBackBuffer(backBufMs, true)
            .build()

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        // Enable bundled Jellyfin Media3 FFmpeg audio extension renderer (AC3/EAC3/DTS/TrueHD/FLAC/Opus Direct Play!)
        // + software decoder fallback + Dolby Vision -> HEVC base-layer fallback (c2.android.hevc.decoder)
        val dolbyVisionFallbackSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val primary = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder,
            )
            if (mimeType == MimeTypes.VIDEO_DOLBY_VISION) {
                val hevcFallbacks = MediaCodecSelector.DEFAULT.getDecoderInfos(
                    MimeTypes.VIDEO_H265,
                    requiresSecureDecoder,
                    requiresTunnelingDecoder,
                )
                if (primary.isEmpty()) {
                    // Device has no Dolby Vision decoder: decode the HEVC HDR10/SDR base layer instead,
                    // ensuring c2.android.hevc.decoder is always available as software fallback.
                    hevcFallbacks.sortedByDescending { it.name.equals("c2.android.hevc.decoder", ignoreCase = true) }
                } else {
                    (primary + hevcFallbacks).distinctBy { it.name }
                }
            } else {
                primary
            }
        }

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(dolbyVisionFallbackSelector)

        // Allow selecting 5.1/7.1 audio tracks (e.g. AAC 5.1) for local downmix on stereo phones (0% server CPU!)
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setExceedAudioConstraintsIfNecessary(true)
                .setExceedRendererCapabilitiesIfNecessary(true)
                .build()
        }

        ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(settings.seekBackwardSec * 1000L)
            .setSeekForwardIncrementMs(settings.seekForwardSec * 1000L)
            .build()
    }

    // Apply requested player orientation (or live manual toggle) & keep screen on
    DisposableEffect(settings.playerOrientation, manualOrientation) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val effectiveOrientation = manualOrientation ?: settings.playerOrientation
        when (effectiveOrientation) {
            "landscape" -> activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "portrait" -> activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Non-cancellable server cleanup on player exit (always kills active FFmpeg processes!)
    DisposableEffect(exoPlayer) {
        onDispose {
            val finalPosMs = maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs.coerceAtLeast(0L))
            val finalTicks = finalPosMs * 10_000L
            val activeItem = sessionTracker.itemId
            val activeSource = sessionTracker.mediaSourceId
            val activeSession = sessionTracker.playSessionId
            val wasOffline = sessionTracker.isOffline
            val wasStarted = sessionTracker.isStarted

            sessionTracker.isStarted = false
            sessionTracker.playSessionId = null

            exoPlayer.stop()
            exoPlayer.release()

            if (wasStarted && !wasOffline && !activeItem.isNullOrBlank()) {
                jellyfinRepository.endPlaybackSessionAsync(
                    itemId = activeItem,
                    mediaSourceId = activeSource,
                    playSessionId = activeSession,
                    positionTicks = finalTicks,
                    stopTranscoding = true,
                )
            }
        }
    }

    fun triggerHaptic() {
        if (settings.enableHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    /**
     * Stops ExoPlayer and cleanly terminates any active Jellyfin playback + FFmpeg transcoding session
     * via POST /Sessions/Playing/Stopped and DELETE /Videos/ActiveEncodings BEFORE opening a new stream.
     */
    suspend fun teardownActiveSession(currentPosMs: Long) {
        val activeItem = sessionTracker.itemId
        val activeSource = sessionTracker.mediaSourceId
        val activeSession = sessionTracker.playSessionId
        val wasOffline = sessionTracker.isOffline
        val wasStarted = sessionTracker.isStarted

        sessionTracker.isStarted = false
        sessionTracker.playSessionId = null
        sessionTracker.playMethod = ""
        exoPlayer.stop()

        if (wasStarted && !wasOffline && !activeItem.isNullOrBlank()) {
            jellyfinRepository.endPlaybackSession(
                itemId = activeItem,
                mediaSourceId = activeSource,
                playSessionId = activeSession,
                positionTicks = currentPosMs.coerceAtLeast(0L) * 10_000L,
                stopTranscoding = true,
            )
        }
    }

    suspend fun startStream(
        forceHls: Boolean,
        audioIdx: Int? = selectedAudioIndex,
        subIdx: Int? = selectedSubIndex,
        overrideStartMs: Long? = null,
        forceH264: Boolean = false,
    ) = streamMutex.withLock {
        val resumeSnapshotMs = overrideStartMs ?: exoPlayer.currentPosition.coerceAtLeast(positionMs)

        // Always close the previous server session & FFmpeg process first (zero leaks, zero "Existing tracker found!")
        teardownActiveSession(resumeSnapshotMs)

        errorText = null
        isFormatIncompatibleError = false
        isBuffering = true
        appliedInitialDirectAudio = false
        appliedInitialSubtitle = false
        val session = preferencesStore.currentSession()

        // If user selected VLC, MX Player, or Chooser as default video player in Settings, launch it directly!
        if (!forceInternalPlayer && session.externalPlayer != "internal") {
            val target = ExternalPlayerTarget.fromId(session.externalPlayer)
            val result = ExternalPlayerLauncher.launchForItem(
                context = context,
                target = target,
                itemId = currentItemId,
                jellyfinRepository = jellyfinRepository,
                downloadRepository = downloadRepository,
                session = session,
                overridePositionMs = overrideStartMs,
            )
            result.onSuccess {
                isBuffering = false
                onBack()
            }.onFailure { err ->
                errorText = err.message ?: "Não foi possível abrir o player externo (${target.label})"
                isBuffering = false
            }
            return@withLock
        }

        playbackSpeed = session.defaultPlaybackSpeed
        exoPlayer.setPlaybackSpeed(playbackSpeed)

        val offline = downloadRepository.getCompletedDownload(currentItemId)
        if (offline != null && !forceHls) {
            isOffline = true
            isHlsFallback = false
            title = offline.title
            subtitle = offline.subtitle
            playModeLabel = "OFFLINE"
            sessionTracker.apply {
                this.itemId = currentItemId
                this.mediaSourceId = null
                this.playSessionId = null
                this.playMethod = "DirectPlay"
                this.isOffline = true
                this.isStarted = true
            }
            val mediaItem = MediaItem.fromUri(Uri.fromFile(File(offline.localFilePath)))
            exoPlayer.setMediaItem(mediaItem, overrideStartMs ?: 0L)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return@withLock
        }

        isOffline = false
        val detail = jellyfinRepository.getItemDetail(currentItemId).getOrNull()
        currentDetail = detail
        title = detail?.name ?: "Reproduzindo"
        subtitle = if (detail?.type == "Episode") {
            listOfNotNull(detail.seriesName, detail.episodeCode).joinToString(" · ")
        } else {
            detail?.productionYear?.toString().orEmpty()
        }
        val savedResumeMs = ((detail?.userData?.playbackPositionTicks ?: 0L) / 10_000L).coerceAtLeast(0L)

        // Ask resume vs restart if preference enabled and we haven't decided yet
        if (overrideStartMs == null && !forceHls && positionMs == 0L && session.askResumeOrRestart && savedResumeMs > 15_000L) {
            pendingResumeMs = savedResumeMs
            isBuffering = false
            return@withLock
        }

        val effectiveStartMs = overrideStartMs ?: if (positionMs > 0L) positionMs else savedResumeMs
        val pbInfo = jellyfinRepository.getPlaybackInfo(currentItemId, effectiveStartMs * 10_000L)
            .getOrElse {
                errorText = it.message ?: "Erro ao obter stream do Jellyfin"
                isBuffering = false
                return@withLock
            }

        val source = pbInfo.mediaSources.firstOrNull()
        mediaSource = source
        playSessionId = pbInfo.playSessionId

        val resolvedAudio = AudioCapabilityHelper.resolveAudioStream(
            source = source,
            requestedIndex = audioIdx,
            preferredLanguage = session.preferredAudioLang,
        )
        val effectiveAudioIdx = resolvedAudio?.index
        if (selectedAudioIndex == null && effectiveAudioIdx != null) {
            selectedAudioIndex = effectiveAudioIdx
        }

        val resolvedSub = AudioCapabilityHelper.resolveSubtitleStream(
            source = source,
            requestedIndex = subIdx,
            preferredLanguage = session.preferredSubtitleLang,
            mode = session.subtitleMode,
        )
        val effectiveSubIdx = if (subIdx == -1 || session.subtitleMode == "off") -1 else resolvedSub?.index
        if (selectedSubIndex == null && effectiveSubIdx != null) {
            selectedSubIndex = effectiveSubIdx
        }

        val audioDirectlySupported = AudioCapabilityHelper.canDirectPlayAudio(
            source = source,
            requestedAudioIndex = effectiveAudioIdx,
            preferredLanguage = session.preferredAudioLang,
            forceStereo = session.forceStereoAudio,
            hasBundledFfmpeg = true,
        )
        val useDirect = !forceHls &&
            session.preferDirectPlay &&
            (source?.supportsDirectPlay != false) &&
            audioDirectlySupported

        val resolvedPlayMethod = if (useDirect) "DirectPlay" else "Transcode"

        // Only burn bitmap subtitles (PGS/VobSub) in HLS; all text subtitles render natively as WebVTT sidecars
        val hlsBurnSubIdx = effectiveSubIdx?.takeIf { idx ->
            idx >= 0 && JellyfinUrlBuilder.isBitmapSubtitleCodec(
                source?.mediaStreams?.firstOrNull { it.index == idx }?.codec,
            )
        }

        val streamUrl = if (useDirect) {
            isHlsFallback = false
            playModeLabel = "DIRECT PLAY"
            JellyfinUrlBuilder.directStreamUrl(
                serverUrl = session.serverUrl,
                itemId = currentItemId,
                mediaSourceId = source?.id,
                accessToken = session.accessToken,
            )
        } else {
            isHlsFallback = true
            hasTriggeredAudioFallback = true
            playModeLabel = when {
                forceH264 -> "HLS · H264"
                !audioDirectlySupported && !forceHls -> "HLS · AAC"
                else -> "HLS"
            }
            val sourceVideoCodec = source?.mediaStreams?.firstOrNull { it.type == "Video" }?.codec
            JellyfinUrlBuilder.hlsTranscodeUrl(
                serverUrl = session.serverUrl,
                itemId = currentItemId,
                mediaSourceId = source?.id,
                accessToken = session.accessToken,
                deviceId = session.deviceId,
                playSessionId = pbInfo.playSessionId,
                maxBitrateBps = session.maxBitrateMbps * 1_000_000L,
                audioStreamIndex = effectiveAudioIdx,
                subtitleStreamIndex = hlsBurnSubIdx,
                sourceVideoCodec = sourceVideoCodec,
                forceH264 = forceH264,
            )
        }

        // In Direct Play, attach HTTP sidecars ONLY for external subtitles (isExternal == true).
        // Embedded MKV/MP4 subtitles are decoded directly by ExoPlayer in 0 ms with ZERO server FFmpeg extraction!
        val sidecarStreams = AudioCapabilityHelper.sidecarSubtitleStreams(
            allStreams = source?.mediaStreams.orEmpty(),
            useDirectPlay = useDirect,
            selectedSubIndex = effectiveSubIdx,
            isBitmapCodec = JellyfinUrlBuilder::isBitmapSubtitleCodec,
        )
        val subtitleConfigs = sidecarStreams.map { sub ->
            val url = JellyfinUrlBuilder.subtitleUrl(
                serverUrl = session.serverUrl,
                itemId = currentItemId,
                mediaSourceId = source?.id ?: currentItemId,
                stream = sub,
                accessToken = session.accessToken,
            )
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
                .setId("velvet_sub_${sub.index}")
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage(sub.language)
                .setLabel(sub.friendlyLabel)
                .setRoleFlags(C.ROLE_FLAG_SUBTITLE)
                .setSelectionFlags(if (sub.index == effectiveSubIdx) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }

        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl)
            .setSubtitleConfigurations(subtitleConfigs)
            .apply {
                if (!useDirect) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .build()

        // Update sessionTracker atomically BEFORE prepare() so progress telemetry always reports
        // the true PlayMethod ("DirectPlay" vs "Transcode") and never leaks stale state.
        sessionTracker.apply {
            this.itemId = currentItemId
            this.mediaSourceId = source?.id
            this.playSessionId = pbInfo.playSessionId
            this.playMethod = resolvedPlayMethod
            this.isOffline = false
            this.isStarted = true
        }

        currentCues = emptyList()
        val shouldDisableText = effectiveSubIdx == null || effectiveSubIdx == -1 || hlsBurnSubIdx != null
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, shouldDisableText)
            .build()
        exoPlayer.volume = 1f
        exoPlayer.setMediaItem(mediaItem, effectiveStartMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        jellyfinRepository.reportPlaybackStart(
            PlaybackStartInfo(
                itemId = currentItemId,
                mediaSourceId = source?.id,
                playSessionId = pbInfo.playSessionId,
                positionTicks = effectiveStartMs * 10_000L,
                isPaused = false,
                playMethod = resolvedPlayMethod,
                audioStreamIndex = effectiveAudioIdx,
                subtitleStreamIndex = effectiveSubIdx?.takeIf { it >= 0 },
            ),
        )
    }

    // Apply preferred audio & subtitle tracks + silent-audio safety fallback + auto-play next episode
    DisposableEffect(exoPlayer, settings.autoPlayNextEpisode) {
        val listener = object : Player.Listener {
            override fun onCues(cueGroup: CueGroup) {
                currentCues = cueGroup.cues
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED && settings.autoPlayNextEpisode) {
                    val detail = currentDetail
                    if (detail?.type == "Episode" && !detail.seriesId.isNullOrBlank()) {
                        scope.launch {
                            val eps = jellyfinRepository.getEpisodes(detail.seriesId, detail.seasonId).getOrNull().orEmpty()
                            val idx = eps.indexOfFirst { it.id == detail.id }
                            val nextEp = if (idx >= 0 && idx + 1 < eps.size) eps[idx + 1] else null
                            if (nextEp != null) {
                                positionMs = 0L
                                selectedAudioIndex = null
                                selectedSubIndex = null
                                hasTriggeredAudioFallback = false
                                hasTriggeredH264Fallback = false
                                onPlayNextEpisode(nextEp.id)
                                // Updating currentItemId triggers LaunchedEffect(currentItemId) once (no duplicate startStream!)
                                currentItemId = nextEp.id
                            }
                        }
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (isOffline) return

                // Auto-select resolved subtitle track in both Direct Play and HLS modes
                if (!appliedInitialSubtitle) {
                    val subIdx = selectedSubIndex
                    val sourceSubStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Subtitle" }
                    val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    if (subIdx != null && subIdx >= 0 && textGroups.isNotEmpty()) {
                        val desiredSub = sourceSubStreams.firstOrNull { it.index == subIdx }
                        if (desiredSub != null && selectExoTextTrack(exoPlayer, desiredSub, sourceSubStreams)) {
                            appliedInitialSubtitle = true
                        }
                    } else if (subIdx == null || subIdx == -1) {
                        appliedInitialSubtitle = true
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                    }
                }

                if (isHlsFallback) return
                val sourceAudioStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Audio" }
                if (sourceAudioStreams.isEmpty()) return

                // Select user's preferred audio stream locally inside Direct Play without spawning server FFmpeg
                if (!appliedInitialDirectAudio && selectedAudioIndex != null) {
                    val desired = sourceAudioStreams.firstOrNull { it.index == selectedAudioIndex }
                    if (desired != null) {
                        appliedInitialDirectAudio = true
                        selectExoAudioTrack(exoPlayer, desired, sourceAudioStreams)
                    }
                }

                if (hasTriggeredAudioFallback) return
                val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                // Accept both FORMAT_HANDLED and FORMAT_EXCEEDS_CAPABILITIES (e.g. AAC 5.1 6ch on stereo phone,
                // which ExoPlayer downmixes locally at 0% server CPU!)
                val hasPlayableAudio = audioGroups.any { group ->
                    (0 until group.length).any { idx ->
                        val support = group.getTrackSupport(idx)
                        support == C.FORMAT_HANDLED || support == C.FORMAT_EXCEEDS_CAPABILITIES
                    }
                }
                val hasVideoGroup = tracks.groups.any { it.type == C.TRACK_TYPE_VIDEO }
                if (hasVideoGroup && audioGroups.isNotEmpty() && !hasPlayableAudio) {
                    hasTriggeredAudioFallback = true
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                    scope.launch {
                        startStream(forceHls = true, audioIdx = selectedAudioIndex, subIdx = selectedSubIndex)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (isOffline) {
                    isFormatIncompatibleError = true
                    errorText = "Este vídeo usa um formato incompatível com o player interno do aparelho. Recomendamos abri-lo no MX Player para assistir sem problemas."
                    isBuffering = false
                    return
                }
                val isVideoDecoderError = error.errorCode in setOf(
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                ) || (error.message?.contains("MediaCodecVideoRenderer", ignoreCase = true) == true)

                if (!isHlsFallback) {
                    hasTriggeredAudioFallback = true
                    positionMs = maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs)
                    if (isVideoDecoderError) {
                        hasTriggeredH264Fallback = true
                        scope.launch { startStream(forceHls = true, forceH264 = true) }
                    } else {
                        scope.launch { startStream(forceHls = true, forceH264 = false) }
                    }
                } else if (!hasTriggeredH264Fallback) {
                    // HLS fMP4 HEVC failed on device video decoder -> fall back to universal H.264 transcode
                    hasTriggeredH264Fallback = true
                    positionMs = maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs)
                    scope.launch { startStream(forceHls = true, forceH264 = true) }
                } else {
                    isFormatIncompatibleError = true
                    errorText = "Este vídeo usa um formato incompatível com o player interno do aparelho. Recomendamos abri-lo no MX Player para assistir sem problemas."
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(currentItemId) {
        hasTriggeredAudioFallback = false
        hasTriggeredH264Fallback = false
        startStream(forceHls = false)
    }

    LaunchedEffect(exoPlayer) {
        var tickCounter = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            tickCounter++
            if (sessionTracker.isStarted &&
                !sessionTracker.isOffline &&
                !sessionTracker.playSessionId.isNullOrBlank() &&
                tickCounter % 10 == 0 &&
                durationMs > 0L
            ) {
                jellyfinRepository.reportPlaybackProgress(
                    PlaybackStartInfo(
                        itemId = sessionTracker.itemId ?: currentItemId,
                        mediaSourceId = sessionTracker.mediaSourceId,
                        playSessionId = sessionTracker.playSessionId,
                        positionTicks = positionMs * 10_000L,
                        isPaused = !isPlaying,
                        playMethod = sessionTracker.playMethod,
                        audioStreamIndex = selectedAudioIndex,
                        subtitleStreamIndex = selectedSubIndex?.takeIf { it >= 0 },
                    ),
                )
            }
            delay(1000)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, showTracksSheet) {
        if (controlsVisible && isPlaying && !showTracksSheet) {
            delay(4000)
            controlsVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            controlsVisible = true
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> {
                            controlsVisible = true
                            exoPlayer.seekTo((exoPlayer.currentPosition - settings.seekBackwardSec * 1000L).coerceAtLeast(0L))
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                            controlsVisible = true
                            exoPlayer.seekTo((exoPlayer.currentPosition + settings.seekForwardSec * 1000L).coerceAtMost(durationMs.coerceAtLeast(1L)))
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                            controlsVisible = true
                            false
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            // Tap to toggle HUD & Press-and-Hold for temporary speed boost
            .pointerInput(settings.gestureHoldSpeed, settings.holdPlaybackSpeed, playbackSpeed) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onPress = {
                        if (settings.gestureHoldSpeed) {
                            val boostJob = scope.launch {
                                delay(360)
                                isHoldBoosting = true
                                triggerHaptic()
                                exoPlayer.setPlaybackSpeed(settings.holdPlaybackSpeed)
                                gestureHudLabel = "${settings.holdPlaybackSpeed}x  ▶▶"
                            }
                            tryAwaitRelease()
                            boostJob.cancel()
                            if (isHoldBoosting) {
                                isHoldBoosting = false
                                exoPlayer.setPlaybackSpeed(playbackSpeed)
                                gestureHudLabel = null
                            }
                        } else {
                            tryAwaitRelease()
                        }
                    },
                )
            }
            // Horizontal seek & left-brightness / right-volume drag gestures
            .pointerInput(
                settings.gestureHorizontalSeek,
                settings.gestureLeftBrightness,
                settings.gestureRightVolume,
                durationMs,
            ) {
                var dragMode = 0 // 0=undecided, 1=horizontal, 2=brightness, 3=volume
                var dragAccumX = 0f
                var dragAccumY = 0f
                var startPosMs = 0L
                val activity = context as? Activity
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                var startBrightness = 0.5f
                var startVolume = 0

                detectDragGestures(
                    onDragStart = { offset ->
                        dragMode = 0
                        dragAccumX = 0f
                        dragAccumY = 0f
                        startPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                        val curB = activity?.window?.attributes?.screenBrightness ?: -1f
                        startBrightness = if (curB in 0f..1f) curB else 0.5f
                        startVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 5
                    },
                    onDragEnd = {
                        if (dragMode == 1 && durationMs > 0L) {
                            val deltaSec = (dragAccumX / 12f).toLong()
                            val target = (startPosMs + deltaSec * 1000L).coerceIn(0L, durationMs)
                            exoPlayer.seekTo(target)
                            positionMs = target
                        }
                        dragMode = 0
                        gestureHudLabel = null
                    },
                    onDragCancel = {
                        dragMode = 0
                        gestureHudLabel = null
                    },
                    onDrag = { change, dragAmount ->
                        dragAccumX += dragAmount.x
                        dragAccumY += dragAmount.y
                        if (dragMode == 0 && (abs(dragAccumX) > 22f || abs(dragAccumY) > 22f)) {
                            dragMode = if (abs(dragAccumX) > abs(dragAccumY)) {
                                if (settings.gestureHorizontalSeek) 1 else -1
                            } else if (change.position.x < size.width * 0.5f) {
                                if (settings.gestureLeftBrightness) 2 else -1
                            } else {
                                if (settings.gestureRightVolume) 3 else -1
                            }
                        }

                        when (dragMode) {
                            1 -> {
                                val deltaSec = (dragAccumX / 12f).toLong()
                                val sign = if (deltaSec >= 0) "+" else ""
                                val preview = (startPosMs + deltaSec * 1000L).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                gestureHudLabel = "${sign}${deltaSec}s  ·  ${formatDuration(preview)}"
                            }
                            2 -> {
                                val delta = -dragAccumY / (size.height * 0.65f)
                                val nextB = (startBrightness + delta).coerceIn(0.02f, 1.0f)
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = nextB
                                    win.attributes = lp
                                }
                                gestureHudLabel = "BRILHO  ${(nextB * 100).toInt()}%"
                            }
                            3 -> {
                                val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                                val deltaSteps = (-dragAccumY / (size.height * 0.55f) * maxVol).toInt()
                                val nextVol = (startVolume + deltaSteps).coerceIn(0, maxVol)
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                gestureHudLabel = "VOLUME  ${(nextVol * 100 / maxVol)}%"
                            }
                        }
                    },
                )
            },
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    subtitleView?.visibility = View.GONE
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.subtitleView?.visibility = View.GONE
                view.resizeMode = when (resizeMode) {
                    "zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    "fill" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Viewport-locked SubtitleView with real layout bottom-padding offset so vertical positioning
        // works reliably for ALL subtitle formats (SRT, WebVTT, ASS/SSA, PGS) regardless of cue.line,
        // and changing resizeMode (Original / Preencher / Esticar) never clips subtitles off-screen.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            val bottomOffset = maxHeight * subtitleBottomPadding.coerceIn(0.00f, 0.45f)
            AndroidView(
                factory = { ctx ->
                    SubtitleView(ctx).apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        setBottomPaddingFraction(0.02f)
                    }
                },
                update = { subView ->
                    subView.setApplyEmbeddedStyles(false)
                    subView.setApplyEmbeddedFontSizes(false)
                    subView.setBottomPaddingFraction(0.02f)
                    subView.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * settings.subtitleSizeScale)

                    val fgColor = when (settings.subtitleColor) {
                        "white" -> AndroidColor.parseColor("#FFF5F5F5")
                        "amber" -> AndroidColor.parseColor("#FFF59E0B")
                        "cyan" -> AndroidColor.parseColor("#FF67E8F9")
                        else -> AndroidColor.parseColor("#FFF5D042") // Classic Cinema Yellow
                    }
                    val typeface = when (settings.subtitleFont) {
                        "serif" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                        "sans" -> Typeface.SANS_SERIF
                        "mono" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) // Cinema Bold
                    }
                    val style = when (settings.subtitleBackground) {
                        "box" -> CaptionStyleCompat(
                            fgColor,
                            AndroidColor.argb(180, 0, 0, 0),
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_NONE,
                            AndroidColor.TRANSPARENT,
                            typeface,
                        )
                        "shadow" -> CaptionStyleCompat(
                            fgColor,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            AndroidColor.BLACK,
                            typeface,
                        )
                        "none" -> CaptionStyleCompat(
                            fgColor,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_NONE,
                            AndroidColor.TRANSPARENT,
                            typeface,
                        )
                        else -> CaptionStyleCompat(
                            fgColor,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            AndroidColor.BLACK,
                            typeface,
                        )
                    }
                    subView.setStyle(style)
                    subView.setCues(currentCues)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomOffset),
            )
        }

        // Minimal Gesture HUD Pill
        if (gestureHudLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xD908080A))
                    .border(0.5.dp, palette.glassBorder, RoundedCornerShape(5.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = gestureHudLabel!!,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary,
                )
            }
        }

        if (isBuffering && errorText == null && pendingResumeMs == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp),
                color = palette.textPrimary,
                strokeWidth = 2.dp,
            )
        }

        // Ask Resume vs Start Over Dialog
        pendingResumeMs?.let { resumePos ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center,
            ) {
                GlassPanel(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth(0.88f),
                    strong = true,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Retomar reprodução?",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Você parou em ${formatDuration(resumePos)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                        VelvetPrimaryButton(
                            text = "Retomar de ${formatDuration(resumePos)}",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = {
                                pendingResumeMs = null
                                scope.launch { startStream(forceHls = false, overrideStartMs = resumePos) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        VelvetGlassButton(
                            text = "Começar do início",
                            onClick = {
                                pendingResumeMs = null
                                scope.launch { startStream(forceHls = false, overrideStartMs = 0L) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        if (errorText != null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.90f)
                    .padding(24.dp),
                shape = RoundedCornerShape(6.dp),
                strong = true,
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isFormatIncompatibleError) {
                            "Formato incompatível com o player interno"
                        } else {
                            "Não foi possível reproduzir"
                        },
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = errorText.orEmpty(),
                        color = palette.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (isFormatIncompatibleError) {
                        val launchExternalFromError: (ExternalPlayerTarget) -> Unit = { target ->
                            val handoffPosMs = maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs)
                            scope.launch {
                                teardownActiveSession(handoffPosMs)
                                val session = preferencesStore.currentSession()
                                ExternalPlayerLauncher.launchForItem(
                                    context = context,
                                    target = target,
                                    itemId = currentItemId,
                                    jellyfinRepository = jellyfinRepository,
                                    downloadRepository = downloadRepository,
                                    session = session,
                                    overridePositionMs = handoffPosMs,
                                ).onSuccess {
                                    onBack()
                                }.onFailure { err ->
                                    flashHud(err.message ?: "App não encontrado")
                                }
                            }
                        }

                        VelvetPrimaryButton(
                            text = "Abrir no MX Player",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = { launchExternalFromError(ExternalPlayerTarget.MX_PLAYER) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            VelvetGlassButton(
                                text = "Abrir no VLC",
                                onClick = { launchExternalFromError(ExternalPlayerTarget.VLC) },
                                modifier = Modifier.weight(1f),
                            )
                            VelvetGlassButton(
                                text = "Fechar",
                                onClick = onBack,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (settings.externalPlayer != "internal" && !forceInternalPlayer) {
                                VelvetGlassButton(
                                    text = "Usar Player Interno",
                                    accentTint = true,
                                    onClick = {
                                        forceInternalPlayer = true
                                        scope.launch { startStream(forceHls = false) }
                                    },
                                )
                            } else if (!isHlsFallback && !isOffline) {
                                VelvetGlassButton(
                                    text = "Usar Transcode HLS",
                                    accentTint = true,
                                    onClick = { scope.launch { startStream(forceHls = true) } },
                                )
                            }
                            VelvetGlassButton(text = "Fechar", onClick = onBack)
                        }
                    }
                }
            }
        }

        // Minimalist HUD Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && errorText == null && pendingResumeMs == null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VelvetGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        onClick = onBack,
                        size = 38.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x990A0A0D))
                            .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = playModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }

                    VelvetGlassButton(
                        text = "${playbackSpeed}x",
                        icon = Icons.Rounded.Speed,
                        onClick = {
                            triggerHaptic()
                            playbackSpeed = when (playbackSpeed) {
                                1.0f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2.0f
                                else -> 1.0f
                            }
                            exoPlayer.setPlaybackSpeed(playbackSpeed)
                        },
                    )

                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Subtitles,
                        contentDescription = "Áudio e Legendas",
                        onClick = {
                            tracksSheetTab = if (isOffline) "style" else "tracks"
                            showTracksSheet = true
                        },
                        size = 38.dp,
                    )

                    VelvetGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Abrir no VLC ou MX Player",
                        onClick = {
                            exoPlayer.pause()
                            showExternalPicker = true
                        },
                        size = 38.dp,
                    )
                }

                // Center Transport Controls using configured seekForwardSec / seekBackwardSec
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VelvetGlassIconButton(
                            icon = Icons.Rounded.Replay10,
                            contentDescription = "Voltar ${settings.seekBackwardSec}s",
                            onClick = {
                                triggerHaptic()
                                exoPlayer.seekTo((exoPlayer.currentPosition - settings.seekBackwardSec * 1000L).coerceAtLeast(0L))
                            },
                            size = 48.dp,
                        )
                        Text("-${settings.seekBackwardSec}s", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(palette.textPrimary)
                            .focusable()
                            .clickable {
                                triggerHaptic()
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = Color.Black,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        VelvetGlassIconButton(
                            icon = Icons.Rounded.Forward10,
                            contentDescription = "Avançar ${settings.seekForwardSec}s",
                            onClick = {
                                triggerHaptic()
                                exoPlayer.seekTo((exoPlayer.currentPosition + settings.seekForwardSec * 1000L).coerceAtMost(durationMs.coerceAtLeast(1L)))
                            },
                            size = 48.dp,
                        )
                        Text("+${settings.seekForwardSec}s", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }

                // Bottom Scrubbing Bar + Quick Display Controls (Orientation & Fullscreen Aspect Ratio)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Slider(
                        value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { fraction ->
                            val target = (fraction * durationMs).toLong()
                            positionMs = target
                            exoPlayer.seekTo(target)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = palette.textPrimary,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDuration(positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isOffline) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            scope.launch { startStream(forceHls = !isHlsFallback) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = if (isHlsFallback) "DIRECT" else "HLS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }

                            // Toggle Screen Orientation (Landscape <-> Portrait) — icon-only in bottom-right
                            val isCurrentlyLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x990A0A0D))
                                    .border(0.5.dp, palette.glassBorder, RoundedCornerShape(6.dp))
                                    .clickable {
                                        triggerHaptic()
                                        val next = if (isCurrentlyLandscape) "portrait" else "landscape"
                                        manualOrientation = next
                                        flashHud(if (next == "landscape") "ORIENTAÇÃO  ·  PAISAGEM" else "ORIENTAÇÃO  ·  RETRATO")
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ScreenRotation,
                                    contentDescription = if (isCurrentlyLandscape) "Modo retrato" else "Modo paisagem",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }

                            // Toggle Fullscreen Aspect Ratio (Original <-> Fill/Crop <-> Stretch) — icon-only in bottom-right
                            val resizeIcon = when (resizeMode) {
                                "zoom" -> Icons.Rounded.Fullscreen
                                "fill" -> Icons.Rounded.AspectRatio
                                else -> Icons.Rounded.FitScreen
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (resizeMode != "fit") palette.accent.copy(alpha = 0.24f)
                                        else Color(0x990A0A0D),
                                    )
                                    .border(
                                        0.5.dp,
                                        if (resizeMode != "fit") palette.accent.copy(alpha = 0.72f) else palette.glassBorder,
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable {
                                        triggerHaptic()
                                        val next = when (resizeMode) {
                                            "fit" -> "zoom"
                                            "zoom" -> "fill"
                                            else -> "fit"
                                        }
                                        resizeMode = next
                                        val hudName = when (next) {
                                            "zoom" -> "TELA CHEIA  ·  SEM BORDAS"
                                            "fill" -> "TELA  ·  ESTICADA"
                                            else -> "TELA  ·  ORIGINAL"
                                        }
                                        flashHud(hudName)
                                        scope.launch {
                                            preferencesStore.updatePlaybackSettings(playerResizeMode = next)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = resizeIcon,
                                    contentDescription = "Formato da tela",
                                    tint = if (resizeMode != "fit") palette.accent else palette.textPrimary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right-Docked Translucent Audio, Subtitles & Live Subtitle Style Drawer (MX Player inspired)
        if (showTracksSheet) {
            val audioStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Audio" }
            val subStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Subtitle" }
            val isStyleTab = tracksSheetTab == "style" || isOffline
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val drawerBgAlpha = when {
                isStyleTab && isAdjustingSubPosition -> 0.22f
                isStyleTab -> 0.44f
                else -> 0.72f
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Transparent)
                    .clickable {
                        isAdjustingSubPosition = false
                        showTracksSheet = false
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(if (isLandscape) Modifier.width(340.dp) else Modifier.fillMaxWidth(0.86f))
                        .background(Color(0xFF08080B).copy(alpha = drawerBgAlpha))
                        .border(0.5.dp, palette.glassBorder.copy(alpha = if (isStyleTab) 0.45f else 0.75f))
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clickable(enabled = false) {}
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Drawer Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isStyleTab) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        isAdjustingSubPosition = false
                                        if (isOffline) {
                                            showTracksSheet = false
                                        } else {
                                            tracksSheetTab = "tracks"
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Voltar",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isStyleTab) "Personalizar Legendas" else "Áudio e Legendas",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Scrollable Content
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        if (!isStyleTab) {
                            if (audioStreams.isNotEmpty()) {
                                item {
                                    Text("╪  ÁUDIO", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                                items(audioStreams, key = { "a_${it.index}" }) { stream ->
                                    TrackOptionRow(
                                        label = stream.friendlyLabel,
                                        selected = selectedAudioIndex == stream.index || (selectedAudioIndex == null && stream.isDefault),
                                        onClick = {
                                            selectedAudioIndex = stream.index
                                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            showTracksSheet = false
                                            scope.launch {
                                                val directOk = !isHlsFallback &&
                                                    AudioCapabilityHelper.isCodecDirectlyDecodable(
                                                        stream.codec,
                                                        stream.channels,
                                                        forceStereo = settings.forceStereoAudio,
                                                        hasBundledFfmpeg = true,
                                                    )
                                                if (directOk && selectExoAudioTrack(exoPlayer, stream, audioStreams)) {
                                                    // Switched instantaneously inside ExoPlayer (0 server FFmpeg!)
                                                } else {
                                                    startStream(forceHls = true, audioIdx = stream.index, subIdx = selectedSubIndex)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("╪  LEGENDAS", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                            item {
                                TrackOptionRow(
                                    label = "Desativadas",
                                    selected = selectedSubIndex == -1,
                                    onClick = {
                                        selectedSubIndex = -1
                                        appliedInitialSubtitle = true
                                        currentCues = emptyList()
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        showTracksSheet = false
                                    },
                                )
                            }
                            items(subStreams, key = { "s_${it.index}" }) { stream ->
                                TrackOptionRow(
                                    label = stream.friendlyLabel,
                                    selected = selectedSubIndex == stream.index,
                                    onClick = {
                                        selectedSubIndex = stream.index
                                        appliedInitialSubtitle = true
                                        currentCues = emptyList()
                                        showTracksSheet = false
                                        val selected = selectExoTextTrack(exoPlayer, stream, subStreams)
                                        if (!selected && isHlsFallback) {
                                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            scope.launch {
                                                startStream(forceHls = true, audioIdx = selectedAudioIndex, subIdx = stream.index)
                                            }
                                        }
                                    },
                                )
                            }
                        } else {
                            // Live Vertical Position (Margem inferior: Up / Down + Slider + Reset)
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "MARGEM INFERIOR  ·  ${(subtitleBottomPadding * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.White.copy(alpha = 0.10f))
                                                    .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp))
                                                    .clickable {
                                                        triggerHaptic()
                                                        val next = (subtitleBottomPadding - 0.02f).coerceIn(0.00f, 0.45f)
                                                        subtitleBottomPadding = next
                                                        scope.launch {
                                                            preferencesStore.updateAudioSubtitleSettings(subtitleBottomPaddingFraction = next)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = "Descer legenda",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.White.copy(alpha = 0.10f))
                                                    .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp))
                                                    .clickable {
                                                        triggerHaptic()
                                                        val next = (subtitleBottomPadding + 0.02f).coerceIn(0.00f, 0.45f)
                                                        subtitleBottomPadding = next
                                                        scope.launch {
                                                            preferencesStore.updateAudioSubtitleSettings(subtitleBottomPaddingFraction = next)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                                    contentDescription = "Subir legenda",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            SubtitleTabChip(
                                                label = "Padrão",
                                                selected = abs(subtitleBottomPadding - 0.08f) < 0.005f,
                                                onClick = {
                                                    triggerHaptic()
                                                    subtitleBottomPadding = 0.08f
                                                    scope.launch {
                                                        preferencesStore.updateAudioSubtitleSettings(subtitleBottomPaddingFraction = 0.08f)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    Slider(
                                        value = subtitleBottomPadding,
                                        onValueChange = { next ->
                                            isAdjustingSubPosition = true
                                            subtitleBottomPadding = next.coerceIn(0.00f, 0.45f)
                                        },
                                        onValueChangeFinished = {
                                            isAdjustingSubPosition = false
                                            val saved = subtitleBottomPadding
                                            scope.launch {
                                                preferencesStore.updateAudioSubtitleSettings(subtitleBottomPaddingFraction = saved)
                                            }
                                        },
                                        valueRange = 0.00f..0.45f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = palette.textPrimary,
                                            activeTrackColor = palette.accent,
                                            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                                        ),
                                    )
                                }
                            }

                            // Subtitle Color
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("COR", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    val colors = listOf(
                                        Triple("yellow", "Amarelo", Color(0xFFF5D042)),
                                        Triple("white", "Branco", Color(0xFFF5F5F5)),
                                        Triple("amber", "Âmbar", Color(0xFFF59E0B)),
                                        Triple("cyan", "Ciano", Color(0xFF67E8F9)),
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(colors) { (id, label, swatch) ->
                                            SubtitleTabChip(
                                                label = label,
                                                selected = settings.subtitleColor == id,
                                                swatchColor = swatch,
                                                onClick = {
                                                    triggerHaptic()
                                                    scope.launch {
                                                        preferencesStore.updateAudioSubtitleSettings(subtitleColor = id)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // Subtitle Font
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("FONTE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    val fonts = listOf(
                                        "sans_bold" to "Cinema Bold",
                                        "sans" to "Sem Serifa",
                                        "serif" to "Serifa",
                                        "mono" to "Mono",
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(fonts) { (id, label) ->
                                            SubtitleTabChip(
                                                label = label,
                                                selected = settings.subtitleFont == id,
                                                onClick = {
                                                    triggerHaptic()
                                                    scope.launch {
                                                        preferencesStore.updateAudioSubtitleSettings(subtitleFont = id)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // Subtitle Size
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("TAMANHO", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    val sizes = listOf(
                                        0.85f to "Pequena",
                                        1.05f to "Padrão",
                                        1.25f to "Grande",
                                        1.45f to "Extra",
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(sizes) { (scale, label) ->
                                            SubtitleTabChip(
                                                label = label,
                                                selected = abs(settings.subtitleSizeScale - scale) < 0.05f,
                                                onClick = {
                                                    triggerHaptic()
                                                    scope.launch {
                                                        preferencesStore.updateAudioSubtitleSettings(subtitleSizeScale = scale)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // Subtitle Background / Edge
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("CONTORNO / FUNDO", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    val bgs = listOf(
                                        "outline" to "Contorno",
                                        "shadow" to "Sombra",
                                        "box" to "Caixa",
                                        "none" to "Nenhum",
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(bgs) { (id, label) ->
                                            SubtitleTabChip(
                                                label = label,
                                                selected = settings.subtitleBackground == id,
                                                onClick = {
                                                    triggerHaptic()
                                                    scope.launch {
                                                        preferencesStore.updateAudioSubtitleSettings(subtitleBackground = id)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pinned bottom action: "Personalizar Legendas" in Tracks tab (like MX Player)
                    if (!isStyleTab) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp))
                                .clickable { tracksSheetTab = "style" }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Personalizar Legendas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        // External Player Handoff Modal (VLC / MX Player / Outro app at current position)
        if (showExternalPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { showExternalPicker = false },
                contentAlignment = Alignment.Center,
            ) {
                GlassPanel(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth(0.86f)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(6.dp),
                    strong = true,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Continuar em player externo",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "Abre o vídeo em ${formatDuration(maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs))} (DirectPlay).",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        listOf(
                            ExternalPlayerTarget.VLC,
                            ExternalPlayerTarget.MX_PLAYER,
                            ExternalPlayerTarget.CHOOSER,
                        ).forEach { target ->
                            VelvetGlassButton(
                                text = target.label,
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                onClick = {
                                    showExternalPicker = false
                                    val handoffPosMs = maxOf(exoPlayer.currentPosition.coerceAtLeast(0L), positionMs)
                                    scope.launch {
                                        teardownActiveSession(handoffPosMs)
                                        val session = preferencesStore.currentSession()
                                        ExternalPlayerLauncher.launchForItem(
                                            context = context,
                                            target = target,
                                            itemId = currentItemId,
                                            jellyfinRepository = jellyfinRepository,
                                            downloadRepository = downloadRepository,
                                            session = session,
                                            overridePositionMs = handoffPosMs,
                                        ).onSuccess {
                                            onBack()
                                        }.onFailure { err ->
                                            flashHud(err.message ?: "App não encontrado")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun selectExoAudioTrack(
    exoPlayer: ExoPlayer,
    stream: MediaStream,
    allAudioStreams: List<MediaStream>,
): Boolean {
    val audioGroups = exoPlayer.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    if (audioGroups.isEmpty()) return false

    fun isPlayable(group: Tracks.Group, index: Int): Boolean {
        val support = group.getTrackSupport(index)
        return support == C.FORMAT_HANDLED || support == C.FORMAT_EXCEEDS_CAPABILITIES
    }

    // 1. Exact container ordinal match (most reliable for MKV/MP4 Direct Play)
    val ordinal = allAudioStreams.indexOfFirst { it.index == stream.index }
    if (ordinal in audioGroups.indices) {
        val group = audioGroups[ordinal]
        for (i in 0 until group.length) {
            if (isPlayable(group, i)) {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                    .build()
                return true
            }
        }
    }

    // 2. Fallback: match by label or ISO-639 language equivalence (por/pt, eng/en, etc.)
    for (group in audioGroups) {
        for (i in 0 until group.length) {
            if (!isPlayable(group, i)) continue
            val format = group.getTrackFormat(i)
            val langMatch = stream.language != null && (
                format.language.equals(stream.language, ignoreCase = true) ||
                    AudioCapabilityHelper.matchesLanguage(format.language, stream.language)
                )
            if (format.label == stream.friendlyLabel || langMatch) {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                    .build()
                return true
            }
        }
    }
    return false
}

private fun selectExoTextTrack(
    exoPlayer: ExoPlayer,
    stream: MediaStream,
    allSubStreams: List<MediaStream>,
): Boolean {
    val textGroups = exoPlayer.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    if (textGroups.isEmpty()) return false

    fun applyOverride(group: Tracks.Group, trackIndex: Int): Boolean {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
            .build()
        return true
    }

    fun isSidecarGroup(group: Tracks.Group): Boolean {
        return (0 until group.length).any { idx ->
            group.getTrackFormat(idx).id?.contains("velvet_sub_") == true
        }
    }

    val targetId = "velvet_sub_${stream.index}"

    // 1. Exact match by our custom WebVTT sidecar ID (external subtitles & HLS single-track sidecars)
    for (group in textGroups) {
        for (i in 0 until group.length) {
            val id = group.getTrackFormat(i).id
            if (id == targetId || id?.endsWith(":$targetId") == true) {
                return applyOverride(group, i)
            }
        }
    }

    // External subtitles must only match their sidecar track — never fall back to an embedded track.
    if (stream.isExternal) return false

    // 2. Embedded container track: map strictly by 0-based ordinal among embedded (isExternal == false)
    // subtitles only, excluding sidecar groups so external .srt files or audio streams never shift indices!
    val embeddedGroups = textGroups.filterNot(::isSidecarGroup)
    val embeddedOrdinal = AudioCapabilityHelper.embeddedSubtitleOrdinal(stream, allSubStreams)
    if (embeddedOrdinal in embeddedGroups.indices && embeddedGroups[embeddedOrdinal].length > 0) {
        return applyOverride(embeddedGroups[embeddedOrdinal], 0)
    }

    // 3. Fallback on embedded groups by exact label
    for (group in embeddedGroups) {
        for (i in 0 until group.length) {
            val format = group.getTrackFormat(i)
            if (format.label == stream.friendlyLabel || (!stream.title.isNullOrBlank() && format.label == stream.title)) {
                return applyOverride(group, i)
            }
        }
    }

    return false
}

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SubtitleTabChip(
    label: String,
    selected: Boolean,
    swatchColor: Color? = null,
    onClick: () -> Unit,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (selected) palette.accent.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.06f),
            )
            .border(
                0.5.dp,
                if (selected) palette.accent.copy(alpha = 0.72f) else palette.glassBorder,
                RoundedCornerShape(4.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (swatchColor != null) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.5f), CircleShape),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.textPrimary else palette.textSecondary,
        )
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
