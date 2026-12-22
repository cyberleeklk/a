package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_anime")
data class CachedAnimeEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val nativeTitle: String,
    val synopsis: String,
    val coverUrl: String,
    val bannerUrl: String,
    val genresCsv: String,
    val studiosCsv: String,
    val format: String,
    val status: String,
    val seasonYear: Int,
    val episodes: Int,
    val score: Int,
    val popularity: Int,
    val bucket: String,
    val cachedAtMs: Long,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestampMs: Long,
)

@Entity(tableName = "offline_downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val sourceUrl: String,
    val quality: String,
    val licenseLabel: String,
    val systemDownloadId: Long,
    val localFileUri: String?,
    val status: String, // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED
    val progressPct: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val expiresAtMs: Long,
    val createdAtMs: Long,
)

@Dao
interface DeathAnimeDao {
    @Query("SELECT * FROM cached_anime WHERE bucket = :bucket ORDER BY popularity DESC")
    suspend fun getByBucket(bucket: String): List<CachedAnimeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnime(items: List<CachedAnimeEntity>)

    @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM offline_downloads ORDER BY createdAtMs DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadEntity)

    @Query("UPDATE offline_downloads SET status = :status, progressPct = :progress, bytesDownloaded = :downloaded, totalBytes = :total, localFileUri = :localUri WHERE id = :id")
    suspend fun updateDownloadProgress(
        id: String,
        status: String,
        progress: Int,
        downloaded: Long,
        total: Long,
        localUri: String?,
    )

    @Query("DELETE FROM offline_downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)
}

@Database(
    entities = [CachedAnimeEntity::class, SearchHistoryEntity::class, DownloadEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DeathAnimeDatabase : RoomDatabase() {
    abstract fun dao(): DeathAnimeDao

    companion object {
        @Volatile
        private var instance: DeathAnimeDatabase? = null

        fun getInstance(context: Context): DeathAnimeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeathAnimeDatabase::class.java,
                    "death_anime_cache.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
