package com.velvet.app.ui.screens.detail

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.velvet.app.data.local.DownloadStatus
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.DetailSkeleton
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.screens.player.ExternalPlayerLauncher
import com.velvet.app.ui.screens.player.ExternalPlayerTarget
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.launch

@Composable
fun DetailScreen(
    itemId: String,
    jellyfinRepository: JellyfinRepository,
    downloadRepository: DownloadRepository,
    isWideLayout: Boolean,
    onBack: () -> Unit,
    onPlayItem: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val session by jellyfinRepository.sessionFlow.collectAsState(initial = null)
    val serverUrl = session?.serverUrl.orEmpty()
    val downloadState by downloadRepository.observeDownload(itemId).collectAsState(initial = null)

    var item by remember { mutableStateOf<BaseItemDto?>(null) }
    var seasons by remember { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var selectedSeasonId by remember { mutableStateOf<String?>(null) }
    var episodes by remember { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var externalPlayerTargetItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            kotlinx.coroutines.delay(3000)
            statusMessage = null
        }
    }

    LaunchedEffect(itemId) {
        isLoading = true
        errorMessage = null
        jellyfinRepository.getItemDetail(itemId)
            .onSuccess { detail ->
                item = detail
                if (detail.type == "Series") {
                    jellyfinRepository.getSeasons(detail.id).onSuccess { loadedSeasons ->
                        seasons = loadedSeasons
                        selectedSeasonId = loadedSeasons.firstOrNull()?.id
                    }
                }
            }
            .onFailure {
                errorMessage = it.message ?: "Erro ao carregar detalhes"
            }
        isLoading = false
    }

    LaunchedEffect(item?.id, selectedSeasonId) {
        val current = item ?: return@LaunchedEffect
        if (current.type == "Series" && selectedSeasonId != null) {
            jellyfinRepository.getEpisodes(current.id, selectedSeasonId)
                .onSuccess { episodes = it }
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.05f) {
        if (isLoading && item == null) {
            Column(modifier = Modifier.statusBarsPadding()) {
                DetailSkeleton()
            }
        } else if (item == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassPanel {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = errorMessage ?: "Item não encontrado",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        VelvetGlassButton(text = "Voltar", onClick = onBack)
                    }
                }
            }
        } else {
            val media = item!!
            val isSeries = media.type == "Series"
            val isPlayed = media.userData?.played == true
            val isFavorite = media.userData?.isFavorite == true
            val hasResume = (media.userData?.playbackPositionTicks ?: 0L) > 0L && !isPlayed

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // Hero backdrop
                    item(key = "backdrop") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isWideLayout) 390.dp else 340.dp),
                        ) {
                            val backdrop = JellyfinUrlBuilder.backdropImage(serverUrl, media, 1440)
                                ?: JellyfinUrlBuilder.posterImage(serverUrl, media, 900)
                            if (backdrop != null) {
                                AsyncImage(
                                    model = backdrop,
                                    contentDescription = media.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.35f),
                                                Color.Black.copy(alpha = 0.25f),
                                                Color.Black.copy(alpha = 0.96f),
                                                Color.Black,
                                            ),
                                        ),
                                    ),
                            )

                            // Poster + Title Row at bottom
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                val poster = JellyfinUrlBuilder.posterImage(serverUrl, media, 420)
                                if (poster != null) {
                                    AsyncImage(
                                        model = poster,
                                        contentDescription = media.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(if (isWideLayout) 128.dp else 100.dp)
                                            .aspectRatio(0.67f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = media.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (media.communityRating != null && media.communityRating > 0) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = palette.badgeWarning,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = String.format("%.1f", media.communityRating),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.textPrimary,
                                                )
                                            }
                                        }
                                        media.productionYear?.let {
                                            Text("• $it", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                                        }
                                        media.runtimeMinutes?.let {
                                            Text("• ${it} min", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                                        }
                                        media.officialRating?.let {
                                            Text("• $it", style = MaterialTheme.typography.labelLarge, color = palette.accentSoft)
                                        }
                                    }
                                    if (media.genres.isNotEmpty()) {
                                        Text(
                                            text = media.genres.take(4).joinToString(" • "),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Buttons Row
                    item(key = "actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val playTargetId = if (isSeries) {
                                episodes.firstOrNull { it.userData?.played != true }?.id ?: episodes.firstOrNull()?.id
                            } else {
                                media.id
                            }

                            VelvetPrimaryButton(
                                text = when {
                                    isSeries -> "Assistir Episódio"
                                    hasResume -> "Continuar"
                                    else -> "Assistir"
                                },
                                icon = Icons.Rounded.PlayArrow,
                                enabled = playTargetId != null,
                                onClick = { playTargetId?.let(onPlayItem) },
                                modifier = Modifier.weight(1f),
                            )

                            if (playTargetId != null) {
                                VelvetGlassIconButton(
                                    icon = Icons.Rounded.OpenInNew,
                                    contentDescription = "Abrir no VLC ou MX Player",
                                    onClick = { externalPlayerTargetItemId = playTargetId },
                                )
                            }

                            if (!isSeries) {
                                val dlStatus = downloadState?.downloadStatus
                                when (dlStatus) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        GlassPanel(
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                CircularProgressIndicator(
                                                    progress = { downloadState?.progress ?: 0f },
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = palette.accentSoft,
                                                )
                                                Text(
                                                    text = "${((downloadState?.progress ?: 0f) * 100).toInt()}%",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.textPrimary,
                                                )
                                            }
                                        }
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        VelvetGlassIconButton(
                                            icon = Icons.Rounded.DownloadDone,
                                            contentDescription = "Baixado offline",
                                            active = true,
                                            onClick = { onPlayItem(media.id) },
                                        )
                                    }
                                    else -> {
                                        VelvetGlassIconButton(
                                            icon = Icons.Rounded.Download,
                                            contentDescription = "Baixar offline",
                                            onClick = {
                                                scope.launch {
                                                    downloadRepository.startDownload(media)
                                                        .onSuccess { statusMessage = "Download iniciado: ${media.name}" }
                                                        .onFailure { statusMessage = it.message ?: "Erro ao iniciar download" }
                                                }
                                            },
                                        )
                                    }
                                }
                            }

                            VelvetGlassIconButton(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favoritar",
                                active = isFavorite,
                                onClick = {
                                    scope.launch {
                                        jellyfinRepository.toggleFavorite(media.id, isFavorite).onSuccess { updated ->
                                            item = media.copy(userData = updated)
                                        }
                                    }
                                },
                            )

                            VelvetGlassIconButton(
                                icon = if (isPlayed) Icons.Rounded.CheckCircle else Icons.Rounded.Check,
                                contentDescription = "Assistido",
                                active = isPlayed,
                                onClick = {
                                    scope.launch {
                                        jellyfinRepository.togglePlayed(media.id, isPlayed).onSuccess { updated ->
                                            item = media.copy(userData = updated)
                                        }
                                    }
                                },
                            )
                        }
                    }

                    // Overview
                    if (!media.overview.isNullOrBlank()) {
                        item(key = "overview") {
                            GlassPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (media.taglines.isNotEmpty()) {
                                        Text(
                                            text = "“${media.taglines.first()}”",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.accentSoft,
                                        )
                                    }
                                    Text(
                                        text = media.overview,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Seasons & Episodes
                    if (isSeries && seasons.isNotEmpty()) {
                        item(key = "seasons") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Temporadas",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(seasons, key = { it.id }) { season ->
                                        VelvetGlassChip(
                                            label = season.name,
                                            selected = selectedSeasonId == season.id,
                                            onClick = { selectedSeasonId = season.id },
                                        )
                                    }
                                }
                            }
                        }

                        items(episodes, key = { "ep_${it.id}" }) { ep ->
                            EpisodeRowCard(
                                episode = ep,
                                serverUrl = serverUrl,
                                onPlay = { onPlayItem(ep.id) },
                                onDownload = {
                                    scope.launch {
                                        downloadRepository.startDownload(ep)
                                            .onSuccess { statusMessage = "Download iniciado: ${ep.name}" }
                                            .onFailure { statusMessage = it.message ?: "Erro ao iniciar download" }
                                    }
                                },
                            )
                        }
                    }

                    // Technical Media Info
                    val primarySource = media.mediaSources.firstOrNull()
                    if (primarySource != null && primarySource.mediaStreams.isNotEmpty()) {
                        item(key = "specs") {
                            val video = primarySource.mediaStreams.firstOrNull { it.type == "Video" }
                            val audioCount = primarySource.mediaStreams.count { it.type == "Audio" }
                            val subCount = primarySource.mediaStreams.count { it.type == "Subtitle" }
                            GlassPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Especificações do Arquivo",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accentSoft,
                                    )
                                    val specs = listOfNotNull(
                                        video?.height?.let { "${it}p" },
                                        video?.codec?.uppercase(),
                                        video?.videoRange?.takeIf { it != "SDR" },
                                        primarySource.container?.uppercase(),
                                        "$audioCount áudio(s)",
                                        "$subCount legenda(s)",
                                    ).joinToString("  •  ")
                                    Text(
                                        text = specs,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    // Cast
                    val cast = media.people.take(16)
                    if (cast.isNotEmpty()) {
                        item(key = "cast") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Elenco & Equipe",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(cast, key = { "${it.id}_${it.name}" }) { person ->
                                        Column(
                                            modifier = Modifier.width(86.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            val img = JellyfinUrlBuilder.personImage(serverUrl, person)
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF14141A))
                                                    .border(1.dp, palette.glassBorder, CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (img != null) {
                                                    AsyncImage(
                                                        model = img,
                                                        contentDescription = person.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = palette.textMuted,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = person.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!person.role.isNullOrBlank()) {
                                                Text(
                                                    text = person.role,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Glass Back Button
                VelvetGlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar",
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(14.dp)
                        .align(Alignment.TopStart),
                )

                statusMessage?.let { msg ->
                    GlassPanel(
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(top = 14.dp, end = 14.dp, start = 70.dp)
                            .align(Alignment.TopEnd),
                        shape = RoundedCornerShape(999.dp),
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                externalPlayerTargetItemId?.let { targetItemId ->
                    val currentSession = session
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.72f))
                            .clickable { externalPlayerTargetItemId = null },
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
                                    text = "Abrir em player externo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Reprodução direta (DirectPlay) mantendo posição e legenda externa.",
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
                                        icon = Icons.Rounded.OpenInNew,
                                        onClick = {
                                            externalPlayerTargetItemId = null
                                            if (currentSession != null) {
                                                scope.launch {
                                                    ExternalPlayerLauncher.launchForItem(
                                                        context = context,
                                                        target = target,
                                                        itemId = targetItemId,
                                                        jellyfinRepository = jellyfinRepository,
                                                        downloadRepository = downloadRepository,
                                                        session = currentSession,
                                                    ).onFailure { err ->
                                                        statusMessage = err.message ?: "Não foi possível abrir o player externo"
                                                    }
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
    }
}

@Composable
private fun EpisodeRowCard(
    episode: BaseItemDto,
    serverUrl: String,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    val palette = VelvetColors.current
    GlassPanel(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .focusable()
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF121216)),
            ) {
                val thumb = JellyfinUrlBuilder.posterImage(serverUrl, episode, 400)
                if (thumb != null) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = episode.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "${episode.indexNumber?.let { "$it. " }.orEmpty()}${episode.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                episode.runtimeMinutes?.let { min ->
                    Text(
                        text = "${min} min${if (episode.userData?.played == true) " • Assistido" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentSoft,
                    )
                }
                if (!episode.overview.isNullOrBlank()) {
                    Text(
                        text = episode.overview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            VelvetGlassIconButton(
                icon = Icons.Rounded.Download,
                contentDescription = "Baixar episódio",
                onClick = onDownload,
                size = 38.dp,
            )
        }
    }
}
