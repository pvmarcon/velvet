package com.velvet.app.ui.screens.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Parcelable
import androidx.core.content.FileProvider
import com.velvet.app.data.local.VelvetSessionState
import com.velvet.app.data.remote.jellyfin.JellyfinUrlBuilder
import com.velvet.app.data.remote.jellyfin.MediaSourceInfo
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import java.io.File

enum class ExternalPlayerTarget(val id: String, val label: String) {
    INTERNAL("internal", "Velvet"),
    VLC("vlc", "VLC"),
    MX_PLAYER("mxplayer", "MX Player"),
    CHOOSER("chooser", "Outro app");

    companion object {
        fun fromId(id: String?): ExternalPlayerTarget =
            entries.firstOrNull { it.id == id } ?: INTERNAL
    }
}

object ExternalPlayerLauncher {
    const val PKG_VLC = "org.videolan.vlc"
    const val PKG_MX_PRO = "com.mxtech.videoplayer.pro"
    const val PKG_MX_FREE = "com.mxtech.videoplayer.ad"

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    fun resolveMxPlayerPackage(context: Context): String? {
        return when {
            isPackageInstalled(context, PKG_MX_PRO) -> PKG_MX_PRO
            isPackageInstalled(context, PKG_MX_FREE) -> PKG_MX_FREE
            else -> null
        }
    }

    fun buildExternalSubtitleSrtUrl(
        serverUrl: String,
        itemId: String,
        mediaSourceId: String,
        subIndex: Int,
        accessToken: String,
    ): String {
        val base = serverUrl.trimEnd('/')
        return "$base/Videos/$itemId/$mediaSourceId/Subtitles/$subIndex/0/Stream.srt?api_key=$accessToken"
    }

    fun buildPlayerIntent(
        context: Context,
        target: ExternalPlayerTarget,
        streamUri: Uri,
        title: String,
        positionMs: Long = 0L,
        externalSubtitleUri: Uri? = null,
        externalSubtitleName: String? = null,
        isLocalFile: Boolean = false,
    ): Result<Intent> {
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(streamUri, "video/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (isLocalFile) {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            putExtra("title", title)
        }

        return when (target) {
            ExternalPlayerTarget.VLC -> {
                if (!isPackageInstalled(context, PKG_VLC)) {
                    return Result.failure(IllegalStateException("VLC não está instalado neste dispositivo."))
                }
                baseIntent.setPackage(PKG_VLC)
                if (positionMs > 0L) {
                    baseIntent.putExtra("position", positionMs)
                }
                if (externalSubtitleUri != null) {
                    baseIntent.putExtra("subtitles_location", externalSubtitleUri)
                }
                Result.success(baseIntent)
            }

            ExternalPlayerTarget.MX_PLAYER -> {
                val mxPkg = resolveMxPlayerPackage(context)
                    ?: return Result.failure(IllegalStateException("MX Player não está instalado neste dispositivo."))
                baseIntent.setPackage(mxPkg)
                if (positionMs > 0L) {
                    baseIntent.putExtra("position", positionMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                }
                if (externalSubtitleUri != null) {
                    baseIntent.putExtra("subs", arrayOf<Parcelable>(externalSubtitleUri))
                    baseIntent.putExtra("subs.name", arrayOf(externalSubtitleName ?: "Legenda"))
                }
                baseIntent.putExtra("return_result", true)
                Result.success(baseIntent)
            }

            ExternalPlayerTarget.CHOOSER -> {
                if (positionMs > 0L) {
                    baseIntent.putExtra("position", positionMs)
                }
                if (externalSubtitleUri != null) {
                    baseIntent.putExtra("subtitles_location", externalSubtitleUri)
                    baseIntent.putExtra("subs", arrayOf<Parcelable>(externalSubtitleUri))
                }
                val chooser = Intent.createChooser(baseIntent, "Reproduzir \"$title\" com...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                Result.success(chooser)
            }

            ExternalPlayerTarget.INTERNAL -> {
                Result.failure(IllegalArgumentException("Use o player interno do Velvet"))
            }
        }
    }

    /**
     * Resolves the item's DirectPlay stream URL (or local offline download URI) plus any external
     * subtitle sidecar, then launches VLC, MX Player, or the Android chooser.
     */
    suspend fun launchForItem(
        context: Context,
        target: ExternalPlayerTarget,
        itemId: String,
        jellyfinRepository: JellyfinRepository,
        downloadRepository: DownloadRepository,
        session: VelvetSessionState,
        overridePositionMs: Long? = null,
    ): Result<Unit> = runCatching {
        val offline = downloadRepository.getCompletedDownload(itemId)
        if (offline != null) {
            val file = File(offline.localFilePath)
            require(file.exists()) { "Arquivo offline não encontrado." }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = buildPlayerIntent(
                context = context,
                target = target,
                streamUri = uri,
                title = offline.title,
                positionMs = overridePositionMs ?: 0L,
                isLocalFile = true,
            ).getOrThrow()
            context.startActivity(intent)
            return@runCatching
        }

        val detail = jellyfinRepository.getItemDetail(itemId).getOrNull()
        val title = detail?.name ?: "Velvet"
        val resumeMs = overridePositionMs
            ?: ((detail?.userData?.playbackPositionTicks ?: 0L) / 10_000L).coerceAtLeast(0L)

        val pbInfo = jellyfinRepository.getPlaybackInfo(itemId, resumeMs * 10_000L).getOrNull()
        val source: MediaSourceInfo? = pbInfo?.mediaSources?.firstOrNull()
        val mediaSourceId = source?.id ?: itemId

        val directUrl = JellyfinUrlBuilder.directStreamUrl(
            serverUrl = session.serverUrl,
            itemId = itemId,
            mediaSourceId = mediaSourceId,
            accessToken = session.accessToken,
        )

        // Attach external subtitle (.srt) if the resolved preferred subtitle is external
        // (embedded MKV subtitles are read natively by VLC and MX Player in 0 ms!).
        val resolvedSub = AudioCapabilityHelper.resolveSubtitleStream(
            source = source,
            requestedIndex = null,
            preferredLanguage = session.preferredSubtitleLang,
            mode = session.subtitleMode,
        )
        val externalSubUri = resolvedSub?.takeIf { it.isExternal }?.let { sub ->
            Uri.parse(
                buildExternalSubtitleSrtUrl(
                    serverUrl = session.serverUrl,
                    itemId = itemId,
                    mediaSourceId = mediaSourceId,
                    subIndex = sub.index,
                    accessToken = session.accessToken,
                ),
            )
        }

        val intent = buildPlayerIntent(
            context = context,
            target = target,
            streamUri = Uri.parse(directUrl),
            title = title,
            positionMs = resumeMs,
            externalSubtitleUri = externalSubUri,
            externalSubtitleName = resolvedSub?.friendlyLabel,
            isLocalFile = false,
        ).getOrThrow()
        context.startActivity(intent)
    }
}
