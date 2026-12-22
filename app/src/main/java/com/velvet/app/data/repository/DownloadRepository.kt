package com.velvet.app.data.repository

import android.content.Context
import android.os.StatFs
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.velvet.app.data.download.MediaDownloadWorker
import com.velvet.app.data.local.DownloadDao
import com.velvet.app.data.local.DownloadEntity
import com.velvet.app.data.local.DownloadStatus
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.remote.jellyfin.BaseItemDto
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

data class StorageStats(
    val totalDeviceBytes: Long,
    val usedDeviceBytes: Long,
    val appDownloadsBytes: Long,
    val appCacheBytes: Long,
) {
    val appTotalBytes: Long get() = appDownloadsBytes + appCacheBytes
    val appFraction: Float
        get() = if (totalDeviceBytes > 0L) (appTotalBytes.toFloat() / totalDeviceBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val otherUsedFraction: Float
        get() = if (totalDeviceBytes > 0L) {
            ((usedDeviceBytes - appTotalBytes).coerceAtLeast(0L).toFloat() / totalDeviceBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

class DownloadRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val prefs: PreferencesStore,
) {
    private val workManager: WorkManager = WorkManager.getInstance(context)

    val allDownloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeAll()

    fun observeDownload(itemId: String): Flow<DownloadEntity?> = downloadDao.observeById(itemId)

    suspend fun getCompletedDownload(itemId: String): DownloadEntity? {
        val entity = downloadDao.getById(itemId) ?: return null
        return if (entity.downloadStatus == DownloadStatus.COMPLETED && File(entity.localFilePath).exists()) {
            entity
        } else {
            null
        }
    }

    suspend fun startDownload(item: BaseItemDto): Result<Unit> = runCatching {
        val session = prefs.currentSession()
        require(session.isAuthenticated) { "Faça login no Jellyfin para baixar" }

        val dir = File(context.filesDir, "downloads").apply { mkdirs() }
        val ext = if (session.downloadQualityMbps > 0) "mp4" else {
            item.mediaSources.firstOrNull()?.container?.substringBefore(",")?.takeIf { it.isNotBlank() } ?: "mkv"
        }
        val targetFile = File(dir, "${item.id}.$ext")

        val downloadUrl = JellyfinUrlBuilder.downloadUrl(
            serverUrl = session.serverUrl,
            itemId = item.id,
            accessToken = session.accessToken,
            maxBitrateMbps = session.downloadQualityMbps,
        )

        val subtitle = when (item.type) {
            "Episode" -> listOfNotNull(item.seriesName, item.episodeCode).joinToString(" · ")
            else -> listOfNotNull(item.productionYear?.toString(), item.runtimeMinutes?.let { "${it} min" }).joinToString(" · ")
        }

        val entity = DownloadEntity(
            itemId = item.id,
            title = item.name,
            subtitle = subtitle,
            mediaType = item.type,
            posterUrl = JellyfinUrlBuilder.posterImage(session.serverUrl, item),
            backdropUrl = JellyfinUrlBuilder.backdropImage(session.serverUrl, item),
            downloadUrl = downloadUrl,
            localFilePath = targetFile.absolutePath,
            status = DownloadStatus.QUEUED.name,
            progress = 0f,
            totalBytes = item.mediaSources.firstOrNull()?.size ?: 0L,
            runtimeTicks = item.runTimeTicks ?: 0L,
        )
        downloadDao.upsert(entity)

        enqueueWorker(item.id, wifiOnly = session.downloadWifiOnly)
    }

    suspend fun cancelOrDelete(itemId: String) {
        workManager.cancelUniqueWork(MediaDownloadWorker.workName(itemId))
        val existing = downloadDao.getById(itemId)
        if (existing != null) {
            runCatching { File(existing.localFilePath).delete() }
        }
        downloadDao.deleteById(itemId)
    }

    suspend fun retry(itemId: String) {
        val existing = downloadDao.getById(itemId) ?: return
        val session = prefs.currentSession()
        downloadDao.upsert(
            existing.copy(
                status = DownloadStatus.QUEUED.name,
                progress = 0f,
                downloadedBytes = 0L,
                errorMessage = null,
            ),
        )
        enqueueWorker(itemId, wifiOnly = session.downloadWifiOnly)
    }

    private fun enqueueWorker(itemId: String, wifiOnly: Boolean) {
        val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val workRequest = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setInputData(Data.Builder().putString(MediaDownloadWorker.KEY_ITEM_ID, itemId).build())
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(networkType)
                    .build(),
            )
            .build()

        workManager.enqueueUniqueWork(
            MediaDownloadWorker.workName(itemId),
            ExistingWorkPolicy.REPLACE,
            workRequest,
        )
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val stat = StatFs(context.filesDir.absolutePath)
        val total = stat.totalBytes
        val avail = stat.availableBytes
        val used = (total - avail).coerceAtLeast(0L)
        val downloadsSize = dirSize(File(context.filesDir, "downloads"))
        val cacheSize = dirSize(context.cacheDir)
        StorageStats(
            totalDeviceBytes = total,
            usedDeviceBytes = used,
            appDownloadsBytes = downloadsSize,
            appCacheBytes = cacheSize,
        )
    }

    suspend fun clearCaches(): Long = withContext(Dispatchers.IO) {
        val before = dirSize(context.cacheDir)
        runCatching {
            File(context.cacheDir, "velvet_image_cache").deleteRecursively()
            File(context.cacheDir, "updates").deleteRecursively()
        }
        before
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}
