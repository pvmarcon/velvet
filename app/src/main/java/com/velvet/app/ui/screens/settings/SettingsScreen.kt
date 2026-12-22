package com.velvet.app.ui.screens.settings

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velvet.app.BuildConfig
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.data.repository.JellyseerrRepository
import com.velvet.app.data.update.AppUpdateInfo
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.LinearHairlineDivider
import com.velvet.app.ui.components.LinearSectionGroup
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.theme.VelvetColors
import com.velvet.app.ui.theme.VelvetThemePreset
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferencesStore: PreferencesStore,
    jellyfinRepository: JellyfinRepository,
    jellyseerrRepository: JellyseerrRepository,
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

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateCheckNote by remember { mutableStateOf<String?>(null) }

    AmbientOledBackdrop(topGlowIntensity = 0.07f) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = if (isWideLayout) 36.dp else 104.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item(key = "header") {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                )
            }

            // Linear-style Theme Selector
            item(key = "themes") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "APARÊNCIA",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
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

            // Grouped Playback & Downloads
            item(key = "playback") {
                LinearSectionGroup(title = "Reprodução & Downloads") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Preferir Direct Play", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                "Fallback automático para áudio AAC via HLS se o codec não for suportado.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = session.preferDirectPlay,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    preferencesStore.updatePlaybackPreferences(
                                        preferDirectPlay = enabled,
                                        maxBitrateMbps = session.maxBitrateMbps,
                                        downloadQualityMbps = session.downloadQualityMbps,
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }

                    LinearHairlineDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Bitrate máximo (HLS)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(40, 20, 10, 5)) { mbps ->
                                VelvetGlassChip(
                                    label = if (mbps == 40) "Máximo" else "$mbps Mbps",
                                    selected = session.maxBitrateMbps == mbps,
                                    onClick = {
                                        scope.launch {
                                            preferencesStore.updatePlaybackPreferences(
                                                preferDirectPlay = session.preferDirectPlay,
                                                maxBitrateMbps = mbps,
                                                downloadQualityMbps = session.downloadQualityMbps,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    LinearHairlineDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Qualidade dos downloads offline", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0, 8, 4)) { mbps ->
                                VelvetGlassChip(
                                    label = if (mbps == 0) "Original" else "$mbps Mbps",
                                    selected = session.downloadQualityMbps == mbps,
                                    onClick = {
                                        scope.launch {
                                            preferencesStore.updatePlaybackPreferences(
                                                preferDirectPlay = session.preferDirectPlay,
                                                maxBitrateMbps = session.maxBitrateMbps,
                                                downloadQualityMbps = mbps,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Grouped Jellyseerr Integration
            item(key = "jellyseerr") {
                LinearSectionGroup(title = "Integrações") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Jellyseerr", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                text = if (session.isJellyseerrConfigured) "Conectado" else "Não configurado",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (session.isJellyseerrConfigured) palette.badgeSuccess else palette.textMuted,
                            )
                        }
                        if (session.isJellyseerrConfigured) {
                            Text(
                                text = listOfNotNull(
                                    session.jellyseerrUrl,
                                    session.jellyseerrUsername.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                            VelvetGlassButton(
                                text = "Desconectar",
                                icon = Icons.Rounded.LinkOff,
                                onClick = { scope.launch { jellyseerrRepository.disconnect() } },
                            )
                        } else {
                            Text(
                                text = "Configure na aba Pedidos para solicitar filmes e séries.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            }

            // Grouped Jellyfin Account & Saved Servers
            item(key = "account") {
                LinearSectionGroup(title = "Servidor & Conta") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${session.username} · ${session.serverName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = session.serverUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                        )
                    }

                    if (savedAccounts.size > 1) {
                        LinearHairlineDivider()
                        savedAccounts.forEachIndexed { index, acc ->
                            val isCurrent = acc.serverUrl == session.serverUrl && acc.userId == session.userId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isCurrent) {
                                        scope.launch { jellyfinRepository.switchAccount(acc) }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("${acc.username} · ${acc.serverName}", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text(acc.serverUrl, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                                if (isCurrent) {
                                    Icon(Icons.Rounded.Check, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (index < savedAccounts.lastIndex) LinearHairlineDivider()
                        }
                    }

                    LinearHairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    jellyfinRepository.logout()
                                    onLoggedOut()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = palette.badgeError,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Sair da conta",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.badgeError,
                        )
                    }
                }
            }

            // Updates & About Section
            item(key = "updates") {
                LinearSectionGroup(title = "Atualizações & Sobre") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VelvetWordmark(emblemSize = 24.dp, fontSize = 16.sp)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                        )
                    }

                    LinearHairlineDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (availableUpdate != null) {
                            Text(
                                text = "Nova versão v${availableUpdate.latestVersion} disponível",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accentSoft,
                            )
                            Text(
                                text = "Atualize por cima mantendo seu login, temas e downloads.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                            )
                            VelvetPrimaryButton(
                                text = if (isDownloadingUpdate) {
                                    "Baixando ${(updateProgress * 100).toInt()}%..."
                                } else {
                                    "Atualizar para v${availableUpdate.latestVersion}"
                                },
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Atualizações automáticas", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Text(
                                        text = updateCheckNote ?: "Verifica automaticamente novos APKs no GitHub Releases.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted,
                                    )
                                }
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.textSecondary,
                                    )
                                } else {
                                    VelvetGlassButton(
                                        text = "Verificar",
                                        icon = Icons.Rounded.Refresh,
                                        onClick = {
                                            scope.launch {
                                                isCheckingUpdate = true
                                                updateCheckNote = onCheckForUpdates()
                                                isCheckingUpdate = false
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
}

@Composable
private fun ThemeSwatchCard(
    preset: VelvetThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .width(156.dp)
            .clip(shape)
            .background(Color(0xFF0A0A0D))
            .border(
                width = if (selected) 1.25.dp else 0.5.dp,
                color = if (selected) Color.White.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.10f),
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
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(preset.accent),
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFFF5F5F7),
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
