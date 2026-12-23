package com.velvet.app.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.PosterGridSkeleton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetPosterCard
import com.velvet.app.ui.theme.VelvetColors

private enum class LibrarySort(val label: String, val sortBy: String, val order: String) {
    RECENT("Recentes", "DateCreated,SortName", "Descending"),
    TITLE("A – Z", "SortName", "Ascending"),
    RATING("Melhor Nota", "CommunityRating,SortName", "Descending"),
    YEAR("Lançamento", "ProductionYear,SortName", "Descending"),
}

@Composable
fun LibraryScreen(
    jellyfinRepository: JellyfinRepository,
    isWideLayout: Boolean,
    onOpenDetail: (String) -> Unit,
) {
    val palette = VelvetColors.current
    val session by jellyfinRepository.sessionFlow.collectAsState(initial = null)
    val serverUrl = session?.serverUrl.orEmpty()

    val libraries by jellyfinRepository.cachedLibraries.collectAsState()
    var selectedLibraryId by remember { mutableStateOf<String?>(null) }
    var selectedSort by remember { mutableStateOf(LibrarySort.RECENT) }
    var items by remember {
        mutableStateOf(
            jellyfinRepository.getCachedLibraryItems(
                parentId = null,
                includeItemTypes = "Movie,Series",
                sortBy = LibrarySort.RECENT.sortBy,
                sortOrder = LibrarySort.RECENT.order,
            ).orEmpty(),
        )
    }
    var isLoading by remember { mutableStateOf(items.isEmpty()) }

    LaunchedEffect(serverUrl) {
        if (serverUrl.isNotBlank() && jellyfinRepository.cachedLibraries.value.isEmpty()) {
            jellyfinRepository.getLibraries()
        }
    }

    LaunchedEffect(serverUrl, selectedLibraryId, selectedSort) {
        if (serverUrl.isNotBlank()) {
            val cached = jellyfinRepository.getCachedLibraryItems(
                parentId = selectedLibraryId,
                includeItemTypes = "Movie,Series",
                sortBy = selectedSort.sortBy,
                sortOrder = selectedSort.order,
            )
            if (cached != null) {
                items = cached
                isLoading = false
            } else {
                isLoading = true
                jellyfinRepository.getLibraryItems(
                    parentId = selectedLibraryId,
                    includeItemTypes = "Movie,Series",
                    sortBy = selectedSort.sortBy,
                    sortOrder = selectedSort.order,
                    limit = 80,
                ).onSuccess { items = it }
                isLoading = false
            }
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.06f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Catálogo",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp),
            )

            // Libraries filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    VelvetGlassChip(
                        label = "Tudo",
                        selected = selectedLibraryId == null,
                        onClick = { selectedLibraryId = null },
                    )
                }
                items(libraries, key = { it.id }) { lib ->
                    VelvetGlassChip(
                        label = lib.name,
                        selected = selectedLibraryId == lib.id,
                        onClick = { selectedLibraryId = lib.id },
                    )
                }
            }

            // Sort chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibrarySort.entries) { sort ->
                    VelvetGlassChip(
                        label = sort.label,
                        selected = selectedSort == sort,
                        onClick = { selectedSort = sort },
                    )
                }
            }

            if (isLoading) {
                PosterGridSkeleton(columns = if (isWideLayout) 5 else 3, rows = 4)
            } else if (items.isEmpty()) {
                Text(
                    text = "Nenhum título encontrado nesta biblioteca.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(18.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isWideLayout) 150.dp else 112.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = if (isWideLayout) 32.dp else 112.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        VelvetPosterCard(
                            title = item.name,
                            subtitle = item.productionYear?.toString(),
                            imageUrl = JellyfinUrlBuilder.posterImage(serverUrl, item),
                            rating = item.communityRating,
                            isWatched = item.userData?.played == true,
                            progressFraction = item.playbackProgressFraction.takeIf { it > 0.02f && item.userData?.played != true },
                            width = null,
                            onClick = { onOpenDetail(item.id) },
                        )
                    }
                }
            }
        }
    }
}
