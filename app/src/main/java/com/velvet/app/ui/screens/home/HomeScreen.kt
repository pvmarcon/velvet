package com.velvet.app.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.ContinueWatchingCard
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.HomeSkeleton
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPosterCard
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetWordmark
import com.velvet.app.ui.theme.VelvetColors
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

    var feed by remember { mutableStateOf<HomeFeedData?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var heroIndex by remember { mutableIntStateOf(0) }

    fun load() {
        scope.launch {
            isLoading = true
            errorMessage = null
            jellyfinRepository.loadHomeFeed()
                .onSuccess {
                    feed = it
                    heroIndex = 0
                }
                .onFailure {
                    errorMessage = it.message ?: "Erro ao carregar catálogo"
                }
            isLoading = false
        }
    }

    LaunchedEffect(serverUrl) {
        if (serverUrl.isNotBlank()) load()
    }

    // Gentle auto-rotation for Spotlight Hero
    val heroList = feed?.heroItems.orEmpty()
    LaunchedEffect(heroList.size) {
        if (heroList.size > 1) {
            while (true) {
                delay(7500)
                heroIndex = (heroIndex + 1) % heroList.size
            }
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.24f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (isWideLayout) 36.dp else 112.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Top bar
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isWideLayout) {
                        VelvetWordmark(emblemSize = 28.dp)
                    } else {
                        Column {
                            Text(
                                text = "Olá, ${session?.username.orEmpty().ifBlank { "Velvet" }}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = session?.serverName.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textSecondary,
                            )
                        }
                    }

                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar",
                        onClick = { load() },
                        size = 40.dp,
                    )
                }
            }

            if (isLoading && feed == null) {
                item(key = "skeleton") {
                    HomeSkeleton(isWide = isWideLayout)
                }
            } else if (errorMessage != null && feed == null) {
                item(key = "error") {
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Não foi possível sincronizar com o Jellyfin",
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
                                onClick = { load() },
                            )
                        }
                    }
                }
            } else {
                val data = feed!!

                if (data.heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        SpotlightHeroBanner(
                            items = data.heroItems,
                            selectedIndex = heroIndex.coerceIn(0, data.heroItems.lastIndex),
                            serverUrl = serverUrl,
                            isWide = isWideLayout,
                            onSelectIndex = { heroIndex = it },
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
                                    subtitle = if (item.type == "Episode") "${item.episodeCode.orEmpty()} • ${item.name}" else item.productionYear?.toString(),
                                    imageUrl = JellyfinUrlBuilder.backdropImage(serverUrl, item, 720),
                                    progressFraction = item.playbackProgressFraction,
                                    remainingLabel = item.remainingMinutesLabel,
                                    onClick = { onPlayItem(item.id) },
                                    width = if (isWideLayout) 280.dp else 248.dp,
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
                                    subtitle = "${ep.episodeCode.orEmpty()} • ${ep.name}",
                                    imageUrl = JellyfinUrlBuilder.backdropImage(serverUrl, ep, 720),
                                    progressFraction = ep.playbackProgressFraction.takeIf { it > 0.01f } ?: 0.02f,
                                    remainingLabel = ep.runtimeMinutes?.let { "${it} min" },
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
                            horizontalArrangement = Arrangement.spacedBy(13.dp),
                        ) {
                            items(shelf.items, key = { "${shelf.libraryId}_${it.id}" }) { item ->
                                VelvetPosterCard(
                                    title = item.name,
                                    subtitle = listOfNotNull(
                                        item.productionYear?.toString(),
                                        item.genres.firstOrNull(),
                                    ).joinToString(" • "),
                                    imageUrl = JellyfinUrlBuilder.posterImage(serverUrl, item),
                                    rating = item.communityRating,
                                    isWatched = item.userData?.played == true,
                                    progressFraction = item.playbackProgressFraction.takeIf { it > 0.02f && item.userData?.played != true },
                                    width = if (isWideLayout) 152.dp else 132.dp,
                                    onClick = { onOpenDetail(item.id) },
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
private fun SectionHeader(title: String) {
    val palette = VelvetColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = palette.textPrimary,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}

@Composable
private fun SpotlightHeroBanner(
    items: List<BaseItemDto>,
    selectedIndex: Int,
    serverUrl: String,
    isWide: Boolean,
    onSelectIndex: (Int) -> Unit,
    onPlay: (BaseItemDto) -> Unit,
    onDetail: (BaseItemDto) -> Unit,
) {
    val palette = VelvetColors.current
    val currentItem = items[selectedIndex]
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(if (isWide) 390.dp else 430.dp)
            .clip(shape)
            .background(Color(0xFF0A0A0F))
            .border(1.dp, palette.glassBorder.copy(alpha = 0.35f), shape),
    ) {
        AnimatedContent(
            targetState = currentItem,
            transitionSpec = { fadeIn(tween(520)) togetherWith fadeOut(tween(420)) },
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

                // OLED seamless fade
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.94f),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Metadata pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.communityRating != null && item.communityRating > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xAA000000))
                                    .border(0.8.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = palette.badgeWarning,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = String.format("%.1f", item.communityRating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                        item.productionYear?.let { year ->
                            HeroMetaPill(text = year.toString())
                        }
                        item.genres.firstOrNull()?.let { genre ->
                            HeroMetaPill(text = genre)
                        }
                    }

                    Text(
                        text = item.name,
                        style = if (isWide) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!item.overview.isNullOrBlank()) {
                        Text(
                            text = item.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VelvetPrimaryButton(
                            text = if (item.type == "Series") "Ver Série" else "Assistir",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { onPlay(item) },
                        )
                        VelvetGlassButton(
                            text = "Detalhes",
                            icon = Icons.Rounded.Info,
                            onClick = { onDetail(item) },
                        )
                    }
                }
            }
        }

        // Indicator dots top-right
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0x88000000))
                    .border(0.8.dp, palette.glassBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.indices.forEach { idx ->
                    val active = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) palette.accent else Color.White.copy(alpha = 0.35f))
                            .clickable { onSelectIndex(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetaPill(text: String) {
    val palette = VelvetColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0x99000000))
            .border(0.8.dp, palette.glassBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
        )
    }
}
