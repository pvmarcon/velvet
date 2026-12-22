package com.velvet.app.ui.screens.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.velvet.app.data.local.DownloadEntity
import com.velvet.app.data.local.DownloadStatus
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(
    downloadRepository: DownloadRepository,
    isWideLayout: Boolean,
    onPlayOffline: (String) -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val downloads by downloadRepository.allDownloadsFlow.collectAsState(initial = emptyList())
    val totalBytes = downloads
        .filter { it.downloadStatus == DownloadStatus.COMPLETED }
        .sumOf { it.downloadedBytes.coerceAtLeast(it.totalBytes) }

    AmbientOledBackdrop(topGlowIntensity = 0.2f) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Downloads Offline",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Assista seus filmes e episódios mesmo sem internet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                    )
                }
            }

            item(key = "storage_summary") {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    strong = true,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(26.dp),
                            )
                            Column {
                                Text(
                                    text = "${downloads.count { it.downloadStatus == DownloadStatus.COMPLETED }} itens prontos offline",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Espaço utilizado: ${formatBytes(totalBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            if (downloads.isEmpty()) {
                item(key = "empty") {
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Nenhum download ainda",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = "Abra qualquer filme ou episódio e toque no ícone de download para salvar no dispositivo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            } else {
                items(downloads, key = { it.itemId }) { dl ->
                    DownloadItemCard(
                        entity = dl,
                        onPlay = { onPlayOffline(dl.itemId) },
                        onRetry = { scope.launch { downloadRepository.retry(dl.itemId) } },
                        onDelete = { scope.launch { downloadRepository.cancelOrDelete(dl.itemId) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    entity: DownloadEntity,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = VelvetColors.current
    val status = entity.downloadStatus

    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .focusable()
            .clickable(enabled = status == DownloadStatus.COMPLETED, onClick = onPlay),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF121218))
                    .border(1.dp, palette.glassBorder.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
            ) {
                if (!entity.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = entity.posterUrl,
                        contentDescription = entity.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entity.subtitle.isNotBlank()) {
                    Text(
                        text = entity.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                    )
                }

                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        LinearProgressIndicator(
                            progress = { entity.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = palette.accent,
                            trackColor = Color.White.copy(alpha = 0.14f),
                        )
                        Text(
                            text = if (status == DownloadStatus.QUEUED) "Na fila..." else {
                                "${(entity.progress * 100).toInt()}% • ${formatBytes(entity.downloadedBytes)}" +
                                    if (entity.totalBytes > 0) " / ${formatBytes(entity.totalBytes)}" else ""
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentSoft,
                        )
                    }
                    DownloadStatus.COMPLETED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = palette.badgeSuccess,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Pronto • ${formatBytes(entity.downloadedBytes.coerceAtLeast(entity.totalBytes))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.badgeSuccess,
                            )
                        }
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        Text(
                            text = entity.errorMessage ?: "Falhou",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.badgeError,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (status == DownloadStatus.COMPLETED) {
                    VelvetGlassIconButton(
                        icon = Icons.Rounded.PlayArrow,
                        contentDescription = "Reproduzir offline",
                        active = true,
                        onClick = onPlay,
                        size = 38.dp,
                    )
                } else if (status == DownloadStatus.FAILED || status == DownloadStatus.CANCELLED) {
                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Tentar novamente",
                        onClick = onRetry,
                        size = 38.dp,
                    )
                }
                VelvetGlassIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remover",
                    onClick = onDelete,
                    size = 38.dp,
                )
            }
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) String.format("%.2f GB", mb / 1024.0) else String.format("%.1f MB", mb)
}
