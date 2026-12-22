package com.velvet.app.di

import android.content.Context
import androidx.room.Room
import com.velvet.app.data.local.PreferencesStore
import com.velvet.app.data.local.VelvetDatabase
import com.velvet.app.data.repository.DownloadRepository
import com.velvet.app.data.repository.JellyfinRepository
import com.velvet.app.data.repository.JellyseerrRepository
import com.velvet.app.data.update.AppUpdateManager
import kotlinx.serialization.json.Json

class VelvetContainer(context: Context) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        explicitNulls = false
    }

    val preferencesStore: PreferencesStore = PreferencesStore(context)

    val database: VelvetDatabase = Room.databaseBuilder(
        context,
        VelvetDatabase::class.java,
        "velvet_database.db",
    ).build()

    val jellyfinRepository: JellyfinRepository = JellyfinRepository(
        prefs = preferencesStore,
        serverAccountDao = database.serverAccountDao(),
        json = json,
    )

    val jellyseerrRepository: JellyseerrRepository = JellyseerrRepository(
        prefs = preferencesStore,
        json = json,
    )

    val downloadRepository: DownloadRepository = DownloadRepository(
        context = context,
        downloadDao = database.downloadDao(),
        prefs = preferencesStore,
    )

    val appUpdateManager: AppUpdateManager = AppUpdateManager(json = json)
}
