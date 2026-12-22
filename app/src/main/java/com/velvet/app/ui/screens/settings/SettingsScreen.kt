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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.velvet.app.BuildConfig
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.data.repository.JellyseerrRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.theme.VelvetColors
import com.velvet.app.ui.theme.VelvetThemePreset
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferencesStore: PreferencesStore,
    jellyfinRepository: JellyfinRepository,
    jellyseerrRepository: JellyseerrRepository,
    isWideLayout: Boolean,
    onLoggedOut: () -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val session by preferencesStore.sessionFlow.collectAsState(initial = VelvetSessionState())
    val savedAccounts by jellyfinRepository.savedAccountsFlow.collectAsState(initial = emptyList())

    AmbientOledBackdrop(topGlowIntensity = 0.28f) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = if (isWideLayout) 36.dp else 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Ajustes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Personalize temas OLED, reprodução, downloads e integrações.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            // Multi-Theme OLED Studio
            item(key = "themes") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accentSoft, modifier = Modifier.size(20.dp))
                        Text("Temas OLED + Glassmorphism", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(VelvetThemePreset.entries, key = { it.id }) { preset ->
                            val selected = session.themePreset == preset
                            ThemePreviewCard(
                                preset = preset,
                                selected = selected,
                                onClick = { scope.launch { preferencesStore.setTheme(preset) } },
                            )
                        }
                    }
                }
            }

            // Playback & Download Preferences
            item(key = "playback") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Player & Downloads", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Preferir Direct Play", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    "Reproduz sem transcodificar quando suportado (fallback HLS automático).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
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
                                colors = SwitchDefaults.colors(checkedThumbColor = palette.accent, checkedTrackColor = palette.accentGlow),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Bitrate máximo de streaming (HLS)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(40, 20, 10, 5)) { mbps ->
                                    VelvetGlassChip(
                                        label = if (mbps == 40) "Máximo (40 Mbps)" else "$mbps Mbps",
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

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Qualidade dos downloads offline", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(0, 8, 4)) { mbps ->
                                    VelvetGlassChip(
                                        label = if (mbps == 0) "Original" else "$mbps Mbps (MP4)",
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
            }

            // Jellyseerr Integration Card
            item(key = "jellyseerr") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = palette.accentSoft, modifier = Modifier.size(20.dp))
                            Text("Jellyseerr", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        }
                        if (session.isJellyseerrConfigured) {
                            Text(
                                text = "Conectado em ${session.jellyseerrUrl}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.badgeSuccess,
                            )
                            if (session.jellyseerrUsername.isNotBlank()) {
                                Text(
                                    text = "Conta: ${session.jellyseerrUsername}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                            VelvetGlassButton(
                                text = "Desconectar Jellyseerr",
                                icon = Icons.Rounded.LinkOff,
                                onClick = { scope.launch { jellyseerrRepository.disconnect() } },
                            )
                        } else {
                            Text(
                                text = "Ainda não configurado. Abra a aba Pedidos para conectar seu servidor Jellyseerr.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            // Server & Accounts Card
            item(key = "account") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Servidor Jellyfin", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            text = "${session.username} @ ${session.serverName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accentSoft,
                        )
                        Text(
                            text = session.serverUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )

                        if (savedAccounts.size > 1) {
                            Text("Trocar conta rapidamente", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                            savedAccounts.forEach { acc ->
                                val isCurrent = acc.serverUrl == session.serverUrl && acc.userId == session.userId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isCurrent) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                                        .clickable(enabled = !isCurrent) {
                                            scope.launch { jellyfinRepository.switchAccount(acc) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("${acc.username} • ${acc.serverName}", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        Text(acc.serverUrl, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    if (isCurrent) {
                                        Icon(Icons.Rounded.Check, null, tint = palette.accentSoft, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        VelvetGlassButton(
                            text = "Sair da conta",
                            icon = Icons.AutoMirrored.Rounded.Logout,
                            onClick = {
                                scope.launch {
                                    jellyfinRepository.logout()
                                    onLoggedOut()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // About Velvet
            item(key = "about") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VelvetWordmark(emblemSize = 30.dp)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    preset: VelvetThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .width(172.dp)
            .clip(shape)
            .background(Color.Black)
            .background(
                Brush.linearGradient(
                    listOf(preset.accentGlow.copy(alpha = 0.48f), Color.Black),
                ),
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) preset.accent else Color.White.copy(alpha = 0.16f),
                shape = shape,
            )
            .focusable()
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preset.accent),
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preset.accentSoft),
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(preset.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = preset.onAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = preset.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFA1A1AA),
                maxLines = 2,
            )
        }
    }
}
