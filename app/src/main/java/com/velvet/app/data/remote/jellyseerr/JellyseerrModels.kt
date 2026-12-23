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
data class JellyseerrDownloadStatus(
    val externalId: Int? = null,
    val mediaType: String? = null,
    val size: Double = 0.0,
    val sizeLeft: Double = 0.0,
    val status: String = "",
    val timeLeft: String? = null,
    val estimatedCompletionTime: String? = null,
    val title: String? = null,
) {
    val progressFraction: Float
        get() = when {
            size > 0.0 -> ((size - sizeLeft) / size).toFloat().coerceIn(0f, 1f)
            status.equals("completed", ignoreCase = true) -> 1f
            else -> 0f
        }
}

enum class QueueDownloadState(val label: String, val sortPriority: Int) {
    DOWNLOADING("Download em andamento", 0),
    QUEUED("Na fila", 1),
    COMPLETED("Concluído", 2),
}

object JellyseerrDownloadFormatter {
    fun formatEta(
        timeLeft: String?,
        estimatedCompletionTime: String?,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): String? {
        parseTimeLeftSeconds(timeLeft)?.let { secs ->
            if (secs > 0L) return formatSeconds(secs)
        }
        if (!estimatedCompletionTime.isNullOrBlank()) {
            val targetMs = runCatching {
                java.time.Instant.parse(estimatedCompletionTime.trim()).toEpochMilli()
            }.getOrNull()
            if (targetMs != null) {
                val diffSec = ((targetMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
                if (diffSec > 0L) return formatSeconds(diffSec)
            }
        }
        return null
    }

    fun parseTimeLeftSeconds(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null
        // Supports "HH:MM:SS" and "d.HH:MM:SS" (Radarr/Sonarr/qBittorrent format)
        val dayParts = clean.split(".")
        val days: Long
        val hmsPart: String
        if (dayParts.size == 2 && !dayParts[0].contains(":")) {
            days = dayParts[0].toLongOrNull() ?: return null
            hmsPart = dayParts[1]
        } else {
            days = 0L
            hmsPart = clean.substringBefore(".")
        }
        val parts = hmsPart.split(":")
        if (parts.size != 3) return null
        val h = parts[0].toLongOrNull() ?: return null
        val m = parts[1].toLongOrNull() ?: return null
        val s = parts[2].toLongOrNull() ?: return null
        return days * 86_400L + h * 3_600L + m * 60L + s
    }

    private fun formatSeconds(totalSeconds: Long): String {
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val mins = (totalSeconds % 3_600L) / 60L
        val secs = totalSeconds % 60L
        return when {
            days > 0L -> if (hours > 0L) "~${days}d ${hours}h restantes" else "~${days}d restantes"
            hours > 0L -> if (mins > 0L) "~${hours}h ${mins}min restantes" else "~${hours}h restantes"
            mins > 0L -> "~${mins} min restantes"
            else -> "~${secs}s restantes"
        }
    }

    fun formatSizeProgress(size: Double, sizeLeft: Double): String? {
        if (size <= 0.0) return null
        val downloaded = (size - sizeLeft).coerceIn(0.0, size)
        return "${formatBytes(downloaded)} / ${formatBytes(size)}"
    }

    private fun formatBytes(bytes: Double): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        if (gb >= 1.0) return String.format(java.util.Locale.US, "%.1f GB", gb)
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.0f MB", mb.coerceAtLeast(0.0))
    }
}

@Serializable
data class JellyseerrMediaInfo(
    val id: Int? = null,
    val tmdbId: Int? = null,
    val status: Int? = null, // 1=UNKNOWN, 2=PENDING, 3=PROCESSING, 4=PARTIALLY_AVAILABLE, 5=AVAILABLE
    val status4k: Int? = null,
    val downloadStatus: List<JellyseerrDownloadStatus> = emptyList(),
    val downloadStatus4k: List<JellyseerrDownloadStatus> = emptyList(),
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
            status == 3 -> "Recusado"
            else -> resolveQueueState().label
        }

    fun resolveActiveDownload(detail: JellyseerrMediaDetail? = null): JellyseerrDownloadStatus? {
        val primaryList = if (is4k) {
            media?.downloadStatus4k.orEmpty().ifEmpty { detail?.mediaInfo?.downloadStatus4k.orEmpty() }
        } else {
            media?.downloadStatus.orEmpty().ifEmpty { detail?.mediaInfo?.downloadStatus.orEmpty() }
        }
        val fallbackList = if (primaryList.isNotEmpty()) {
            primaryList
        } else {
            media?.downloadStatus.orEmpty()
                .ifEmpty { media?.downloadStatus4k.orEmpty() }
                .ifEmpty { detail?.mediaInfo?.downloadStatus.orEmpty() }
                .ifEmpty { detail?.mediaInfo?.downloadStatus4k.orEmpty() }
        }
        return fallbackList.firstOrNull {
            it.status.equals("downloading", ignoreCase = true) ||
                it.status.equals("importing", ignoreCase = true) ||
                (it.size > 0.0 && it.sizeLeft > 0.0 && it.sizeLeft < it.size)
        } ?: fallbackList.firstOrNull()
    }

    fun resolveQueueState(detail: JellyseerrMediaDetail? = null): QueueDownloadState {
        val mediaStatus = if (is4k) {
            media?.status4k ?: detail?.mediaInfo?.status4k ?: media?.status ?: detail?.mediaInfo?.status
        } else {
            media?.status ?: detail?.mediaInfo?.status
        }
        if (mediaStatus == 5) return QueueDownloadState.COMPLETED

        val dl = resolveActiveDownload(detail)
        if (dl != null) {
            val st = dl.status.lowercase()
            if (st == "completed" || (dl.size > 0.0 && dl.sizeLeft <= 0.0)) {
                return QueueDownloadState.COMPLETED
            }
            val isQueuedStatus = st in setOf("queued", "delay", "paused", "warning")
            val hasStartedBytes = dl.size > 0.0 && dl.sizeLeft < dl.size
            if (st == "downloading" || st == "importing" || (!isQueuedStatus && (hasStartedBytes || !dl.timeLeft.isNullOrBlank()))) {
                return QueueDownloadState.DOWNLOADING
            }
        }
        return QueueDownloadState.QUEUED
    }

    fun resolveProgressFraction(detail: JellyseerrMediaDetail? = null): Float? {
        return when (resolveQueueState(detail)) {
            QueueDownloadState.COMPLETED -> 1f
            QueueDownloadState.QUEUED -> 0f
            QueueDownloadState.DOWNLOADING -> {
                val dl = resolveActiveDownload(detail)
                if (dl != null && dl.size > 0.0) dl.progressFraction else null
            }
        }
    }

    fun resolveEtaLabel(detail: JellyseerrMediaDetail? = null, nowEpochMs: Long = System.currentTimeMillis()): String? {
        if (resolveQueueState(detail) != QueueDownloadState.DOWNLOADING) return null
        val dl = resolveActiveDownload(detail) ?: return null
        return JellyseerrDownloadFormatter.formatEta(dl.timeLeft, dl.estimatedCompletionTime, nowEpochMs)
    }
}

@Serializable
data class JellyseerrRequestMedia(
    val id: Int = 0,
    val tmdbId: Int = 0,
    val status: Int = 1,
    val status4k: Int? = null,
    val mediaType: String = "movie",
    @SerialName("externalServiceSlug") val slug: String? = null,
    val downloadStatus: List<JellyseerrDownloadStatus> = emptyList(),
    val downloadStatus4k: List<JellyseerrDownloadStatus> = emptyList(),
)
