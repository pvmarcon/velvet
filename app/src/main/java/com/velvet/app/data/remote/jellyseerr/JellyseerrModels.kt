package com.velvet.app.data.remote.jellyseerr

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JellyseerrStatusResponse(
    val version: String = "",
    val commitTag: String? = null,
    val updateAvailable: Boolean = false,
)

@Serializable
data class JellyseerrJellyfinLoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class JellyseerrLocalLoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class JellyseerrUser(
    val id: Int = 0,
    val email: String? = null,
    val displayName: String? = null,
    val jellyfinUsername: String? = null,
    val username: String? = null,
    val avatar: String? = null,
    val permissions: Long = 0L,
) {
    val bestName: String
        get() = displayName?.takeIf { it.isNotBlank() }
            ?: jellyfinUsername?.takeIf { it.isNotBlank() }
            ?: username?.takeIf { it.isNotBlank() }
            ?: email.orEmpty().ifBlank { "Usuário" }
}

@Serializable
data class JellyseerrPagedResponse<T>(
    val page: Int = 1,
    val totalPages: Int = 1,
    val totalResults: Int = 0,
    val results: List<T> = emptyList(),
)

@Serializable
data class JellyseerrMediaItem(
    val id: Int = 0,
    val mediaType: String? = null, // "movie" or "tv"
    val title: String? = null,
    val name: String? = null,
    val originalTitle: String? = null,
    val originalName: String? = null,
    val overview: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String? = null,
    val firstAirDate: String? = null,
    val voteAverage: Double? = null,
    val mediaInfo: JellyseerrMediaInfo? = null,
) {
    val displayTitle: String
        get() = title ?: name ?: originalTitle ?: originalName ?: "Sem título"

    val year: String?
        get() = (releaseDate ?: firstAirDate)?.take(4)?.takeIf { it.length == 4 }

    val resolvedMediaType: String
        get() = mediaType ?: if (name != null || firstAirDate != null) "tv" else "movie"

    val posterFullUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropFullUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w1280$it" }

    val availabilityLabel: String?
        get() = mediaInfo?.statusLabel
}

@Serializable
data class JellyseerrMediaInfo(
    val id: Int? = null,
    val tmdbId: Int? = null,
    val status: Int? = null, // 1=UNKNOWN, 2=PENDING, 3=PROCESSING, 4=PARTIALLY_AVAILABLE, 5=AVAILABLE
    val status4k: Int? = null,
) {
    val statusLabel: String?
        get() = when (status) {
            2 -> "Pendente"
            3 -> "Baixando"
            4 -> "Parcial"
            5 -> "Disponível"
            else -> null
        }

    val isAvailableOrRequested: Boolean
        get() = status in listOf(2, 3, 4, 5)
}

@Serializable
data class JellyseerrMediaDetail(
    val id: Int = 0,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String? = null,
    val firstAirDate: String? = null,
    val voteAverage: Double? = null,
    val runtime: Int? = null,
    val numberOfSeasons: Int? = null,
    val genres: List<JellyseerrGenre> = emptyList(),
    val seasons: List<JellyseerrSeason> = emptyList(),
    val mediaInfo: JellyseerrMediaInfo? = null,
) {
    val displayTitle: String
        get() = title ?: name ?: "Detalhes"

    val year: String?
        get() = (releaseDate ?: firstAirDate)?.take(4)

    val posterFullUrl: String?
        get() = posterPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w500$it" }

    val backdropFullUrl: String?
        get() = backdropPath?.takeIf { it.isNotBlank() }?.let { "https://image.tmdb.org/t/p/w1280$it" }
}

@Serializable
data class JellyseerrGenre(
    val id: Int = 0,
    val name: String = "",
)

@Serializable
data class JellyseerrSeason(
    val id: Int = 0,
    val seasonNumber: Int = 0,
    val name: String? = null,
    val episodeCount: Int? = null,
)

@Serializable
data class JellyseerrCreateRequest(
    val mediaType: String, // "movie" or "tv"
    val mediaId: Int,
    val is4k: Boolean = false,
    val seasons: List<Int>? = null,
)

@Serializable
data class JellyseerrRequestListResponse(
    val pageInfo: JellyseerrPageInfo? = null,
    val results: List<JellyseerrRequestRecord> = emptyList(),
)

@Serializable
data class JellyseerrPageInfo(
    val pages: Int = 1,
    val pageSize: Int = 20,
    val results: Int = 0,
    val page: Int = 1,
)

@Serializable
data class JellyseerrRequestRecord(
    val id: Int = 0,
    val status: Int = 1, // 1=PENDING_APPROVAL, 2=APPROVED, 3=DECLINED
    val type: String = "movie",
    val is4k: Boolean = false,
    val createdAt: String? = null,
    val media: JellyseerrRequestMedia? = null,
    val requestedBy: JellyseerrUser? = null,
) {
    val statusBadge: String
        get() = when {
            media?.status == 5 -> "Disponível"
            media?.status == 4 -> "Parcial"
            media?.status == 3 -> "Processando"
            status == 2 -> "Aprovado"
            status == 3 -> "Recusado"
            else -> "Pendente"
        }
}

@Serializable
data class JellyseerrRequestMedia(
    val id: Int = 0,
    val tmdbId: Int = 0,
    val status: Int = 1,
    val mediaType: String = "movie",
    @SerialName("externalServiceSlug") val slug: String? = null,
)
