package com.velvet.app.data.repository

import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.ServerAccountDao
import com.velvet.app.data.local.ServerAccountEntity
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.remote.jellyfin.AuthenticateByNameRequest
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinApi
import com.velvet.app.data.remote.jellyfin.JellyfinAuthInterceptor
import com.velvet.app.data.remote.jellyfin.PlaybackInfoRequest
import com.velvet.app.data.remote.jellyfin.PlaybackInfoResponse
import com.velvet.app.data.remote.jellyfin.PlaybackStartInfo
import com.velvet.app.data.remote.jellyfin.PlaybackStopInfo
import com.velvet.app.data.remote.jellyfin.PublicSystemInfo
import com.velvet.app.data.remote.jellyfin.QuickConnectAuthRequest
import com.velvet.app.data.remote.jellyfin.QuickConnectResult
import com.velvet.app.data.remote.jellyfin.UserItemDataDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HomeShelf(
    val libraryId: String,
    val title: String,
    val collectionType: String?,
    val items: List<BaseItemDto>,
)

data class HomeFeedData(
    val heroItems: List<BaseItemDto>,
    val continueWatching: List<BaseItemDto>,
    val nextUp: List<BaseItemDto>,
    val libraries: List<BaseItemDto>,
    val shelves: List<HomeShelf>,
)

class JellyfinRepository(
    private val prefs: PreferencesStore,
    private val serverAccountDao: ServerAccountDao,
    private val json: Json,
) {
    @Volatile
    private var cachedServerUrl: String = ""
    @Volatile
    private var cachedToken: String = ""
    @Volatile
    private var cachedDeviceId: String = "velvet-android"
    @Volatile
    private var cachedApi: JellyfinApi? = null

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Emitted ONLY when an authenticated Jellyfin request receives HTTP 401
    private val _sessionExpiredFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpiredFlow: SharedFlow<Unit> = _sessionExpiredFlow.asSharedFlow()

    // App-scoped in-memory caches so tab switches (Início <-> Pedidos <-> Catálogo) render instantaneously
    private val _cachedHomeFeed = MutableStateFlow<HomeFeedData?>(null)
    val cachedHomeFeed: StateFlow<HomeFeedData?> = _cachedHomeFeed.asStateFlow()

    private val _cachedLibraries = MutableStateFlow<List<BaseItemDto>>(emptyList())
    val cachedLibraries: StateFlow<List<BaseItemDto>> = _cachedLibraries.asStateFlow()

    private val libraryItemsCache = ConcurrentHashMap<String, List<BaseItemDto>>()

    val sessionFlow: Flow<VelvetSessionState> = prefs.sessionFlow
    val savedAccountsFlow: Flow<List<ServerAccountEntity>> = serverAccountDao.observeAll()

    private fun libraryCacheKey(
        parentId: String?,
        includeItemTypes: String?,
        sortBy: String,
        sortOrder: String,
    ): String = "${parentId.orEmpty()}|${includeItemTypes.orEmpty()}|$sortBy|$sortOrder"

    fun getCachedLibraryItems(
        parentId: String?,
        includeItemTypes: String? = "Movie,Series",
        sortBy: String = "DateCreated,SortName",
        sortOrder: String = "Descending",
    ): List<BaseItemDto>? = libraryItemsCache[libraryCacheKey(parentId, includeItemTypes, sortBy, sortOrder)]

    fun clearCaches() {
        _cachedHomeFeed.value = null
        _cachedLibraries.value = emptyList()
        libraryItemsCache.clear()
    }

    fun createOkHttpClient(
        tokenProvider: () -> String = { cachedToken },
        deviceIdProvider: () -> String = { cachedDeviceId },
    ): OkHttpClient {
        val unauthorizedDetector = Interceptor { chain ->
            val request = chain.request()
            val hadToken = tokenProvider().isNotBlank()
            val response = chain.proceed(request)
            if (response.code == 401 && hadToken) {
                val path = request.url.encodedPath
                val isAuthEndpoint = path.contains("AuthenticateByName", ignoreCase = true) ||
                    path.contains("QuickConnect", ignoreCase = true) ||
                    path.contains("Sessions/Logout", ignoreCase = true) ||
                    path.contains("System/Info/Public", ignoreCase = true)
                if (!isAuthEndpoint) {
                    cachedToken = ""
                    clearCaches()
                    cleanupScope.launch {
                        runCatching { prefs.clearAuth() }
                        _sessionExpiredFlow.tryEmit(Unit)
                    }
                }
            }
            response
        }

        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(
                JellyfinAuthInterceptor(
                    deviceIdProvider = deviceIdProvider,
                    tokenProvider = tokenProvider,
                ),
            )
            .addInterceptor(unauthorizedDetector)
            .build()
    }

    private fun buildApiForUrl(serverUrl: String, token: String, deviceId: String): JellyfinApi {
        val normalized = PreferencesStore.normalizeUrl(serverUrl)
        cachedToken = token
        cachedDeviceId = deviceId
        val existing = cachedApi
        if (existing != null && cachedServerUrl == normalized) {
            return existing
        }
        val retrofit = Retrofit.Builder()
            .baseUrl("$normalized/")
            .client(createOkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        return retrofit.create(JellyfinApi::class.java).also {
            cachedServerUrl = normalized
            cachedApi = it
        }
    }

    private suspend fun activeSessionAndApi(): Pair<VelvetSessionState, JellyfinApi> {
        val session = prefs.currentSession()
        require(session.serverUrl.isNotBlank()) { "Servidor Jellyfin não configurado" }
        val api = buildApiForUrl(session.serverUrl, session.accessToken, session.deviceId)
        return session to api
    }

    suspend fun pingServer(rawUrl: String): Result<Pair<String, PublicSystemInfo>> = runCatching {
        val normalized = PreferencesStore.normalizeUrl(rawUrl)
        require(normalized.isNotBlank()) { "Informe o endereço do servidor" }
        val deviceId = prefs.getOrCreateDeviceId()
        val api = buildApiForUrl(normalized, "", deviceId)
        val info = api.getPublicSystemInfo()
        prefs.saveServer(normalized, info.serverName)
        normalized to info
    }

    suspend fun isQuickConnectEnabled(serverUrl: String): Boolean {
        return runCatching {
            val deviceId = prefs.getOrCreateDeviceId()
            buildApiForUrl(serverUrl, "", deviceId).isQuickConnectEnabled()
        }.getOrDefault(false)
    }

    suspend fun initiateQuickConnect(serverUrl: String): Result<QuickConnectResult> = runCatching {
        val deviceId = prefs.getOrCreateDeviceId()
        buildApiForUrl(serverUrl, "", deviceId).initiateQuickConnect()
    }

    suspend fun pollQuickConnect(serverUrl: String, secret: String): Result<QuickConnectResult> = runCatching {
        val deviceId = prefs.getOrCreateDeviceId()
        buildApiForUrl(serverUrl, "", deviceId).pollQuickConnect(secret)
    }

    suspend fun completeQuickConnect(serverUrl: String, serverName: String, secret: String): Result<VelvetSessionState> = runCatching {
        val deviceId = prefs.getOrCreateDeviceId()
        val api = buildApiForUrl(serverUrl, "", deviceId)
        val auth = api.authenticateWithQuickConnect(QuickConnectAuthRequest(secret))
        persistAuthenticatedSession(serverUrl, serverName, auth.accessToken, auth.user?.id.orEmpty(), auth.user?.name.orEmpty())
    }

    suspend fun authorizeQuickConnect(code: String): Result<Boolean> = runCatching {
        val cleaned = code.filter { it.isDigit() }
        require(cleaned.length >= 6) { "Informe o código Quick Connect de 6 dígitos" }
        val (_, api) = activeSessionAndApi()
        api.authorizeQuickConnect(cleaned)
    }

    suspend fun login(
        serverUrl: String,
        serverName: String,
        username: String,
        password: String,
    ): Result<VelvetSessionState> = runCatching {
        val deviceId = prefs.getOrCreateDeviceId()
        val api = buildApiForUrl(serverUrl, "", deviceId)
        val auth = api.authenticateByName(AuthenticateByNameRequest(username = username.trim(), password = password))
        val user = auth.user ?: error("Resposta de autenticação inválida")
        persistAuthenticatedSession(serverUrl, serverName, auth.accessToken, user.id, user.name)
    }

    private suspend fun persistAuthenticatedSession(
        serverUrl: String,
        serverName: String,
        accessToken: String,
        userId: String,
        username: String,
    ): VelvetSessionState {
        val normalized = PreferencesStore.normalizeUrl(serverUrl)
        clearCaches()
        prefs.saveAuth(normalized, serverName, accessToken, userId, username)
        cachedToken = accessToken
        serverAccountDao.upsert(
            ServerAccountEntity(
                key = "$normalized|$userId",
                serverUrl = normalized,
                serverName = serverName.ifBlank { "Jellyfin" },
                userId = userId,
                username = username,
                accessToken = accessToken,
                lastUsedAt = System.currentTimeMillis(),
            ),
        )
        return prefs.currentSession()
    }

    suspend fun switchAccount(account: ServerAccountEntity) {
        clearCaches()
        prefs.saveAuth(
            serverUrl = account.serverUrl,
            serverName = account.serverName,
            accessToken = account.accessToken,
            userId = account.userId,
            username = account.username,
        )
        cachedToken = account.accessToken
        cachedServerUrl = account.serverUrl
        cachedApi = null
        serverAccountDao.upsert(account.copy(lastUsedAt = System.currentTimeMillis()))
    }

    suspend fun removeSavedAccount(key: String) {
        serverAccountDao.delete(key)
    }

    suspend fun logout() {
        // Tell Jellyfin to revoke the current access token so stale sessions don't accumulate
        runCatching {
            val (session, api) = activeSessionAndApi()
            if (session.accessToken.isNotBlank()) {
                api.logoutSession()
            }
        }
        cachedToken = ""
        clearCaches()
        prefs.clearAuth()
    }

    suspend fun loadHomeFeed(): Result<HomeFeedData> = try {
        val (session, api) = activeSessionAndApi()
        val views = api.getUserViews(session.userId).items.filter {
            it.collectionType !in listOf("livetv", "music", "books", "playlists") || it.collectionType == null
        }
        val resume = runCatching { api.getResumeItems(session.userId).items }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            .getOrDefault(emptyList())
        val nextUp = runCatching { api.getNextUp(session.userId).items }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            .getOrDefault(emptyList())

        val shelves = views.mapNotNull { lib ->
            val latest = runCatching {
                api.getLatestItems(userId = session.userId, parentId = lib.id, limit = 16)
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                .getOrDefault(emptyList())
            if (latest.isEmpty()) null
            else HomeShelf(
                libraryId = lib.id,
                title = "Recentes em ${lib.name}",
                collectionType = lib.collectionType,
                items = latest,
            )
        }

        val heroCandidates = buildList {
            addAll(shelves.flatMap { it.items }.filter { it.backdropImageTags.isNotEmpty() || it.imageTags.containsKey("Primary") })
            addAll(resume)
        }.distinctBy { it.id }.take(6)

        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        val feed = HomeFeedData(
            heroItems = heroCandidates,
            continueWatching = resume,
            nextUp = nextUp,
            libraries = views,
            shelves = shelves,
        )
        _cachedHomeFeed.value = feed
        Result.success(feed)
    } catch (ce: kotlinx.coroutines.CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    suspend fun getLibraries(): Result<List<BaseItemDto>> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getUserViews(session.userId).items.also {
            _cachedLibraries.value = it
        }
    }

    suspend fun getLibraryItems(
        parentId: String?,
        includeItemTypes: String? = "Movie,Series",
        sortBy: String = "DateCreated,SortName",
        sortOrder: String = "Descending",
        startIndex: Int = 0,
        limit: Int = 48,
    ): Result<List<BaseItemDto>> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getItems(
            userId = session.userId,
            parentId = parentId,
            includeItemTypes = includeItemTypes,
            sortBy = sortBy,
            sortOrder = sortOrder,
            startIndex = startIndex,
            limit = limit,
        ).items.also { items ->
            if (startIndex == 0) {
                libraryItemsCache[libraryCacheKey(parentId, includeItemTypes, sortBy, sortOrder)] = items
            }
        }
    }

    suspend fun search(query: String): Result<List<BaseItemDto>> = runCatching {
        if (query.isBlank()) return@runCatching emptyList()
        val (session, api) = activeSessionAndApi()
        api.getItems(
            userId = session.userId,
            searchTerm = query.trim(),
            includeItemTypes = "Movie,Series,Episode",
            sortBy = "SortName",
            sortOrder = "Ascending",
            limit = 40,
        ).items
    }

    suspend fun getItemDetail(itemId: String): Result<BaseItemDto> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getItemDetail(session.userId, itemId)
    }

    suspend fun getSeasons(seriesId: String): Result<List<BaseItemDto>> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getSeasons(seriesId = seriesId, userId = session.userId).items
    }

    suspend fun getEpisodes(seriesId: String, seasonId: String?): Result<List<BaseItemDto>> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getEpisodes(seriesId = seriesId, userId = session.userId, seasonId = seasonId).items
    }

    suspend fun getPlaybackInfo(itemId: String, startTicks: Long = 0L): Result<PlaybackInfoResponse> = runCatching {
        val (session, api) = activeSessionAndApi()
        api.getPlaybackInfo(
            itemId = itemId,
            userId = session.userId,
            request = PlaybackInfoRequest(
                userId = session.userId,
                maxStreamingBitrate = session.maxBitrateMbps * 1_000_000L,
                startTimeTicks = startTicks,
            ),
        )
    }

    suspend fun togglePlayed(itemId: String, currentlyPlayed: Boolean): Result<UserItemDataDto> = runCatching {
        val (session, api) = activeSessionAndApi()
        if (currentlyPlayed) api.markUnplayed(session.userId, itemId)
        else api.markPlayed(session.userId, itemId)
    }

    suspend fun toggleFavorite(itemId: String, currentlyFavorite: Boolean): Result<UserItemDataDto> = runCatching {
        val (session, api) = activeSessionAndApi()
        if (currentlyFavorite) api.unmarkFavorite(session.userId, itemId)
        else api.markFavorite(session.userId, itemId)
    }

    suspend fun reportPlaybackStart(info: PlaybackStartInfo) {
        runCatching {
            val (_, api) = activeSessionAndApi()
            api.reportPlaybackStart(info)
        }
    }

    suspend fun reportPlaybackProgress(info: PlaybackStartInfo) {
        runCatching {
            val (_, api) = activeSessionAndApi()
            api.reportPlaybackProgress(info)
        }
    }

    suspend fun reportPlaybackStopped(info: PlaybackStopInfo) {
        runCatching {
            val (_, api) = activeSessionAndApi()
            api.reportPlaybackStopped(info)
        }
    }

    /**
     * Cleanly ends an active Jellyfin playback session and stops any active server-side
     * FFmpeg transcode process via POST /Sessions/Playing/Stopped + DELETE /Videos/ActiveEncodings.
     */
    suspend fun endPlaybackSession(
        itemId: String,
        mediaSourceId: String?,
        playSessionId: String?,
        positionTicks: Long,
        stopTranscoding: Boolean = true,
    ) = withContext(NonCancellable + Dispatchers.IO) {
        runCatching {
            val (session, api) = activeSessionAndApi()
            runCatching {
                api.reportPlaybackStopped(
                    PlaybackStopInfo(
                        itemId = itemId,
                        mediaSourceId = mediaSourceId,
                        playSessionId = playSessionId,
                        positionTicks = positionTicks,
                    ),
                )
            }
            if (stopTranscoding && !playSessionId.isNullOrBlank()) {
                runCatching {
                    api.stopActiveEncodings(
                        deviceId = session.deviceId,
                        playSessionId = playSessionId,
                    )
                }
            }
        }
    }

    /**
     * Non-cancellable fire-and-forget teardown safe to call from Composable onDispose().
     */
    fun endPlaybackSessionAsync(
        itemId: String,
        mediaSourceId: String?,
        playSessionId: String?,
        positionTicks: Long,
        stopTranscoding: Boolean = true,
    ) {
        cleanupScope.launch {
            endPlaybackSession(
                itemId = itemId,
                mediaSourceId = mediaSourceId,
                playSessionId = playSessionId,
                positionTicks = positionTicks,
                stopTranscoding = stopTranscoding,
            )
        }
    }
}
