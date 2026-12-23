package com.velvet.app.ui.screens.jellyseerr

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.remote.jellyseerr.JellyseerrDownloadFormatter
import com.velvet.app.data.remote.jellyseerr.JellyseerrMediaDetail
import com.velvet.app.data.remote.jellyseerr.JellyseerrMediaItem
import com.velvet.app.data.remote.jellyseerr.JellyseerrRequestRecord
import com.velvet.app.data.remote.jellyseerr.QueueDownloadState
import com.velvet.app.data.repository.JellyseerrDiscoverData
import com.velvet.app.data.repository.JellyseerrRepository
import com.velvet.app.ui.components.AmbientOledBackdrop
import com.velvet.app.ui.components.GlassPanel
import com.velvet.app.ui.components.PosterGridSkeleton
import com.velvet.app.ui.components.SkeletonRowSection
import com.velvet.app.ui.components.VelvetGlassButton
import com.velvet.app.ui.components.VelvetGlassChip
import com.velvet.app.ui.components.VelvetGlassIconButton
import com.velvet.app.ui.components.VelvetPosterCard
import com.velvet.app.ui.components.VelvetPrimaryButton
import com.velvet.app.ui.components.VelvetTextField
import com.velvet.app.ui.theme.VelvetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class JellyseerrAuthMode(val label: String) {
    JELLYFIN("Conta Jellyfin"),
    LOCAL("Email / Senha"),
    API_KEY("API Key"),
}

private enum class JellyseerrTab(val label: String) {
    DISCOVER("Descobrir"),
    QUEUE("Na fila"),
    REQUESTS("Pedidos"),
}

@Composable
fun JellyseerrScreen(
    jellyseerrRepository: JellyseerrRepository,
    preferencesStore: PreferencesStore,
    isWideLayout: Boolean,
    initialSearchQuery: String = "",
    onClearInitialQuery: () -> Unit = {},
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()
    val session by preferencesStore.sessionFlow.collectAsState(initial = null)
    val currentSession = session
    if (currentSession == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black))
        return
    }
    if (!currentSession.isJellyseerrConfigured) {
        JellyseerrSetupView(
            defaultUsername = currentSession.username,
            jellyseerrRepository = jellyseerrRepository,
        )
        return
    }

    var activeTab by remember { mutableStateOf(JellyseerrTab.DISCOVER) }
    var searchQuery by remember { mutableStateOf(initialSearchQuery) }
    var searchResults by remember { mutableStateOf<List<JellyseerrMediaItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val discover by jellyseerrRepository.cachedDiscover.collectAsState()
    val requests by jellyseerrRepository.cachedRequests.collectAsState()
    val requestDetails by jellyseerrRepository.cachedRequestDetails.collectAsState()
    var isLoading by remember { mutableStateOf(discover == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    // Selected item modal state
    var selectedItem by remember { mutableStateOf<JellyseerrMediaItem?>(null) }
    var selectedDetail by remember { mutableStateOf<JellyseerrMediaDetail?>(null) }
    var isLoadingDetail by remember { mutableStateOf(false) }
    var isSubmittingRequest by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedItem != null) {
        selectedItem = null
    }

    LaunchedEffect(initialSearchQuery) {
        if (initialSearchQuery.isNotBlank()) {
            searchQuery = initialSearchQuery
            activeTab = JellyseerrTab.DISCOVER
            onClearInitialQuery()
        }
    }

    fun loadAll() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                jellyseerrRepository.loadDiscover()
                    .onFailure { err ->
                        if (err is kotlinx.coroutines.CancellationException) throw err
                        errorMessage = err.message ?: "Erro ao conectar ao Jellyseerr"
                    }
                jellyseerrRepository.getRequests()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(discover == null) {
        if (discover == null && errorMessage == null) {
            loadAll()
        } else if (discover != null) {
            isLoading = false
        }
    }

    // Live polling of qBittorrent download progress & ETA while viewing Na fila / Pedidos
    LaunchedEffect(activeTab) {
        if (activeTab == JellyseerrTab.QUEUE || activeTab == JellyseerrTab.REQUESTS) {
            jellyseerrRepository.getRequests(refreshActiveDetails = true)
            while (true) {
                delay(5000)
                jellyseerrRepository.getRequests(refreshActiveDetails = true)
            }
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length < 2) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350)
        jellyseerrRepository.search(searchQuery)
            .onSuccess { searchResults = it }
            .onFailure { searchResults = emptyList() }
        isSearching = false
    }

    fun openRequestModal(item: JellyseerrMediaItem) {
        selectedItem = item
        selectedDetail = null
        isLoadingDetail = true
        scope.launch {
            jellyseerrRepository.getDetail(item.resolvedMediaType, item.id)
                .onSuccess { selectedDetail = it }
            isLoadingDetail = false
        }
    }

    AmbientOledBackdrop(topGlowIntensity = 0.06f) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Jellyseerr",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                            )
                        }
                        Text(
                            text = "Peça filmes e séries sem sair do Velvet",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                    }

                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar",
                        onClick = { loadAll() },
                        size = 40.dp,
                    )
                }

                // Tabs + Search
                val activeQueueCount = requests.count { req ->
                    val tmdbId = req.media?.tmdbId ?: 0
                    val mediaType = req.media?.mediaType?.takeIf { it.isNotBlank() } ?: req.type
                    val detail = requestDetails[JellyseerrRepository.detailKey(mediaType, tmdbId)]
                    req.status != 3 && req.resolveQueueState(detail) != QueueDownloadState.COMPLETED
                }
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    JellyseerrTab.entries.forEach { tab ->
                        val chipLabel = when (tab) {
                            JellyseerrTab.QUEUE -> if (activeQueueCount > 0) "${tab.label} ($activeQueueCount)" else tab.label
                            JellyseerrTab.REQUESTS -> if (requests.isNotEmpty()) "${tab.label} (${requests.size})" else tab.label
                            JellyseerrTab.DISCOVER -> tab.label
                        }
                        VelvetGlassChip(
                            label = chipLabel,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                        )
                    }
                }

                if (bannerMessage != null) {
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.badgeSuccess,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = bannerMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                )
                            }
                            IconButton(onClick = { bannerMessage = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = palette.textSecondary)
                            }
                        }
                    }
                }

                if (activeTab == JellyseerrTab.DISCOVER) {
                    VelvetTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "Pedir filme ou série",
                        placeholder = "Busque no TMDB via Jellyseerr...",
                        leadingIcon = Icons.Rounded.Search,
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Limpar", tint = palette.textSecondary)
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    if (searchQuery.trim().length >= 2) {
                        if (isSearching) {
                            PosterGridSkeleton(columns = if (isWideLayout) 5 else 3, rows = 3)
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = if (isWideLayout) 150.dp else 112.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = if (isWideLayout) 32.dp else 112.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                items(searchResults, key = { "${it.resolvedMediaType}_${it.id}" }) { item ->
                                    VelvetPosterCard(
                                        title = item.displayTitle,
                                        subtitle = listOfNotNull(
                                            item.year,
                                            if (item.resolvedMediaType == "tv") "Série" else "Filme",
                                        ).joinToString(" • "),
                                        imageUrl = item.posterFullUrl,
                                        rating = item.voteAverage,
                                        badgeText = item.availabilityLabel,
                                        badgeColor = availabilityBadgeColor(item.mediaInfo?.status),
                                        width = null,
                                        onClick = { openRequestModal(item) },
                                    )
                                }
                            }
                        }
                    } else if (discover != null) {
                        val d = discover ?: return@Column
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = if (isWideLayout) 36.dp else 112.dp),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            if (d.trending.isNotEmpty()) {
                                item(key = "trending") {
                                    JellyseerrShelf("Em Alta", d.trending, isWideLayout, ::openRequestModal)
                                }
                            }
                            if (d.popularMovies.isNotEmpty()) {
                                item(key = "pop_movies") {
                                    JellyseerrShelf("Filmes Populares", d.popularMovies, isWideLayout, ::openRequestModal)
                                }
                            }
                            if (d.popularTv.isNotEmpty()) {
                                item(key = "pop_tv") {
                                    JellyseerrShelf("Séries Populares", d.popularTv, isWideLayout, ::openRequestModal)
                                }
                            }
                            if (d.upcomingMovies.isNotEmpty()) {
                                item(key = "upcoming") {
                                    JellyseerrShelf("Em Breve nos Cinemas", d.upcomingMovies, isWideLayout, ::openRequestModal)
                                }
                            }
                        }
                    } else if (errorMessage != null) {
                        GlassPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(errorMessage.orEmpty(), color = palette.badgeError, style = MaterialTheme.typography.bodyMedium)
                                VelvetPrimaryButton(text = "Tentar novamente", onClick = { loadAll() })
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            contentPadding = PaddingValues(bottom = 110.dp),
                        ) {
                            item { SkeletonRowSection(cardWidth = 132.dp, cardHeight = 198.dp) }
                            item { SkeletonRowSection(cardWidth = 132.dp, cardHeight = 198.dp) }
                        }
                    }
                } else if (activeTab == JellyseerrTab.QUEUE) {
                    // Na fila tab: active downloads first, then queued, then recently completed (excluding declined)
                    val queueItems = requests
                        .filter { it.status != 3 }
                        .sortedBy { req ->
                            val tmdbId = req.media?.tmdbId ?: 0
                            val mediaType = req.media?.mediaType?.takeIf { it.isNotBlank() } ?: req.type
                            val detail = requestDetails[JellyseerrRepository.detailKey(mediaType, tmdbId)]
                            req.resolveQueueState(detail).sortPriority
                        }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            bottom = if (isWideLayout) 32.dp else 112.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (queueItems.isEmpty()) {
                            item {
                                Text(
                                    text = "Nenhum filme ou série na fila no momento.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        } else {
                            items(queueItems, key = { "q_${it.id}" }) { req ->
                                val tmdbId = req.media?.tmdbId ?: 0
                                val mediaType = req.media?.mediaType?.takeIf { it.isNotBlank() } ?: req.type
                                val detail = requestDetails[JellyseerrRepository.detailKey(mediaType, tmdbId)]
                                QueueRequestCard(req = req, detail = detail)
                            }
                        }
                    }
                } else {
                    // Pedidos tab: all requests in chronological order with real title, progress & status
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            bottom = if (isWideLayout) 32.dp else 112.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (requests.isEmpty()) {
                            item {
                                Text(
                                    text = "Nenhum pedido recente encontrado no Jellyseerr.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 12.dp),
                                )
                            }
                        } else {
                            items(requests, key = { "r_${it.id}" }) { req ->
                                val tmdbId = req.media?.tmdbId ?: 0
                                val mediaType = req.media?.mediaType?.takeIf { it.isNotBlank() } ?: req.type
                                val detail = requestDetails[JellyseerrRepository.detailKey(mediaType, tmdbId)]
                                QueueRequestCard(req = req, detail = detail)
                            }
                        }
                    }
                }
            }

            // Request Modal Overlay
            selectedItem?.let { target ->
                JellyseerrRequestDialog(
                    item = target,
                    detail = selectedDetail,
                    isLoadingDetail = isLoadingDetail,
                    isSubmitting = isSubmittingRequest,
                    onDismiss = { selectedItem = null },
                    onConfirm = { is4k, seasons ->
                        scope.launch {
                            isSubmittingRequest = true
                            val detailSnapshot = selectedDetail
                            if (detailSnapshot != null) {
                                jellyseerrRepository.rememberMediaDetail(
                                    mediaType = target.resolvedMediaType,
                                    tmdbId = target.id,
                                    detail = detailSnapshot,
                                )
                            } else {
                                jellyseerrRepository.rememberMediaDetail(
                                    mediaType = target.resolvedMediaType,
                                    tmdbId = target.id,
                                    detail = JellyseerrMediaDetail(
                                        id = target.id,
                                        title = target.title,
                                        name = target.name,
                                        posterPath = target.posterPath,
                                        backdropPath = target.backdropPath,
                                        releaseDate = target.releaseDate,
                                        firstAirDate = target.firstAirDate,
                                    ),
                                )
                            }
                            jellyseerrRepository.requestMedia(
                                mediaType = target.resolvedMediaType,
                                tmdbId = target.id,
                                is4k = is4k,
                                seasons = seasons,
                            ).onSuccess {
                                bannerMessage = "\"${target.displayTitle}\" adicionado à fila!"
                                selectedItem = null
                                activeTab = JellyseerrTab.QUEUE
                                jellyseerrRepository.getRequests(refreshActiveDetails = true)
                            }.onFailure {
                                bannerMessage = "Falha ao enviar pedido: ${it.message}"
                                selectedItem = null
                            }
                            isSubmittingRequest = false
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun QueueRequestCard(
    req: JellyseerrRequestRecord,
    detail: JellyseerrMediaDetail?,
) {
    val palette = VelvetColors.current
    val queueState = req.resolveQueueState(detail)
    val activeDownload = req.resolveActiveDownload(detail)
    val progress = req.resolveProgressFraction(detail)
    val etaLabel = req.resolveEtaLabel(detail)
    val sizeLabel = activeDownload?.let {
        JellyseerrDownloadFormatter.formatSizeProgress(it.size, it.sizeLeft)
    }

    val statusLabel = if (req.status == 3) "Recusado" else queueState.label
    val statusColor = when {
        req.status == 3 -> palette.badgeError
        queueState == QueueDownloadState.COMPLETED -> palette.badgeSuccess
        queueState == QueueDownloadState.DOWNLOADING -> palette.accent
        else -> palette.badgeWarning
    }

    val displayTitle = detail?.displayTitle?.takeIf { it.isNotBlank() && it != "Detalhes" }
        ?: activeDownload?.title?.takeIf { it.isNotBlank() }
        ?: "${if (req.type == "tv") "Série" else "Filme"} #${req.media?.tmdbId ?: req.id}"
    val yearSuffix = detail?.year?.let { " ($it)" }.orEmpty()

    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(13.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val posterUrl = detail?.posterFullUrl
                if (posterUrl != null) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(46.dp)
                            .height(68.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF141418)),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "$displayTitle$yearSuffix",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            if (req.type == "tv") "Série" else "Filme",
                            if (req.is4k) "4K" else "HD",
                            req.requestedBy?.bestName?.let { "por $it" },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor.copy(alpha = 0.18f))
                        .border(0.5.dp, statusColor.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textPrimary,
                    )
                }
            }

            // Progress bar mirroring qBittorrent + ETA indicator
            if (req.status != 3) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = statusColor,
                            trackColor = Color.White.copy(alpha = 0.12f),
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = statusColor,
                            trackColor = Color.White.copy(alpha = 0.12f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val leftMeta = when (queueState) {
                            QueueDownloadState.COMPLETED -> "100% · Disponível no catálogo"
                            QueueDownloadState.QUEUED -> "Aguardando início no qBittorrent..."
                            QueueDownloadState.DOWNLOADING -> {
                                val pct = progress?.let { "${(it * 100).toInt()}%" } ?: "Baixando..."
                                listOfNotNull(pct, sizeLabel).joinToString(" · ")
                            }
                        }
                        Text(
                            text = leftMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        if (queueState == QueueDownloadState.DOWNLOADING) {
                            Text(
                                text = etaLabel ?: "Calculando tempo...",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentSoft,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JellyseerrShelf(
    title: String,
    items: List<JellyseerrMediaItem>,
    isWide: Boolean,
    onSelect: (JellyseerrMediaItem) -> Unit,
) {
    val palette = VelvetColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.textPrimary,
            modifier = Modifier.padding(horizontal = 18.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "${title}_${it.resolvedMediaType}_${it.id}" }) { item ->
                VelvetPosterCard(
                    title = item.displayTitle,
                    subtitle = item.year,
                    imageUrl = item.posterFullUrl,
                    rating = item.voteAverage,
                    badgeText = item.availabilityLabel,
                    badgeColor = availabilityBadgeColor(item.mediaInfo?.status),
                    width = if (isWide) 150.dp else 130.dp,
                    onClick = { onSelect(item) },
                )
            }
        }
    }
}

@Composable
private fun availabilityBadgeColor(status: Int?): Color {
    val palette = VelvetColors.current
    return when (status) {
        5 -> palette.badgeSuccess
        3, 4 -> palette.accent
        2 -> palette.badgeWarning
        else -> palette.accentSoft
    }
}

@Composable
private fun JellyseerrRequestDialog(
    item: JellyseerrMediaItem,
    detail: JellyseerrMediaDetail?,
    isLoadingDetail: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, List<Int>?) -> Unit,
) {
    val palette = VelvetColors.current
    val isTv = item.resolvedMediaType == "tv"
    var is4k by remember { mutableStateOf(false) }
    val selectedSeasons = remember { mutableStateListOf<Int>() }

    LaunchedEffect(detail?.seasons) {
        selectedSeasons.clear()
        val regularSeasons = detail?.seasons.orEmpty().filter { it.seasonNumber > 0 }.map { it.seasonNumber }
        selectedSeasons.addAll(regularSeasons)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        GlassPanel(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(14.dp),
            strong = true,
            contentPadding = PaddingValues(0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                ) {
                    val img = detail?.backdropFullUrl ?: item.backdropFullUrl ?: item.posterFullUrl
                    if (img != null) {
                        AsyncImage(
                            model = img,
                            contentDescription = item.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.95f)),
                                ),
                            ),
                    )
                    VelvetGlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        onClick = onDismiss,
                        size = 38.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = detail?.displayTitle ?: item.displayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            (detail?.voteAverage ?: item.voteAverage)?.takeIf { it > 0 }?.let { score ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = palette.badgeWarning, modifier = Modifier.size(14.dp))
                                    Text(" ${String.format("%.1f", score)}", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                            }
                            (detail?.year ?: item.year)?.let {
                                Text("• $it", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            }
                            Text(
                                text = "• ${if (isTv) "Série" else "Filme"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accentSoft,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val overview = detail?.overview ?: item.overview
                    if (!overview.isNullOrBlank()) {
                        Text(
                            text = overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (isLoadingDetail) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = palette.accent)
                            Text("Carregando detalhes...", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        }
                    }

                    // Season selector for TV series
                    val validSeasons = detail?.seasons.orEmpty().filter { it.seasonNumber > 0 }
                    if (isTv && validSeasons.isNotEmpty()) {
                        Text("Temporadas", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            validSeasons.take(12).forEach { season ->
                                val checked = selectedSeasons.contains(season.seasonNumber)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (checked) selectedSeasons.remove(season.seasonNumber)
                                            else selectedSeasons.add(season.seasonNumber)
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) selectedSeasons.add(season.seasonNumber)
                                            else selectedSeasons.remove(season.seasonNumber)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = palette.accent),
                                    )
                                    Text(
                                        text = "${season.name ?: "Temporada ${season.seasonNumber}"} ${season.episodeCount?.let { "($it eps)" }.orEmpty()}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Solicitar em 4K", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text("Usar perfil 4K do Jellyseerr", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        Switch(
                            checked = is4k,
                            onCheckedChange = { is4k = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.accent, checkedTrackColor = palette.accentGlow),
                        )
                    }

                    val alreadyDone = item.mediaInfo?.status == 5
                    VelvetPrimaryButton(
                        text = when {
                            isSubmitting -> "Enviando pedido..."
                            alreadyDone -> "Já disponível no Jellyfin"
                            isTv -> "Pedir Série (${selectedSeasons.size.coerceAtLeast(1)} temp.)"
                            else -> "Pedir Filme"
                        },
                        icon = Icons.Rounded.Add,
                        enabled = !isSubmitting && !alreadyDone,
                        onClick = {
                            onConfirm(is4k, if (isTv) selectedSeasons.toList() else null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun JellyseerrSetupView(
    defaultUsername: String,
    jellyseerrRepository: JellyseerrRepository,
) {
    val palette = VelvetColors.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(JellyseerrAuthMode.JELLYFIN) }
    var url by remember { mutableStateOf("") }
    var username by remember { mutableStateOf(defaultUsername) }
    var password by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AmbientOledBackdrop(topGlowIntensity = 0.07f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .padding(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.accentSoft,
                        modifier = Modifier.size(24.dp),
                    )
                    Column {
                        Text("Integrar Jellyseerr", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                        Text(
                            "Peça novos filmes e séries direto dentro do Velvet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(JellyseerrAuthMode.entries) { m ->
                        VelvetGlassChip(
                            label = m.label,
                            selected = mode == m,
                            onClick = {
                                mode = m
                                errorMessage = null
                            },
                        )
                    }
                }

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    strong = true,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        VelvetTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = "URL do Jellyseerr",
                            placeholder = "https://pedidos.seudominio.com ou 192.168.1.10:5055",
                            leadingIcon = Icons.Rounded.Dns,
                        )

                        when (mode) {
                            JellyseerrAuthMode.JELLYFIN -> {
                                VelvetTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = "Usuário Jellyfin",
                                    leadingIcon = Icons.Rounded.Person,
                                )
                                VelvetTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = "Senha Jellyfin",
                                    leadingIcon = Icons.Rounded.Lock,
                                    visualTransformation = PasswordVisualTransformation(),
                                )
                            }
                            JellyseerrAuthMode.LOCAL -> {
                                VelvetTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = "Email",
                                    leadingIcon = Icons.Rounded.Person,
                                )
                                VelvetTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = "Senha",
                                    leadingIcon = Icons.Rounded.Lock,
                                    visualTransformation = PasswordVisualTransformation(),
                                )
                            }
                            JellyseerrAuthMode.API_KEY -> {
                                VelvetTextField(
                                    value = apiKey,
                                    onValueChange = { apiKey = it },
                                    label = "API Key do Jellyseerr",
                                    placeholder = "Configurações → Geral → Chave API",
                                    leadingIcon = Icons.Rounded.Key,
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Text(errorMessage!!, style = MaterialTheme.typography.bodyMedium, color = palette.badgeError)
                        }

                        VelvetPrimaryButton(
                            text = if (isLoading) "Conectando..." else "Conectar Jellyseerr",
                            enabled = !isLoading && url.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    isLoading = true
                                    errorMessage = null
                                    val result = when (mode) {
                                        JellyseerrAuthMode.JELLYFIN ->
                                            jellyseerrRepository.connectWithJellyfinCredentials(url, username, password).map { Unit }
                                        JellyseerrAuthMode.LOCAL ->
                                            jellyseerrRepository.connectWithLocalCredentials(url, username, password).map { Unit }
                                        JellyseerrAuthMode.API_KEY ->
                                            jellyseerrRepository.connectWithApiKey(url, apiKey).map { Unit }
                                    }
                                    result.onFailure {
                                        errorMessage = it.message ?: "Não foi possível conectar ao Jellyseerr"
                                    }
                                    isLoading = false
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
