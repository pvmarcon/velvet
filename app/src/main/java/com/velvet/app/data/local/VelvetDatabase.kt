package com.velvet.app.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val itemId: String,
    val title: String,
    val subtitle: String,
    val mediaType: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val downloadUrl: String,
    val localFilePath: String,
    val status: String = DownloadStatus.QUEUED.name,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val runtimeTicks: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val downloadStatus: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED)
}

@Entity(tableName = "server_accounts")
data class ServerAccountEntity(
    @PrimaryKey val key: String, // "$serverUrl|$userId"
    val serverUrl: String,
    val serverName: String,
    val userId: String,
    val username: String,
    val accessToken: String,
    val lastUsedAt: Long = System.currentTimeMillis(),
)

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE itemId = :itemId LIMIT 1")
    fun observeById(itemId: String): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE itemId = :itemId LIMIT 1")
    suspend fun getById(itemId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, progress = :progress, downloadedBytes = :downloaded, totalBytes = :total, errorMessage = :error WHERE itemId = :itemId")
    suspend fun updateProgress(
        itemId: String,
        status: String,
        progress: Float,
        downloaded: Long,
        total: Long,
        error: String? = null,
    )

    @Query("DELETE FROM downloads WHERE itemId = :itemId")
    suspend fun deleteById(itemId: String)
}

@Dao
interface ServerAccountDao {
    @Query("SELECT * FROM server_accounts ORDER BY lastUsedAt DESC")
    fun observeAll(): Flow<List<ServerAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: ServerAccountEntity)

    @Query("DELETE FROM server_accounts WHERE `key` = :key")
    suspend fun delete(key: String)
}

@Database(
    entities = [DownloadEntity::class, ServerAccountEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class VelvetDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun serverAccountDao(): ServerAccountDao
}
