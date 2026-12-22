package com.velvet.app.data.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.velvet.app.VelvetApplication
import com.velvet.app.data.local.DownloadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class MediaDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val itemId = inputData.getString(KEY_ITEM_ID) ?: return@withContext Result.failure()
        val container = (applicationContext as VelvetApplication).container
        val dao = container.database.downloadDao()
        val record = dao.getById(itemId) ?: return@withContext Result.failure()

        val targetFile = File(record.localFilePath)
        targetFile.parentFile?.mkdirs()

        try {
            dao.updateProgress(
                itemId = itemId,
                status = DownloadStatus.DOWNLOADING.name,
                progress = 0f,
                downloaded = 0L,
                total = record.totalBytes,
            )

            val client = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder()
                .url(record.downloadUrl)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    dao.updateProgress(
                        itemId = itemId,
                        status = DownloadStatus.FAILED.name,
                        progress = 0f,
                        downloaded = 0L,
                        total = 0L,
                        error = "Erro HTTP ${response.code}",
                    )
                    return@withContext Result.failure()
                }

                val body = response.body ?: return@withContext Result.failure()
                val totalBytes = body.contentLength().coerceAtLeast(0L)
                var downloadedBytes = 0L
                var lastUpdateMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (isStopped) {
                                throw CancellationException("Download cancelado")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val now = System.currentTimeMillis()
                            if (now - lastUpdateMs >= 450L) {
                                lastUpdateMs = now
                                val progress = if (totalBytes > 0L) {
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                } else {
                                    0f
                                }
                                dao.updateProgress(
                                    itemId = itemId,
                                    status = DownloadStatus.DOWNLOADING.name,
                                    progress = progress,
                                    downloaded = downloadedBytes,
                                    total = totalBytes,
                                )
                            }
                        }
                        output.flush()
                    }
                }

                dao.updateProgress(
                    itemId = itemId,
                    status = DownloadStatus.COMPLETED.name,
                    progress = 1f,
                    downloaded = downloadedBytes,
                    total = if (totalBytes > 0L) totalBytes else downloadedBytes,
                )
            }

            Result.success()
        } catch (ce: CancellationException) {
            targetFile.delete()
            dao.updateProgress(
                itemId = itemId,
                status = DownloadStatus.CANCELLED.name,
                progress = 0f,
                downloaded = 0L,
                total = 0L,
                error = "Cancelado",
            )
            Result.failure()
        } catch (e: Exception) {
            targetFile.delete()
            dao.updateProgress(
                itemId = itemId,
                status = DownloadStatus.FAILED.name,
                progress = 0f,
                downloaded = 0L,
                total = 0L,
                error = e.message ?: "Erro no download",
            )
            Result.failure()
        }
    }

    companion object {
        const val KEY_ITEM_ID = "item_id"
        fun workName(itemId: String): String = "velvet_download_$itemId"
    }
}
