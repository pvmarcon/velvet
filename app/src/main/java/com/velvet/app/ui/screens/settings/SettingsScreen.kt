package com.velvet.app.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.BuildConfig
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.data.repository.JellyseerrRepository
import com.velvet.app.data.repository.StorageStats
import com.velvet.app.data.update.AppUpdateInfo
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.LinearHairlineDivider
import com.velvet.app.ui.components.LinearSectionGroup
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetTextField
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.screens.downloads.formatBytes
import com.velvet.app.ui.theme.VelvetColors
import com.velvet.app.ui.theme.VelvetThemePreset
import kotlinx.coroutines.launch

private enum class SettingsPage(val title: String) {
    ROOT("Configurações"),
    PLAYBACK("Reprodução e controles"),
    AUDIO_SUBS("Áudio e legendas"),
    APPEARANCE("Aparência"),
    STORAGE("Downloads e armazenamento"),
    INTEGRATIONS("Integrações"),
    UPDATES("Atualizações e sistema"),
}

@Composable
fun SettingsScreen(
    preferencesStore: PreferencesStore,
    jellyfinRepository: JellyfinRepository,
    jellyseerrRepository: JellyseerrRepository,
    downloadRepository: DownloadRepository,
    availableUpdate: AppUpdateInfo?,
    isDownloadingUpdate: Boolean,
    updateProgress: Float,
    onCheckForUpdates: suspend () -> String,
    onInstallUpdate: () -> Unit,
    isWideLayout: Boolean,
    onLoggedOut: () -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val session by preferencesStore.sessionFlow.collectAsState(initial = VelvetSessionState())
    val savedAccounts by jellyfinRepository.savedAccountsFlow.collectAsState(initial = emptyList())

    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var storageStats by remember { mutableStateOf<StorageStats?>(null) }
    var showQuickConnectModal by remember { mutableStateOf(false) }

    BackHandler(enabled = currentPage != SettingsPage.ROOT || showQuickConnectModal) {
        if (showQuickConnectModal) showQuickConnectModal = false
        else currentPage = SettingsPage.ROOT
    }

    LaunchedEffect(currentPage) {
        if (currentPage == SettingsPage.ROOT || currentPage == SettingsPage.STORAGE) {
            storageStats = downloadRepository.getStorageStats()
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.06f) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                // Top Header Bar (matches Streamyfin clean top bar + crimson Logout on root)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (currentPage != SettingsPage.ROOT) {
                            VelvetGlassIconButton(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Voltar",
                                onClick = { currentPage = SettingsPage.ROOT },
                                size = 36.dp,
                            )
                        }
                        Text(
                            text = currentPage.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (currentPage == SettingsPage.ROOT) {
                        Text(
                            text = "SAIR",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.badgeError,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    scope.launch {
                                        jellyfinRepository.logout()
                                        onLoggedOut()
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }

                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "settingsPage",
                    modifier = Modifier.weight(1f),
                ) { page ->
                    when (page) {
                        SettingsPage.ROOT -> SettingsRootHub(
                            session = session,
                            savedAccountsCount = savedAccounts.size,
                            savedAccounts = savedAccounts,
                            storageStats = storageStats,
                            hasUpdate = availableUpdate != null,
                            isWideLayout = isWideLayout,
                            onSwitchAccount = { acc -> scope.launch { jellyfinRepository.switchAccount(acc) } },
                            onOpenQuickConnect = { showQuickConnectModal = true },
                            onNavigate = { currentPage = it },
                        )

                        SettingsPage.PLAYBACK -> PlaybackSettingsSubscreen(
                            session = session,
                            preferencesStore = preferencesStore,
                            isWideLayout = isWideLayout,
                        )

                        SettingsPage.AUDIO_SUBS -> AudioSubtitleSettingsSubscreen(
                            session = session,
                            preferencesStore = preferencesStore,
                            isWideLayout = isWideLayout,
                        )

                        SettingsPage.APPEARANCE -> AppearanceSettingsSubscreen(
                            session = session,
                            preferencesStore = preferencesStore,
                            isWideLayout = isWideLayout,
                        )

                        SettingsPage.STORAGE -> StorageSettingsSubscreen(
                            session = session,
                            storageStats = storageStats,
                            preferencesStore = preferencesStore,
                            downloadRepository = downloadRepository,
                            onRefreshStats = { scope.launch { storageStats = downloadRepository.getStorageStats() } },
                            isWideLayout = isWideLayout,
                        )

                        SettingsPage.INTEGRATIONS -> IntegrationsSubscreen(
                            session = session,
                            onDisconnectJellyseerr = { scope.launch { jellyseerrRepository.disconnect() } },
                            isWideLayout = isWideLayout,
                        )

                        SettingsPage.UPDATES -> UpdatesSystemSubscreen(
                            session = session,
                            preferencesStore = preferencesStore,
                            availableUpdate = availableUpdate,
                            isDownloadingUpdate = isDownloadingUpdate,
                            updateProgress = updateProgress,
                            onCheckForUpdates = onCheckForUpdates,
                            onInstallUpdate = onInstallUpdate,
                            isWideLayout = isWideLayout,
                        )
                    }
                }
            }

            if (showQuickConnectModal) {
                AuthorizeQuickConnectDialog(
                    jellyfinRepository = jellyfinRepository,
                    onDismiss = { showQuickConnectModal = false },
                )
            }
        }
    }
}

@Composable
private fun SettingsRootHub(
    session: VelvetSessionState,
    savedAccountsCount: Int,
    savedAccounts: List<com.velvet.app.data.local.ServerAccountEntity>,
    storageStats: StorageStats?,
    hasUpdate: Boolean,
    isWideLayout: Boolean,
    onSwitchAccount: (com.velvet.app.data.local.ServerAccountEntity) -> Unit,
    onOpenQuickConnect: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
) {
    val palette = VelvetColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // User & Server Info
        item(key = "user_info") {
            LinearSectionGroup(title = "Informações do usuário") {
                InfoKeyValueRow("Usuário", session.username.ifBlank { "—" })
                LinearHairlineDivider()
                InfoKeyValueRow("Servidor", session.serverUrl.ifBlank { "—" })
                LinearHairlineDivider()
                InfoKeyValueRow("Dispositivo", session.deviceId.take(22).ifBlank { "—" })
                LinearHairlineDivider()
                InfoKeyValueRow("Versão", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                if (savedAccountsCount > 1) {
                    LinearHairlineDivider()
                    savedAccounts.forEachIndexed { idx, acc ->
                        val isCurrent = acc.serverUrl == session.serverUrl && acc.userId == session.userId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isCurrent) { onSwitchAccount(acc) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${acc.username} · ${acc.serverName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) palette.textPrimary else palette.textSecondary,
                            )
                            if (isCurrent) {
                                Icon(Icons.Rounded.Check, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            } else {
                                Text("TROCAR", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            }
                        }
                        if (idx < savedAccounts.lastIndex) LinearHairlineDivider()
                    }
                }
            }
        }

        // Quick Connect Authorization (Authorize TV / Browser directly from phone)
        item(key = "quick_connect") {
            LinearSectionGroup(title = "Conexão rápida") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusable()
                        .clickable(onClick = onOpenQuickConnect)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, tint = palette.accent, modifier = Modifier.size(19.dp))
                        Text(
                            text = "Autorizar conexão rápida",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = palette.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Categories Navigation List (Clean & Granular)
        item(key = "categories") {
            LinearSectionGroup(title = "Categorias") {
                CategoryNavRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "Reprodução e controles",
                    subtitle = "Gestos, salto, buffer, velocidade e auto-play",
                    onClick = { onNavigate(SettingsPage.PLAYBACK) },
                )
                LinearHairlineDivider()
                CategoryNavRow(
                    icon = Icons.Rounded.Subtitles,
                    title = "Áudio e legendas",
                    subtitle = "Idiomas padrão, estéreo, tamanho e estilo",
                    onClick = { onNavigate(SettingsPage.AUDIO_SUBS) },
                )
                LinearHairlineDivider()
                CategoryNavRow(
                    icon = Icons.Rounded.Palette,
                    title = "Aparência",
                    subtitle = "${session.themePreset.displayName} · scanlines e splash",
                    onClick = { onNavigate(SettingsPage.APPEARANCE) },
                )
                LinearHairlineDivider()
                CategoryNavRow(
                    icon = Icons.Rounded.DownloadForOffline,
                    title = "Downloads e armazenamento",
                    subtitle = if (session.downloadWifiOnly) "Somente Wi-Fi · cache e espaço" else "Qualquer rede · cache e espaço",
                    onClick = { onNavigate(SettingsPage.STORAGE) },
                )
                LinearHairlineDivider()
                CategoryNavRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Integrações",
                    subtitle = if (session.isJellyseerrConfigured) "Jellyseerr conectado" else "Jellyseerr não configurado",
                    onClick = { onNavigate(SettingsPage.INTEGRATIONS) },
                )
                LinearHairlineDivider()
                CategoryNavRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Atualizações e sistema",
                    subtitle = if (hasUpdate) "Nova versão disponível!" else "v${BuildConfig.VERSION_NAME}",
                    highlightSubtitle = hasUpdate,
                    onClick = { onNavigate(SettingsPage.UPDATES) },
                )
            }
        }

        // Device & App Storage Bar (inspired by ref_1.jpg)
        if (storageStats != null) {
            item(key = "storage_bar") {
                StorageSummaryCard(stats = storageStats)
            }
        }
    }
}

@Composable
private fun PlaybackSettingsSubscreen(
    session: VelvetSessionState,
    preferencesStore: PreferencesStore,
    isWideLayout: Boolean,
) {
    val scope = rememberCoroutineScope()
    val seekSteps = listOf(5, 10, 15, 30, 60)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "media_controls") {
            LinearSectionGroup(title = "Controles de mídia") {
                StepperRow(
                    label = "Tempo de avanço",
                    valueText = "${session.seekForwardSec}s",
                    canDecrease = session.seekForwardSec > seekSteps.first(),
                    canIncrease = session.seekForwardSec < seekSteps.last(),
                    onDecrease = {
                        val prev = seekSteps.lastOrNull { it < session.seekForwardSec } ?: seekSteps.first()
                        scope.launch { preferencesStore.updatePlaybackSettings(seekForwardSec = prev) }
                    },
                    onIncrease = {
                        val next = seekSteps.firstOrNull { it > session.seekForwardSec } ?: seekSteps.last()
                        scope.launch { preferencesStore.updatePlaybackSettings(seekForwardSec = next) }
                    },
                )
                LinearHairlineDivider()
                StepperRow(
                    label = "Tempo de recuo",
                    valueText = "${session.seekBackwardSec}s",
                    canDecrease = session.seekBackwardSec > seekSteps.first(),
                    canIncrease = session.seekBackwardSec < seekSteps.last(),
                    onDecrease = {
                        val prev = seekSteps.lastOrNull { it < session.seekBackwardSec } ?: seekSteps.first()
                        scope.launch { preferencesStore.updatePlaybackSettings(seekBackwardSec = prev) }
                    },
                    onIncrease = {
                        val next = seekSteps.firstOrNull { it > session.seekBackwardSec } ?: seekSteps.last()
                        scope.launch { preferencesStore.updatePlaybackSettings(seekBackwardSec = next) }
                    },
                )
            }
        }

        item(key = "gestures") {
            LinearSectionGroup(title = "Controles por gestos") {
                ToggleRow(
                    title = "Deslizar na horizontal para saltar",
                    subtitle = "Arraste para esquerda/direita no vídeo para avançar ou voltar.",
                    checked = session.gestureHorizontalSeek,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(gestureHorizontalSeek = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Brilho no lado esquerdo",
                    subtitle = "Deslize para cima/baixo na metade esquerda da tela.",
                    checked = session.gestureLeftBrightness,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(gestureLeftBrightness = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Volume no lado direito",
                    subtitle = "Deslize para cima/baixo na metade direita da tela.",
                    checked = session.gestureRightVolume,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(gestureRightVolume = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Manter pressionado para acelerar",
                    subtitle = "Segure na tela para acelerar temporariamente até soltar.",
                    checked = session.gestureHoldSpeed,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(gestureHoldSpeed = it) } },
                )
                if (session.gestureHoldSpeed) {
                    LinearHairlineDivider()
                    ChipSelectorRow(
                        title = "Velocidade ao manter pressionado",
                        options = listOf(1.5f to "1.5x", 2.0f to "2.0x", 2.5f to "2.5x", 3.0f to "3.0x"),
                        selected = session.holdPlaybackSpeed,
                        onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(holdPlaybackSpeed = it) } },
                    )
                }
            }
        }

        item(key = "behavior") {
            LinearSectionGroup(title = "Comportamento do player") {
                ChipSelectorRow(
                    title = "Reprodutor de vídeo",
                    options = listOf(
                        "internal" to "Velvet",
                        "vlc" to "VLC",
                        "mxplayer" to "MX Player",
                        "chooser" to "Perguntar",
                    ),
                    selected = session.externalPlayer,
                    onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(externalPlayer = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Orientação do player",
                    options = listOf("auto" to "Auto", "landscape" to "Paisagem", "portrait" to "Retrato"),
                    selected = session.playerOrientation,
                    onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(playerOrientation = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Formato da tela padrão",
                    options = listOf("fit" to "Original", "zoom" to "Tela cheia", "fill" to "Esticar"),
                    selected = session.playerResizeMode,
                    onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(playerResizeMode = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Bitrate máximo (HLS)",
                    options = listOf(40 to "Máximo", 20 to "20M", 10 to "10M", 5 to "5M"),
                    selected = session.maxBitrateMbps,
                    onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(maxBitrateMbps = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Velocidade padrão",
                    options = listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x", 2.0f to "2.0x"),
                    selected = session.defaultPlaybackSpeed,
                    onSelect = { scope.launch { preferencesStore.updatePlaybackSettings(defaultPlaybackSpeed = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Perguntar se retomar ou começar do início",
                    subtitle = "Exibe opção ao abrir vídeos já iniciados.",
                    checked = session.askResumeOrRestart,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(askResumeOrRestart = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Reproduzir próximo episódio automaticamente",
                    subtitle = "Avança automaticamente ao finalizar um episódio.",
                    checked = session.autoPlayNextEpisode,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(autoPlayNextEpisode = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Retorno tátil",
                    subtitle = "Vibração sutil em gestos e controles do player.",
                    checked = session.enableHaptics,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(enableHaptics = it) } },
                )
            }
        }

        item(key = "buffer") {
            LinearSectionGroup(title = "Memória intermediária (Buffer)") {
                StepperRow(
                    label = "Duração do buffer",
                    valueText = "${session.bufferForwardSec}s",
                    canDecrease = session.bufferForwardSec > 5,
                    canIncrease = session.bufferForwardSec < 60,
                    onDecrease = { scope.launch { preferencesStore.updatePlaybackSettings(bufferForwardSec = session.bufferForwardSec - 5) } },
                    onIncrease = { scope.launch { preferencesStore.updatePlaybackSettings(bufferForwardSec = session.bufferForwardSec + 5) } },
                )
                LinearHairlineDivider()
                StepperRow(
                    label = "Buffer para trás",
                    valueText = "${session.bufferBackSec}s",
                    canDecrease = session.bufferBackSec > 5,
                    canIncrease = session.bufferBackSec < 60,
                    onDecrease = { scope.launch { preferencesStore.updatePlaybackSettings(bufferBackSec = session.bufferBackSec - 5) } },
                    onIncrease = { scope.launch { preferencesStore.updatePlaybackSettings(bufferBackSec = session.bufferBackSec + 5) } },
                )
            }
        }
    }
}

@Composable
private fun AudioSubtitleSettingsSubscreen(
    session: VelvetSessionState,
    preferencesStore: PreferencesStore,
    isWideLayout: Boolean,
) {
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "audio") {
            LinearSectionGroup(title = "Áudio") {
                ChipSelectorRow(
                    title = "Idioma preferido de áudio",
                    options = listOf(
                        "system" to "Sistema",
                        "por" to "Português",
                        "eng" to "Inglês",
                        "jpn" to "Japonês",
                        "spa" to "Espanhol",
                        "original" to "Original",
                    ),
                    selected = session.preferredAudioLang,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(preferredAudioLang = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Preferir Direct Play",
                    subtitle = "Reproduz direto quando suportado (fallback automático para AAC se necessário).",
                    checked = session.preferDirectPlay,
                    onCheckedChange = { scope.launch { preferencesStore.updatePlaybackSettings(preferDirectPlay = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Forçar áudio estéreo (2.0)",
                    subtitle = "Converte trilhas 5.1/7.1 para estéreo AAC; ideal para fones e celulares.",
                    checked = session.forceStereoAudio,
                    onCheckedChange = { scope.launch { preferencesStore.updateAudioSubtitleSettings(forceStereoAudio = it) } },
                )
            }
        }

        item(key = "subtitles") {
            LinearSectionGroup(title = "Legendas · Padrão Cinema") {
                CinemaSubtitlePreviewBox(
                    subtitleColor = session.subtitleColor,
                    subtitleFont = session.subtitleFont,
                    subtitleBackground = session.subtitleBackground,
                    subtitleSizeScale = session.subtitleSizeScale,
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Idioma preferido de legendas",
                    options = listOf("por" to "Português", "eng" to "Inglês", "spa" to "Espanhol", "off" to "Desativadas"),
                    selected = session.preferredSubtitleLang,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(preferredSubtitleLang = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Modo de legendas",
                    options = listOf("default" to "Padrão", "always" to "Sempre", "forced" to "Forçadas", "off" to "Nenhuma"),
                    selected = session.subtitleMode,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(subtitleMode = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Cor da legenda",
                    options = listOf(
                        "yellow" to "Amarelo Cinema",
                        "white" to "Branco",
                        "amber" to "Âmbar",
                        "cyan" to "Ciano",
                    ),
                    selected = session.subtitleColor,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(subtitleColor = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Fonte",
                    options = listOf(
                        "sans_bold" to "Cinema Bold",
                        "serif" to "Clássica Serif",
                        "sans" to "Sans",
                        "mono" to "Mono",
                    ),
                    selected = session.subtitleFont,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(subtitleFont = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Contorno e fundo",
                    options = listOf(
                        "outline" to "Contorno Cinema",
                        "shadow" to "Sombra",
                        "box" to "Fundo escuro",
                        "none" to "Limpo",
                    ),
                    selected = session.subtitleBackground,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(subtitleBackground = it) } },
                )
                LinearHairlineDivider()
                ChipSelectorRow(
                    title = "Tamanho da fonte",
                    options = listOf(0.85f to "Pequeno", 1.05f to "Cinema", 1.25f to "Grande", 1.45f to "Extra"),
                    selected = session.subtitleSizeScale,
                    onSelect = { scope.launch { preferencesStore.updateAudioSubtitleSettings(subtitleSizeScale = it) } },
                )
            }
        }
    }
}

@Composable
private fun CinemaSubtitlePreviewBox(
    subtitleColor: String,
    subtitleFont: String,
    subtitleBackground: String,
    subtitleSizeScale: Float,
) {
    val palette = VelvetColors.current
    val textColor = when (subtitleColor) {
        "white" -> Color(0xFFF5F5F5)
        "amber" -> Color(0xFFF59E0B)
        "cyan" -> Color(0xFF67E8F9)
        else -> Color(0xFFF5D042) // Classic Cinema Yellow
    }
    val fontFamily = when (subtitleFont) {
        "serif" -> FontFamily.Serif
        "mono" -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val fontWeight = when (subtitleFont) {
        "sans" -> FontWeight.Normal
        else -> FontWeight.Bold
    }
    val fontSize = (14.5f * subtitleSizeScale).sp
    val lineHeight = (19.5f * subtitleSizeScale).sp
    val sampleText = "Nós não tememos a escuridão.\nÉ nela que o sinal fica mais claro."

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PREVIEW EM TEMPO REAL",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                letterSpacing = 1.2.sp,
            )
            Text(
                text = "16:9  ·  24FPS",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black)
                .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp)),
        ) {
            // Simulated atmospheric widescreen cinema frame between letterbox bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize()
                    .padding(vertical = 14.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2A2622),
                                Color(0xFF151417),
                                Color(0xFF070709),
                            ),
                            center = Offset(320f, 140f),
                            radius = 520f,
                        ),
                    ),
            )

            // Subtle cinema frame vignette + timecode marker
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                    ),
            )

            Text(
                text = "01:14:22",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )

            // Live styled subtitle preview anchored in lower third (matching PlayerView 8% bottom padding)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 16.dp)
                    .then(
                        if (subtitleBackground == "box") {
                            Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xB8000000))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val baseStyle = TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.2.sp,
                )

                if (subtitleBackground == "outline") {
                    // Crisp black cinema outline drawn underneath the foreground text
                    Text(
                        text = sampleText,
                        style = baseStyle.copy(
                            color = Color.Black,
                            drawStyle = Stroke(width = 7f, join = StrokeJoin.Round),
                        ),
                    )
                }

                Text(
                    text = sampleText,
                    style = baseStyle.copy(
                        color = textColor,
                        shadow = when (subtitleBackground) {
                            "shadow" -> Shadow(
                                color = Color.Black,
                                offset = Offset(2f, 3f),
                                blurRadius = 6f,
                            )
                            "outline" -> Shadow(
                                color = Color.Black.copy(alpha = 0.65f),
                                offset = Offset(0f, 2f),
                                blurRadius = 3f,
                            )
                            else -> null
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppearanceSettingsSubscreen(
    session: VelvetSessionState,
    preferencesStore: PreferencesStore,
    isWideLayout: Boolean,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "themes") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "╪  TEMAS OLED",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    letterSpacing = 1.6.sp,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(VelvetThemePreset.entries, key = { it.id }) { preset ->
                        ThemeSwatchCard(
                            preset = preset,
                            selected = session.themePreset == preset,
                            onClick = { scope.launch { preferencesStore.setTheme(preset) } },
                        )
                    }
                }
            }
        }

        item(key = "ui_toggles") {
            LinearSectionGroup(title = "Interface") {
                ToggleRow(
                    title = "Scanlines analógicas sutis",
                    subtitle = "Textura industrial sutil de fita no topo das telas.",
                    checked = session.enableScanlines,
                    onCheckedChange = { scope.launch { preferencesStore.updateAppearance(enableScanlines = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Animação completa na Splash Screen",
                    subtitle = "Desative para abertura ultrarrápida ao iniciar o app.",
                    checked = session.fullSplashAnimation,
                    onCheckedChange = { scope.launch { preferencesStore.updateAppearance(fullSplashAnimation = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Exibir notas (★) nos pôsteres",
                    subtitle = "Mostra a avaliação abaixo dos títulos no catálogo.",
                    checked = session.showPosterRatings,
                    onCheckedChange = { scope.launch { preferencesStore.updateAppearance(showPosterRatings = it) } },
                )
            }
        }
    }
}

@Composable
private fun StorageSettingsSubscreen(
    session: VelvetSessionState,
    storageStats: StorageStats?,
    preferencesStore: PreferencesStore,
    downloadRepository: DownloadRepository,
    onRefreshStats: () -> Unit,
    isWideLayout: Boolean,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    var cacheClearedNote by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (storageStats != null) {
            item(key = "bar") {
                StorageSummaryCard(stats = storageStats)
            }
        }

        item(key = "download_prefs") {
            LinearSectionGroup(title = "Downloads offline") {
                ChipSelectorRow(
                    title = "Qualidade dos downloads",
                    options = listOf(0 to "Original", 8 to "8 Mbps", 4 to "4 Mbps"),
                    selected = session.downloadQualityMbps,
                    onSelect = { scope.launch { preferencesStore.updateDownloadAndSystem(downloadQualityMbps = it) } },
                )
                LinearHairlineDivider()
                ToggleRow(
                    title = "Baixar apenas no Wi-Fi",
                    subtitle = "Evita consumo de dados móveis ao salvar filmes e episódios.",
                    checked = session.downloadWifiOnly,
                    onCheckedChange = { scope.launch { preferencesStore.updateDownloadAndSystem(downloadWifiOnly = it) } },
                )
            }
        }

        item(key = "cache") {
            LinearSectionGroup(title = "Cache") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cache de imagens e APKs", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(
                            text = cacheClearedNote ?: "Em uso: ${formatBytes(storageStats?.appCacheBytes ?: 0L)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }
                    VelvetGlassButton(
                        text = "Limpar",
                        icon = Icons.Rounded.DeleteSweep,
                        onClick = {
                            scope.launch {
                                val freed = downloadRepository.clearCaches()
                                cacheClearedNote = "Liberado: ${formatBytes(freed)}"
                                onRefreshStats()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IntegrationsSubscreen(
    session: VelvetSessionState,
    onDisconnectJellyseerr: () -> Unit,
    isWideLayout: Boolean,
) {
    val palette = VelvetColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "jellyseerr") {
            LinearSectionGroup(title = "Jellyseerr") {
                InfoKeyValueRow(
                    key = "Status",
                    value = if (session.isJellyseerrConfigured) "Conectado" else "Não configurado",
                    valueColor = if (session.isJellyseerrConfigured) palette.badgeSuccess else palette.textMuted,
                )
                if (session.isJellyseerrConfigured) {
                    LinearHairlineDivider()
                    InfoKeyValueRow("Endereço", session.jellyseerrUrl)
                    if (session.jellyseerrUsername.isNotBlank()) {
                        LinearHairlineDivider()
                        InfoKeyValueRow("Conta", session.jellyseerrUsername)
                    }
                    LinearHairlineDivider()
                    Box(modifier = Modifier.padding(14.dp)) {
                        VelvetGlassButton(
                            text = "Desconectar Jellyseerr",
                            icon = Icons.Rounded.LinkOff,
                            onClick = onDisconnectJellyseerr,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    LinearHairlineDivider()
                    Text(
                        text = "Acesse a aba Pedidos para conectar sua instância Jellyseerr via conta Jellyfin, login local ou API Key.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatesSystemSubscreen(
    session: VelvetSessionState,
    preferencesStore: PreferencesStore,
    availableUpdate: AppUpdateInfo?,
    isDownloadingUpdate: Boolean,
    updateProgress: Float,
    onCheckForUpdates: suspend () -> String,
    onInstallUpdate: () -> Unit,
    isWideLayout: Boolean,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var checkMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (isWideLayout) 36.dp else 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "updates") {
            LinearSectionGroup(title = "Atualizações") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VelvetWordmark(emblemSize = 24.dp, fontSize = 15.sp)
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                    )
                }
                LinearHairlineDivider()
                ToggleRow(
                    title = "Verificar atualizações ao iniciar",
                    subtitle = "Exibe aviso discreto sempre que um novo APK for publicado.",
                    checked = session.autoCheckUpdates,
                    onCheckedChange = { scope.launch { preferencesStore.updateDownloadAndSystem(autoCheckUpdates = it) } },
                )
                LinearHairlineDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (availableUpdate != null) {
                        Text(
                            text = "Nova versão v${availableUpdate.latestVersion} disponível",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
                        )
                        Text(
                            text = "Instala direto por cima mantendo login, temas e downloads.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        VelvetPrimaryButton(
                            text = if (isDownloadingUpdate) "Baixando ${(updateProgress * 100).toInt()}%" else "Atualizar para v${availableUpdate.latestVersion}",
                            icon = Icons.Rounded.ArrowUpward,
                            enabled = !isDownloadingUpdate,
                            onClick = onInstallUpdate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = checkMessage ?: "Instalado na última versão verificada.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                modifier = Modifier.weight(1f),
                            )
                            if (isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.textSecondary)
                            } else {
                                VelvetGlassButton(
                                    text = "Verificar",
                                    icon = Icons.Rounded.Refresh,
                                    onClick = {
                                        scope.launch {
                                            isChecking = true
                                            checkMessage = onCheckForUpdates()
                                            isChecking = false
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorizeQuickConnectDialog(
    jellyfinRepository: JellyfinRepository,
    onDismiss: () -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.9f)
                .clickable(enabled = false) {},
            strong = true,
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Autorizar Quick Connect", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = palette.textSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onDismiss),
                    )
                }
                Text(
                    text = "Digite o código de 6 dígitos exibido na sua TV ou navegador para autorizar o login instantaneamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                VelvetTextField(
                    value = code,
                    onValueChange = { if (it.length <= 8) code = it },
                    label = "Código Quick Connect",
                    placeholder = "Ex: 482910",
                    leadingIcon = Icons.Rounded.QrCode2,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                feedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isError) palette.badgeError else palette.badgeSuccess,
                    )
                }
                VelvetPrimaryButton(
                    text = if (isSubmitting) "Autorizando..." else "Autorizar dispositivo",
                    enabled = !isSubmitting && code.filter { it.isDigit() }.length >= 6,
                    onClick = {
                        scope.launch {
                            isSubmitting = true
                            feedback = null
                            jellyfinRepository.authorizeQuickConnect(code)
                                .onSuccess {
                                    isError = false
                                    feedback = "Dispositivo autorizado com sucesso."
                                }
                                .onFailure {
                                    isError = true
                                    feedback = it.message ?: "Código inválido ou expirado"
                                }
                            isSubmitting = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StorageSummaryCard(stats: StorageStats) {
    val palette = VelvetColors.current
    val usedGb = stats.usedDeviceBytes / (1024.0 * 1024.0 * 1024.0)
    val totalGb = stats.totalDeviceBytes / (1024.0 * 1024.0 * 1024.0)
    val appPct = stats.appFraction * 100f
    val otherPct = stats.otherUsedFraction * 100f

    LinearSectionGroup(title = "Armazenamento") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Dispositivo", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(
                    text = String.format("%.1f GB / %.1f GB", usedGb, totalGb),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                )
            }

            // Segmented industrial storage bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                if (stats.appFraction > 0.002f) {
                    Box(
                        modifier = Modifier
                            .weight(stats.appFraction.coerceAtLeast(0.01f))
                            .height(6.dp)
                            .background(palette.accent),
                    )
                }
                if (stats.otherUsedFraction > 0.002f) {
                    Box(
                        modifier = Modifier
                            .weight(stats.otherUsedFraction.coerceAtLeast(0.01f))
                            .height(6.dp)
                            .background(Color(0xFF525258)),
                    )
                }
                val free = (1f - stats.appFraction - stats.otherUsedFraction).coerceAtLeast(0.001f)
                Spacer(modifier = Modifier.weight(free))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                    Text(
                        text = "Velvet ${formatBytes(stats.appTotalBytes)} (${String.format("%.1f%%", appPct)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF525258)))
                    Text(
                        text = "Outros ${String.format("%.1f%%", otherPct)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoKeyValueRow(
    key: String,
    value: String,
    valueColor: Color? = null,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = key, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor ?: palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlightSubtitle: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(19.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (highlightSubtitle) palette.accent else palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = Color(0xFF1A1A1D),
            ),
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF121215))
                .border(0.5.dp, palette.glassBorder, RoundedCornerShape(4.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clickable(enabled = canDecrease, onClick = onDecrease)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Diminuir",
                    tint = if (canDecrease) palette.textPrimary else palette.textMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            Box(
                modifier = Modifier
                    .clickable(enabled = canIncrease, onClick = onIncrease)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Aumentar",
                    tint = if (canIncrease) palette.textPrimary else palette.textMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun <T> ChipSelectorRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val palette = VelvetColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(options, key = { it.second }) { (value, label) ->
                VelvetGlassChip(
                    label = label,
                    selected = value == selected,
                    onClick = { onSelect(value) },
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    preset: VelvetThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .width(156.dp)
            .clip(shape)
            .background(Color(0xFF09090B))
            .border(
                width = if (selected) 1.25.dp else 0.5.dp,
                color = if (selected) preset.accent else Color(0xFFECEAE4).copy(alpha = 0.12f),
                shape = shape,
            )
            .focusable()
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(0.5.dp, Color(0xFFECEAE4).copy(alpha = 0.28f), CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(preset.accent),
                    )
                }
                if (selected) {
                    Icon(Icons.Rounded.Check, null, tint = preset.accent, modifier = Modifier.size(15.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFECEAE4),
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF71717A),
                maxLines = 1,
            )
        }
    }
}
