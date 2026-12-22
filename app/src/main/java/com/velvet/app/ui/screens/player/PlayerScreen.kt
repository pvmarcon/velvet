package com.velvet.app.ui.screens.player

import android.app.Activity
import android.net.Uri
import android.view.KeyEvent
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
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
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.remote.jellyfin.MediaStream
import com.velvet.app.data.remote.jellyfin.PlaybackStartInfo
import com.velvet.app.data.remote.jellyfin.PlaybackStopInfo
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    itemId: String,
    jellyfinRepository: JellyfinRepository,
    downloadRepository: DownloadRepository,
    preferencesStore: PreferencesStore,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("Carregando...") }
    var subtitle by remember { mutableStateOf("") }
    var playModeLabel by remember { mutableStateOf("Direct Play") }
    var mediaSource by remember { mutableStateOf<MediaSourceInfo?>(null) }
    var playSessionId by remember { mutableStateOf<String?>(null) }
    var isOffline by remember { mutableStateOf(false) }
    var isHlsFallback by remember { mutableStateOf(false) }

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

    BackHandler(enabled = showTracksSheet) {
        showTracksSheet = false
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()
    }

    // Keep screen on and hide system bars while watching
    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.show(WindowInsetsCompat.Type.systemBars())
            val finalTicks = exoPlayer.currentPosition.coerceAtLeast(0L) * 10_000L
            if (!isOffline) {
                scope.launch {
                    jellyfinRepository.reportPlaybackStopped(
                        PlaybackStopInfo(
                            itemId = itemId,
                            mediaSourceId = mediaSource?.id,
                            playSessionId = playSessionId,
                            positionTicks = finalTicks,
                        ),
                    )
                }
            }
            exoPlayer.release()
        }
    }

    suspend fun startStream(forceHls: Boolean, audioIdx: Int? = selectedAudioIndex, subIdx: Int? = selectedSubIndex) {
        errorText = null
        isBuffering = true
        val offline = downloadRepository.getCompletedDownload(itemId)
        if (offline != null && !forceHls) {
            isOffline = true
            title = offline.title
            subtitle = offline.subtitle
            playModeLabel = "Offline"
            val mediaItem = MediaItem.fromUri(Uri.fromFile(File(offline.localFilePath)))
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            return
        }

        isOffline = false
        val session = preferencesStore.currentSession()
        val detail = jellyfinRepository.getItemDetail(itemId).getOrNull()
        title = detail?.name ?: "Reproduzindo"
        subtitle = if (detail?.type == "Episode") {
            listOfNotNull(detail.seriesName, detail.episodeCode).joinToString(" • ")
        } else {
            detail?.productionYear?.toString().orEmpty()
        }
        val resumeMs = ((detail?.userData?.playbackPositionTicks ?: 0L) / 10_000L).coerceAtLeast(0L)

        val pbInfo = jellyfinRepository.getPlaybackInfo(itemId, detail?.userData?.playbackPositionTicks ?: 0L)
            .getOrElse {
                errorText = it.message ?: "Erro ao obter stream do Jellyfin"
                isBuffering = false
                return
            }

        val source = pbInfo.mediaSources.firstOrNull()
        mediaSource = source
        playSessionId = pbInfo.playSessionId

        val useDirect = !forceHls && session.preferDirectPlay && (source?.supportsDirectPlay != false)
        val streamUrl = if (useDirect) {
            playModeLabel = "Direct Play"
            JellyfinUrlBuilder.directStreamUrl(
                serverUrl = session.serverUrl,
                itemId = itemId,
                mediaSourceId = source?.id,
                accessToken = session.accessToken,
            )
        } else {
            playModeLabel = "HLS Transcode"
            isHlsFallback = true
            JellyfinUrlBuilder.hlsTranscodeUrl(
                serverUrl = session.serverUrl,
                itemId = itemId,
                mediaSourceId = source?.id,
                accessToken = session.accessToken,
                deviceId = session.deviceId,
                playSessionId = pbInfo.playSessionId,
                maxBitrateBps = session.maxBitrateMbps * 1_000_000L,
                audioStreamIndex = audioIdx,
                subtitleStreamIndex = subIdx,
            )
        }

        // Attach external VTT subtitle configurations
        val subtitleConfigs = source?.mediaStreams
            .orEmpty()
            .filter { it.type == "Subtitle" && (it.isExternal || it.deliveryUrl != null) }
            .map { sub ->
                val url = JellyfinUrlBuilder.subtitleUrl(
                    serverUrl = session.serverUrl,
                    itemId = itemId,
                    mediaSourceId = source?.id ?: itemId,
                    stream = sub,
                    accessToken = session.accessToken,
                )
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
                    .setMimeType(MimeTypes.TEXT_VTT)
                    .setLanguage(sub.language)
                    .setLabel(sub.friendlyLabel)
                    .setSelectionFlags(if (sub.index == subIdx || (subIdx == null && sub.isDefault)) C.SELECTION_FLAG_DEFAULT else 0)
                    .build()
            }

        val mediaItem = MediaItem.Builder()
            .setUri(streamUrl)
            .setSubtitleConfigurations(subtitleConfigs)
            .apply {
                if (!useDirect) setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            .build()

        exoPlayer.setMediaItem(mediaItem, if (positionMs > 0L) positionMs else resumeMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        jellyfinRepository.reportPlaybackStart(
            PlaybackStartInfo(
                itemId = itemId,
                mediaSourceId = source?.id,
                playSessionId = pbInfo.playSessionId,
                positionTicks = (if (positionMs > 0L) positionMs else resumeMs) * 10_000L,
                playMethod = if (useDirect) "DirectStream" else "Transcode",
                audioStreamIndex = audioIdx,
                subtitleStreamIndex = subIdx,
            ),
        )
    }

    // Attach ExoPlayer listener with automatic HLS fallback if Direct Play fails
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!isOffline && !isHlsFallback) {
                    scope.launch { startStream(forceHls = true) }
                } else {
                    errorText = "Erro de reprodução: ${error.localizedMessage ?: error.errorCodeName}"
                    isBuffering = false
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(itemId) {
        startStream(forceHls = false)
    }

    // Progress ticker + periodic Jellyfin progress sync
    LaunchedEffect(exoPlayer) {
        var tickCounter = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            tickCounter++
            if (!isOffline && tickCounter % 10 == 0 && durationMs > 0L) {
                jellyfinRepository.reportPlaybackProgress(
                    PlaybackStartInfo(
                        itemId = itemId,
                        mediaSourceId = mediaSource?.id,
                        playSessionId = playSessionId,
                        positionTicks = positionMs * 10_000L,
                        isPaused = !isPlaying,
                        playMethod = if (isHlsFallback) "Transcode" else "DirectStream",
                    ),
                )
            }
            delay(1000)
        }
    }

    // Auto-hide controls after 4.5s while playing
    LaunchedEffect(controlsVisible, isPlaying, showTracksSheet) {
        if (controlsVisible && isPlaying && !showTracksSheet) {
            delay(4500)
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
                            exoPlayer.seekBack()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                            controlsVisible = true
                            exoPlayer.seekForward()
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { controlsVisible = !controlsVisible },
            ),
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (isBuffering && errorText == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp),
                color = palette.accent,
                strokeWidth = 3.dp,
            )
        }

        if (errorText != null) {
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                strong = true,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(errorText!!, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isHlsFallback && !isOffline) {
                            VelvetGlassButton(
                                text = "Tentar Transcode HLS",
                                accentTint = true,
                                onClick = { scope.launch { startStream(forceHls = true) } },
                            )
                        }
                        VelvetGlassButton(text = "Fechar", onClick = onBack)
                    }
                }
            }
        }

        // Glassmorphic HUD Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && errorText == null,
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
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.85f),
                            ),
                        ),
                    ),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VelvetGlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        onClick = onBack,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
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

                    // Mode badge (Direct Play / HLS / Offline)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.accent.copy(alpha = 0.24f))
                            .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = playModeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentSoft,
                        )
                    }

                    // Speed cycle
                    VelvetGlassButton(
                        text = "${playbackSpeed}x",
                        icon = Icons.Rounded.Speed,
                        onClick = {
                            playbackSpeed = when (playbackSpeed) {
                                1.0f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2.0f
                                else -> 1.0f
                            }
                            exoPlayer.setPlaybackSpeed(playbackSpeed)
                        },
                    )

                    if (!isOffline) {
                        VelvetGlassIconButton(
                            icon = Icons.Rounded.Subtitles,
                            contentDescription = "Áudio e Legendas",
                            onClick = { showTracksSheet = true },
                        )
                    }
                }

                // Center Play/Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Voltar 10s",
                        onClick = { exoPlayer.seekBack() },
                        size = 54.dp,
                    )
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            .focusable()
                            .clickable {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                            tint = palette.onAccent,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Avançar 10s",
                        onClick = { exoPlayer.seekForward() },
                        size = 54.dp,
                    )
                }

                // Bottom Seek Bar
                GlassPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    shape = RoundedCornerShape(22.dp),
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column {
                        Slider(
                            value = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                val target = (fraction * durationMs).toLong()
                                positionMs = target
                                exoPlayer.seekTo(target)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            ),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatDuration(positionMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                            )
                            if (!isOffline) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            scope.launch { startStream(forceHls = !isHlsFallback) }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = palette.accentSoft,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (isHlsFallback) "Voltar Direct Play" else "Forçar HLS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accentSoft,
                                    )
                                }
                            }
                            Text(
                                text = formatDuration(durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Audio & Subtitle Picker Overlay
        if (showTracksSheet) {
            val audioStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Audio" }
            val subStreams = mediaSource?.mediaStreams.orEmpty().filter { it.type == "Subtitle" }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable { showTracksSheet = false },
                contentAlignment = Alignment.Center,
            ) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(24.dp),
                    strong = true,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        item {
                            Text("Áudio e Legendas", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                        }
                        if (audioStreams.isNotEmpty()) {
                            item {
                                Text("Faixas de Áudio", style = MaterialTheme.typography.titleSmall, color = palette.accentSoft)
                            }
                            items(audioStreams, key = { "a_${it.index}" }) { stream ->
                                TrackOptionRow(
                                    label = stream.friendlyLabel,
                                    selected = selectedAudioIndex == stream.index || (selectedAudioIndex == null && stream.isDefault),
                                    onClick = {
                                        selectedAudioIndex = stream.index
                                        showTracksSheet = false
                                        scope.launch { startStream(forceHls = true, audioIdx = stream.index, subIdx = selectedSubIndex) }
                                    },
                                )
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Legendas", style = MaterialTheme.typography.titleSmall, color = palette.accentSoft)
                        }
                        item {
                            TrackOptionRow(
                                label = "Desativadas",
                                selected = selectedSubIndex == -1,
                                onClick = {
                                    selectedSubIndex = -1
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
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
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .build()
                                    selectExoTextTrack(exoPlayer, stream)
                                    showTracksSheet = false
                                },
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            VelvetGlassButton(
                                text = "Fechar",
                                onClick = { showTracksSheet = false },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun selectExoTextTrack(exoPlayer: ExoPlayer, stream: MediaStream) {
    val groups = exoPlayer.currentTracks.groups
    for (group in groups) {
        if (group.type == C.TRACK_TYPE_TEXT) {
            for (i in 0 until group.length) {
                val format = group.getTrackFormat(i)
                if (format.label == stream.friendlyLabel || format.language == stream.language) {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                        .build()
                    return
                }
            }
        }
    }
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
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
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
                tint = palette.accentSoft,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
