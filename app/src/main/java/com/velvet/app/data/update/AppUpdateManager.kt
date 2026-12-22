package com.velvet.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.velvet.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList(),
)

@Serializable
data class GitHubReleaseAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val releasePageUrl: String,
    val apkSizeBytes: Long,
)

sealed class UpdateInstallResult {
    data object InstallerLaunched : UpdateInstallResult()
    data object NeedsInstallPermission : UpdateInstallResult()
    data class Error(val message: String) : UpdateInstallResult()
}

class AppUpdateManager(
    private val json: Json,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Velvet-Android/${currentVersion}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("GitHub Releases retornou HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val releases = json.decodeFromString<List<GitHubReleaseDto>>(body)
                findBestUpdate(releases, currentVersion)
            }
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit,
    ): UpdateInstallResult = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(permIntent)
                return@withContext UpdateInstallResult.NeedsInstallPermission
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "velvet-${update.latestVersion}.apk")
            if (apkFile.exists()) apkFile.delete()

            val request = Request.Builder()
                .url(update.apkDownloadUrl)
                .header("User-Agent", "Velvet-Android/${update.currentVersion}")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateInstallResult.Error("Falha ao baixar APK (HTTP ${response.code})")
                }
                val body = response.body ?: return@withContext UpdateInstallResult.Error("Resposta vazia ao baixar APK")
                val total = body.contentLength().takeIf { it > 0L } ?: update.apkSizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            onProgress(1f)
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            UpdateInstallResult.InstallerLaunched
        } catch (e: Exception) {
            UpdateInstallResult.Error(e.message ?: "Erro ao instalar atualização")
        }
    }

    companion object {
        private const val RELEASES_API_URL = "https://api.github.com/repos/pvmarcon/velvet/releases?per_page=10"
        private val SEMVER_REGEX = Regex("""(\d+\.\d+\.\d+)""")

        fun extractVersion(release: GitHubReleaseDto): String? {
            val releaseAsset = release.assets.firstOrNull {
                it.name.endsWith("-release.apk", ignoreCase = true)
            } ?: release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true)
            }
            return SEMVER_REGEX.find(release.tagName)?.groupValues?.get(1)
                ?: releaseAsset?.let { SEMVER_REGEX.find(it.name)?.groupValues?.get(1) }
                ?: SEMVER_REGEX.find(release.name)?.groupValues?.get(1)
        }

        fun parseVersionParts(version: String): List<Int> {
            val clean = SEMVER_REGEX.find(version)?.groupValues?.get(1)
                ?: version.removePrefix("v").substringBefore("-")
            return clean.split(".").map { it.toIntOrNull() ?: 0 }
        }

        fun isNewerVersion(remote: String, current: String): Boolean {
            val r = parseVersionParts(remote)
            val c = parseVersionParts(current)
            val maxLen = maxOf(r.size, c.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val cv = c.getOrElse(i) { 0 }
                if (rv != cv) return rv > cv
            }
            return false
        }

        fun findBestUpdate(
            releases: List<GitHubReleaseDto>,
            currentVersion: String,
        ): AppUpdateInfo? {
            val candidates = releases
                .filterNot { it.draft }
                .mapNotNull { release ->
                    val version = extractVersion(release) ?: return@mapNotNull null
                    val apkAsset = release.assets.firstOrNull {
                        it.name.endsWith("-release.apk", ignoreCase = true)
                    } ?: release.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true)
                    } ?: return@mapNotNull null

                    if (!isNewerVersion(version, currentVersion)) return@mapNotNull null
                    AppUpdateInfo(
                        latestVersion = version,
                        currentVersion = currentVersion.substringBefore("-"),
                        releaseNotes = release.body.trim(),
                        apkDownloadUrl = apkAsset.downloadUrl,
                        releasePageUrl = release.htmlUrl,
                        apkSizeBytes = apkAsset.size,
                    )
                }

            return candidates.maxWithOrNull { a, b ->
                when {
                    isNewerVersion(a.latestVersion, b.latestVersion) -> 1
                    isNewerVersion(b.latestVersion, a.latestVersion) -> -1
                    else -> 0
                }
            }
        }
    }
}
