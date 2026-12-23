package com.velvet.app.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.repository.HomeFeedData
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.ContinueWatchingCard
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.HomeSkeleton
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPosterCard
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    jellyfinRepository: JellyfinRepository,
    isWideLayout: Boolean,
    onOpenDetail: (String) -> Unit,
    onPlayItem: (String) -> Unit,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val session by jellyfinRepository.sessionFlow.collectAsState(initial = null)
    val serverUrl = session?.serverUrl.orEmpty()

    val cachedFeed by jellyfinRepository.cachedHomeFeed.collectAsState()
    val feed = cachedFeed
    var isLoading by remember { mutableStateOf(feed == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var heroIndex by remember { mutableIntStateOf(0) }
    var loadJob by remember { mutableStateOf<Job?>(null) }

    fun load(force: Boolean = false) {
        if (!force && loadJob?.isActive == true) return
        loadJob?.cancel()
        loadJob = scope.launch {
            isLoading = true
            errorMessage = null
            try {
                jellyfinRepository.loadHomeFeed()
                    .onSuccess {
                        heroIndex = 0
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        errorMessage = err.message ?: "Erro ao carregar catálogo"
                    }
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(serverUrl, feed == null) {
        if (serverUrl.isNotBlank() && feed == null && errorMessage == null) {
            load()
        } else if (feed != null) {
            isLoading = false
        }
    }

    val heroList = feed?.heroItems.orEmpty()
    LaunchedEffect(heroList.size) {
        if (heroList.size > 1) {
            while (true) {
                delay(8000)
                heroIndex = (heroIndex + 1) % heroList.size
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (isWideLayout) 36.dp else 96.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            val data = feed
            if (data != null) {
                // Full-bleed Apple TV style edge-to-edge Hero Showcase
                if (data.heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        AppleTvHeroShowcase(
                            items = data.heroItems,
                            selectedIndex = heroIndex.coerceIn(0, data.heroItems.lastIndex),
                            serverUrl = serverUrl,
                            isWide = isWideLayout,
                            onSelectIndex = { heroIndex = it },
                            onRefresh = { load(force = true) },
                            onPlay = { item ->
                                if (item.type == "Series") onOpenDetail(item.id) else onPlayItem(item.id)
                            },
                            onDetail = { item -> onOpenDetail(item.id) },
                        )
                    }
                }

                if (data.continueWatching.isNotEmpty()) {
                    item(key = "continue") {
                        SectionHeader(title = "Continuar Assistindo")
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(data.continueWatching, key = { "resume_${it.id}" }) { item ->
                                ContinueWatchingCard(
                                    title = if (item.type == "Episode") item.seriesName ?: item.name else item.name,
                                    subtitle = if (item.type == "Episode") "${item.episodeCode.orEmpty()} · ${item.name}" else item.productionYear?.toString(),
                                    imageUrl = JellyfinUrlBuilder.backdropImage(serverUrl, item, 720),
                                    progressFraction = item.playbackProgressFraction,
                                    remainingLabel = item.remainingMinutesLabel,
                                    onClick = { onPlayItem(item.id) },
                                    width = if (isWideLayout) 276.dp else 246.dp,
                                )
                            }
                        }
                    }
                }

                if (data.nextUp.isNotEmpty()) {
                    item(key = "next_up") {
                        SectionHeader(title = "Próximos Episódios")
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(data.nextUp, key = { "next_${it.id}" }) { ep ->
                                ContinueWatchingCard(
                                    title = ep.seriesName ?: ep.name,
                                    subtitle = "${ep.episodeCode.orEmpty()} · ${ep.name}",
                                    imageUrl = JellyfinUrlBuilder.backdropImage(serverUrl, ep, 720),
                                    progressFraction = ep.playbackProgressFraction.takeIf { it > 0.01f } ?: 0.02f,
                                    remainingLabel = ep.runtimeMinutes?.let { "${it}m" },
                                    onClick = { onPlayItem(ep.id) },
                                    width = if (isWideLayout) 268.dp else 236.dp,
                                )
                            }
                        }
                    }
                }

                data.shelves.forEach { shelf ->
                    item(key = "shelf_${shelf.libraryId}") {
                        SectionHeader(title = shelf.title)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(shelf.items, key = { "${shelf.libraryId}_${it.id}" }) { item ->
                                VelvetPosterCard(
                                    title = item.name,
                                    subtitle = item.productionYear?.toString(),
                                    imageUrl = JellyfinUrlBuilder.posterImage(serverUrl, item),
                                    rating = item.communityRating,
                                    isWatched = item.userData?.played == true,
                                    progressFraction = item.playbackProgressFraction.takeIf { it > 0.02f && item.userData?.played != true },
                                    width = if (isWideLayout) 146.dp else 128.dp,
                                    onClick = { onOpenDetail(item.id) },
                                )
                            }
                        }
                    }
                }
            } else if (errorMessage != null) {
                item(key = "error") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 24.dp),
                    ) {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Sem conexão com o Jellyfin",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                )
                                VelvetPrimaryButton(
                                    text = "Tentar novamente",
                                    icon = Icons.Rounded.Refresh,
                                    onClick = { load(force = true) },
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "skeleton") {
                    HomeSkeleton(isWide = isWideLayout)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val palette = VelvetColors.current
    Row(
        modifier = Modifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "╪",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent,
        )
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
        )
    }
}

@Composable
private fun AppleTvHeroShowcase(
    items: List<BaseItemDto>,
    selectedIndex: Int,
    serverUrl: String,
    isWide: Boolean,
    onSelectIndex: (Int) -> Unit,
    onRefresh: () -> Unit,
    onPlay: (BaseItemDto) -> Unit,
    onDetail: (BaseItemDto) -> Unit,
) {
    val palette = VelvetColors.current
    val currentItem = items[selectedIndex]

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isWide) 430.dp else 480.dp),
    ) {
        AnimatedContent(
            targetState = currentItem,
            transitionSpec = { fadeIn(tween(550)) togetherWith fadeOut(tween(420)) },
            label = "heroBackdrop",
        ) { item ->
            Box(modifier = Modifier.fillMaxSize()) {
                val img = JellyfinUrlBuilder.backdropImage(serverUrl, item, 1440)
                    ?: JellyfinUrlBuilder.posterImage(serverUrl, item, 900)
                if (img != null) {
                    AsyncImage(
                        model = img,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Multi-stop OLED fade to #000000
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.28f to Color.Black.copy(alpha = 0.08f),
                                    0.62f to Color.Black.copy(alpha = 0.58f),
                                    0.88f to Color.Black.copy(alpha = 0.94f),
                                    1.0f to Color.Black,
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val meta = remember(item) {
                        buildList {
                            item.productionYear?.let { add(it.toString()) }
                            item.genres.firstOrNull()?.let { add(it) }
                            item.runtimeMinutes?.let { add("${it} min") }
                            item.communityRating?.takeIf { it > 0 }?.let { add("★ ${String.format("%.1f", it)}") }
                        }.joinToString(" · ")
                    }

                    Text(
                        text = item.name,
                        style = if (isWide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }

                    if (!item.overview.isNullOrBlank()) {
                        Text(
                            text = item.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VelvetPrimaryButton(
                            text = if (item.type == "Series") "Ver Série" else "Reproduzir",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onPlay(item) },
                        )
                        VelvetGlassButton(
                            text = "Detalhes",
                            icon = Icons.Rounded.Add,
                            onClick = { onDetail(item) },
                        )
                    }

                    if (items.size > 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            items.indices.forEach { idx ->
                                val active = idx == selectedIndex
                                Box(
                                    modifier = Modifier
                                        .height(2.5.dp)
                                        .width(if (active) 22.dp else 8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.25f))
                                        .clickable { onSelectIndex(idx) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Minimal translucent top header floating cleanly over the bleed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!isWide) {
                VelvetWordmark(emblemSize = 24.dp)
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }
            VelvetGlassIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Atualizar",
                onClick = onRefresh,
                size = 36.dp,
            )
        }
    }
}
