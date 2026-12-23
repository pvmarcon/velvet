package com.velvet.app.data.repository

import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.remote.jellyseerr.JellyseerrApi
import com.velvet.app.data.remote.jellyseerr.JellyseerrCreateRequest
import com.velvet.app.data.remote.jellyseerr.JellyseerrJellyfinLoginRequest
import com.velvet.app.data.remote.jellyseerr.JellyseerrLocalLoginRequest
import com.velvet.app.data.remote.jellyseerr.JellyseerrMediaDetail
import com.velvet.app.data.remote.jellyseerr.JellyseerrMediaItem
import com.velvet.app.data.remote.jellyseerr.JellyseerrRequestRecord
import com.velvet.app.data.remote.jellyseerr.JellyseerrUser
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

data class JellyseerrDiscoverData(
    val trending: List<JellyseerrMediaItem>,
    val popularMovies: List<JellyseerrMediaItem>,
    val popularTv: List<JellyseerrMediaItem>,
    val upcomingMovies: List<JellyseerrMediaItem>,
)

class JellyseerrRepository(
    private val prefs: PreferencesStore,
    private val json: Json,
) {
    @Volatile
    private var cachedUrl: String = ""
    @Volatile
    private var cachedApiKey: String = ""
    @Volatile
    private var cachedCookie: String = ""
    @Volatile
    private var cachedApi: JellyseerrApi? = null

    private val _cachedDiscover = MutableStateFlow<JellyseerrDiscoverData?>(null)
    val cachedDiscover: StateFlow<JellyseerrDiscoverData?> = _cachedDiscover.asStateFlow()

    private val _cachedRequests = MutableStateFlow<List<JellyseerrRequestRecord>>(emptyList())
    val cachedRequests: StateFlow<List<JellyseerrRequestRecord>> = _cachedRequests.asStateFlow()

    // Keyed by "${mediaType}_${tmdbId}" so queued/requested cards show real title, poster & live downloadStatus
    private val _cachedRequestDetails = MutableStateFlow<Map<String, JellyseerrMediaDetail>>(emptyMap())
    val cachedRequestDetails: StateFlow<Map<String, JellyseerrMediaDetail>> = _cachedRequestDetails.asStateFlow()

    fun clearCaches() {
        _cachedDiscover.value = null
        _cachedRequests.value = emptyList()
        _cachedRequestDetails.value = emptyMap()
    }

    private fun buildApi(baseUrl: String, apiKey: String, cookie: String): JellyseerrApi {
        val normalized = PreferencesStore.normalizeUrl(baseUrl)
        cachedApiKey = apiKey
        cachedCookie = cookie
        val existing = cachedApi
        if (existing != null && cachedUrl == normalized) {
            return existing
        }

        val authInterceptor = Interceptor { chain ->
            val builder = chain.request().newBuilder()
                .header("Accept", "application/json")
            if (cachedApiKey.isNotBlank()) {
                builder.header("X-Api-Key", cachedApiKey)
            }
            if (cachedCookie.isNotBlank()) {
                builder.header("Cookie", cachedCookie)
            }
            chain.proceed(builder.build())
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl("$normalized/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        return retrofit.create(JellyseerrApi::class.java).also {
            cachedUrl = normalized
            cachedApi = it
        }
    }

    private suspend fun activeApi(): JellyseerrApi {
        val session = prefs.currentSession()
        require(session.jellyseerrUrl.isNotBlank()) { "Configure a URL do Jellyseerr primeiro" }
        return buildApi(session.jellyseerrUrl, session.jellyseerrApiKey, session.jellyseerrCookie)
    }

    suspend fun connectWithApiKey(rawUrl: String, apiKey: String): Result<String> = runCatching {
        val normalized = PreferencesStore.normalizeUrl(rawUrl)
        require(normalized.isNotBlank()) { "Informe a URL do Jellyseerr" }
        require(apiKey.isNotBlank()) { "Informe a API Key do Jellyseerr" }
        val api = buildApi(normalized, apiKey.trim(), "")
        val status = api.getStatus()
        val me = runCatching { api.getMe() }.getOrNull()
        clearCaches()
        prefs.saveJellyseerrConfig(
            url = normalized,
            apiKey = apiKey.trim(),
            username = me?.bestName ?: "API Key",
        )
        "Conectado ao Jellyseerr v${status.version}"
    }

    suspend fun connectWithJellyfinCredentials(
        rawUrl: String,
        username: String,
        password: String,
    ): Result<JellyseerrUser> = runCatching {
        val normalized = PreferencesStore.normalizeUrl(rawUrl)
        require(normalized.isNotBlank()) { "Informe a URL do Jellyseerr" }
        val api = buildApi(normalized, "", "")
        val response = api.loginWithJellyfin(JellyseerrJellyfinLoginRequest(username.trim(), password))
        if (!response.isSuccessful) {
            error("Falha no login Jellyseerr (HTTP ${response.code()})")
        }
        val cookieHeader = extractSessionCookie(response.headers().values("Set-Cookie"))
        val user = response.body() ?: error("Resposta vazia do Jellyseerr")
        cachedCookie = cookieHeader
        clearCaches()
        prefs.saveJellyseerrConfig(
            url = normalized,
            cookie = cookieHeader,
            username = user.bestName,
        )
        user
    }

    suspend fun connectWithLocalCredentials(
        rawUrl: String,
        email: String,
        password: String,
    ): Result<JellyseerrUser> = runCatching {
        val normalized = PreferencesStore.normalizeUrl(rawUrl)
        require(normalized.isNotBlank()) { "Informe a URL do Jellyseerr" }
        val api = buildApi(normalized, "", "")
        val response = api.loginLocal(JellyseerrLocalLoginRequest(email.trim(), password))
        if (!response.isSuccessful) {
            error("Falha no login local Jellyseerr (HTTP ${response.code()})")
        }
        val cookieHeader = extractSessionCookie(response.headers().values("Set-Cookie"))
        val user = response.body() ?: error("Resposta vazia do Jellyseerr")
        cachedCookie = cookieHeader
        clearCaches()
        prefs.saveJellyseerrConfig(
            url = normalized,
            cookie = cookieHeader,
            username = user.bestName,
        )
        user
    }

    suspend fun disconnect() {
        cachedUrl = ""
        cachedApiKey = ""
        cachedCookie = ""
        cachedApi = null
        clearCaches()
        prefs.clearJellyseerr()
    }

    suspend fun loadDiscover(): Result<JellyseerrDiscoverData> = try {
        val api = activeApi()
        val data = JellyseerrDiscoverData(
            trending = runCatching { api.getTrending().results }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                .getOrDefault(emptyList()),
            popularMovies = runCatching { api.getPopularMovies().results }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                .getOrDefault(emptyList()),
            popularTv = runCatching { api.getPopularTv().results }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                .getOrDefault(emptyList()),
            upcomingMovies = runCatching { api.getUpcomingMovies().results }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                .getOrDefault(emptyList()),
        )
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        _cachedDiscover.value = data
        Result.success(data)
    } catch (ce: kotlinx.coroutines.CancellationException) {
        throw ce
    } catch (t: Throwable) {
        Result.failure(t)
    }

    suspend fun search(query: String): Result<List<JellyseerrMediaItem>> = runCatching {
        if (query.isBlank()) return@runCatching emptyList()
        activeApi().search(query.trim()).results.filter {
            it.resolvedMediaType == "movie" || it.resolvedMediaType == "tv"
        }
    }

    suspend fun getDetail(mediaType: String, tmdbId: Int): Result<JellyseerrMediaDetail> = runCatching {
        val api = activeApi()
        val detail = if (mediaType == "tv") api.getTvDetail(tmdbId) else api.getMovieDetail(tmdbId)
        rememberMediaDetail(mediaType, tmdbId, detail)
        detail
    }

    fun rememberMediaDetail(mediaType: String, tmdbId: Int, detail: JellyseerrMediaDetail) {
        if (tmdbId <= 0) return
        val key = "${mediaType}_$tmdbId"
        _cachedRequestDetails.value = _cachedRequestDetails.value + (key to detail)
    }

    suspend fun requestMedia(
        mediaType: String,
        tmdbId: Int,
        is4k: Boolean = false,
        seasons: List<Int>? = null,
    ): Result<JellyseerrRequestRecord> = runCatching {
        val body = JellyseerrCreateRequest(
            mediaType = mediaType,
            mediaId = tmdbId,
            is4k = is4k,
            seasons = if (mediaType == "tv") seasons?.ifEmpty { listOf(1) } else null,
        )
        activeApi().createRequest(body).also { created ->
            val current = _cachedRequests.value
            _cachedRequests.value = listOf(created) + current.filterNot { it.id == created.id }
        }
    }

    suspend fun getRequests(refreshActiveDetails: Boolean = true): Result<List<JellyseerrRequestRecord>> = runCatching {
        val api = activeApi()
        val list = api.getRequests(take = 40).results
        _cachedRequests.value = list

        if (refreshActiveDetails && list.isNotEmpty()) {
            val existing = _cachedRequestDetails.value.toMutableMap()
            var changed = false
            // Fetch missing metadata for recent items and always refresh active/queued items so qBittorrent
            // downloadStatus & ETA stay fresh even on Jellyseerr builds that only populate them on detail endpoints.
            for (req in list.take(15)) {
                val tmdbId = req.media?.tmdbId ?: 0
                if (tmdbId <= 0) continue
                val mediaType = req.media?.mediaType?.takeIf { it.isNotBlank() } ?: req.type
                val key = "${mediaType}_$tmdbId"
                val hasInlineDownload = req.media?.downloadStatus.orEmpty().isNotEmpty() ||
                    req.media?.downloadStatus4k.orEmpty().isNotEmpty()
                val isCompleted = req.media?.status == 5
                val needsDetail = !existing.containsKey(key) || (!isCompleted && !hasInlineDownload)
                if (needsDetail) {
                    runCatching {
                        if (mediaType == "tv") api.getTvDetail(tmdbId) else api.getMovieDetail(tmdbId)
                    }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                        .onSuccess { detail ->
                            existing[key] = detail
                            changed = true
                        }
                }
            }
            if (changed) {
                _cachedRequestDetails.value = existing.toMap()
            }
        }
        list
    }

    companion object {
        fun detailKey(mediaType: String, tmdbId: Int): String = "${mediaType}_$tmdbId"

        fun extractSessionCookie(setCookies: List<String>): String {
            return setCookies
                .map { it.substringBefore(";").trim() }
                .filter { it.contains("=") }
                .joinToString("; ")
        }
    }
}
