package com.velvet.app.ui.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.PosterGridSkeleton
import com.velvet.app.ui.components.VelvetPosterCard
import com.velvet.app.ui.components.VelvetTextField
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    jellyfinRepository: JellyfinRepository,
    isWideLayout: Boolean,
    onOpenDetail: (String) -> Unit,
    onPlayItem: (String) -> Unit,
    onSearchInJellyseerr: (String) -> Unit,
) {
    val palette = VelvetColors.current
    val session by jellyfinRepository.sessionFlow.collectAsState(initial = null)
    val serverUrl = session?.serverUrl.orEmpty()

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<BaseItemDto>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(320)
        jellyfinRepository.search(query)
            .onSuccess { results = it }
            .onFailure { results = emptyList() }
        isSearching = false
    }

    AmbientOledBackdrop(topGlowIntensity = 0.06f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Buscar",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                modifier = Modifier.padding(top = 12.dp, start = 2.dp),
            )

            VelvetTextField(
                value = query,
                onValueChange = { query = it },
                label = "Filmes, séries ou episódios",
                placeholder = "Digite para buscar no seu servidor...",
                leadingIcon = Icons.Rounded.Search,
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Limpar", tint = palette.textSecondary)
                        }
                    }
                } else {
                    null
                },
            )

            if (query.trim().length >= 2) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSearchInJellyseerr(query.trim()) },
                    shape = RoundedCornerShape(10.dp),
                    strong = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(20.dp),
                            )
                            Column {
                                Text(
                                    text = "Não encontrou no Jellyfin?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "Pedir \"$query\" direto no Jellyseerr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentSoft,
                                )
                            }
                        }
                        Text(
                            text = "Abrir →",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentSoft,
                        )
                    }
                }
            }

            if (isSearching) {
                PosterGridSkeleton(columns = if (isWideLayout) 5 else 3, rows = 3)
            } else if (query.trim().length < 2) {
                Text(
                    text = "Digite ao menos 2 letras para buscar na sua biblioteca Jellyfin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else if (results.isEmpty()) {
                Text(
                    text = "Nenhum resultado no servidor para \"$query\". Use o atalho acima para pedir no Jellyseerr.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isWideLayout) 150.dp else 112.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (isWideLayout) 32.dp else 112.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(results, key = { it.id }) { item ->
                        VelvetPosterCard(
                            title = item.name,
                            subtitle = when (item.type) {
                                "Episode" -> listOfNotNull(item.seriesName, item.episodeCode).joinToString(" • ")
                                else -> listOfNotNull(item.productionYear?.toString(), item.type).joinToString(" • ")
                            },
                            imageUrl = JellyfinUrlBuilder.posterImage(serverUrl, item),
                            rating = item.communityRating,
                            isWatched = item.userData?.played == true,
                            width = null,
                            onClick = {
                                if (item.type == "Episode") onPlayItem(item.id) else onOpenDetail(item.id)
                            },
                        )
                    }
                }
            }
        }
    }
}
