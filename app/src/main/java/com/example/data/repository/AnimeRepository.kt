package com.example.data.repository

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import com.example.data.local.CachedAnimeEntity
import com.example.data.local.DeathAnimeDao
import com.example.data.local.DownloadEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.AiringScheduleItem
import com.example.data.model.AnimeFeedBundle
import com.example.data.model.AnimeTitle
import com.example.data.model.ExploreFilters
import com.example.data.remote.AnimeMetadataClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AnimeRepository(
    private val context: Context,
    private val api: AnimeMetadataClient = AnimeMetadataClient(),
    private val dao: DeathAnimeDao,
) {
    suspend fun loadHomeFeeds(): Result<AnimeFeedBundle> = try {
        val bundle = api.fetchHomeFeeds()
        cacheBundle(bundle)
        Result.success(bundle)
    } catch (e: Exception) {
        val cached = loadCachedBundle()
        if (cached.trending.isNotEmpty() || cached.popular.isNotEmpty()) {
            Result.success(cached)
        } else {
            Result.failure(e)
        }
    }

    suspend fun searchAnime(query: String, filters: ExploreFilters = ExploreFilters()): Result<List<AnimeTitle>> = try {
        if (query.isNotBlank()) {
            dao.upsertSearch(SearchHistoryEntity(query = query.trim(), timestampMs = System.currentTimeMillis()))
        }
        val items = api.searchAnime(query = query, filters = filters)
        Result.success(items)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun loadAnimeDetails(animeId: Int): Result<AnimeTitle> = try {
        Result.success(api.fetchAnimeDetails(animeId))
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun loadAiringSchedule(daysAhead: Int = 7): Result<List<AiringScheduleItem>> = try {
        val nowSec = System.currentTimeMillis() / 1000L
        val endSec = nowSec + daysAhead * 86_400L
        Result.success(api.fetchAiringSchedule(nowSec, endSec))
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeSearchHistory(): Flow<List<String>> =
        dao.observeSearchHistory().map { list -> list.map { it.query } }

    suspend fun clearSearchHistory() {
        dao.clearSearchHistory()
    }

    fun observeDownloads(): Flow<List<DownloadEntity>> = dao.observeDownloads()

    /**
     * Enqueues a genuine Android DownloadManager job for an explicitly authorized downloadable MP4 URL.
     */
    suspend fun enqueueAuthorizedDownload(
        id: String,
        title: String,
        subtitle: String,
        url: String,
        quality: String,
        licenseLabel: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(url.startsWith("https://")) { "Only HTTPS authorized media URLs can be downloaded." }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(48)
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(title)
                .setDescription(licenseLabel)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MOVIES, "death_anime_${safeName}.mp4")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
            val downloadId = dm.enqueue(request)
            val now = System.currentTimeMillis()
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
            dao.upsertDownload(
                DownloadEntity(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    sourceUrl = url,
                    quality = quality,
                    licenseLabel = licenseLabel,
                    systemDownloadId = downloadId,
                    localFileUri = null,
                    status = "DOWNLOADING",
                    progressPct = 0,
                    bytesDownloaded = 0L,
                    totalBytes = 0L,
                    expiresAtMs = now + thirtyDaysMs,
                    createdAtMs = now,
                ),
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshDownloadStatuses(items: List<DownloadEntity>) = withContext(Dispatchers.IO) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        items.forEach { item ->
            if (item.systemDownloadId <= 0L) return@forEach
            val query = DownloadManager.Query().setFilterById(item.systemDownloadId)
            dm.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val statusCode = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val localUri = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI))
                    val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else 0
                    val statusText = when (statusCode) {
                        DownloadManager.STATUS_SUCCESSFUL -> "COMPLETED"
                        DownloadManager.STATUS_RUNNING -> "DOWNLOADING"
                        DownloadManager.STATUS_PAUSED -> "PAUSED"
                        DownloadManager.STATUS_PENDING -> "QUEUED"
                        else -> "FAILED"
                    }
                    dao.updateDownloadProgress(item.id, statusText, if (statusText == "COMPLETED") 100 else pct, downloaded, total, localUri)
                }
            }
        }
    }

    suspend fun removeDownload(item: DownloadEntity) = withContext(Dispatchers.IO) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        if (item.systemDownloadId > 0L) {
            runCatching { dm.remove(item.systemDownloadId) }
        }
        dao.deleteDownload(item.id)
    }

    private suspend fun cacheBundle(bundle: AnimeFeedBundle) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entities = buildList {
            bundle.trending.forEach { add(it.toEntity("trending", now)) }
            bundle.popular.forEach { add(it.toEntity("popular", now)) }
            bundle.seasonal.forEach { add(it.toEntity("seasonal", now)) }
            bundle.upcoming.forEach { add(it.toEntity("upcoming", now)) }
            bundle.topMovies.forEach { add(it.toEntity("movies", now)) }
        }
        if (entities.isNotEmpty()) dao.upsertAnime(entities)
    }

    private suspend fun loadCachedBundle(): AnimeFeedBundle = withContext(Dispatchers.IO) {
        AnimeFeedBundle(
            trending = dao.getByBucket("trending").map { it.toDomain() },
            popular = dao.getByBucket("popular").map { it.toDomain() },
            seasonal = dao.getByBucket("seasonal").map { it.toDomain() },
            upcoming = dao.getByBucket("upcoming").map { it.toDomain() },
            topMovies = dao.getByBucket("movies").map { it.toDomain() },
            providerUsed = "Offline Cache",
            lastUpdatedEpochMs = System.currentTimeMillis(),
        )
    }

    private fun AnimeTitle.toEntity(bucket: String, now: Long) = CachedAnimeEntity(
        id = id,
        title = title,
        nativeTitle = nativeTitle,
        synopsis = synopsis,
        coverUrl = coverUrl,
        bannerUrl = bannerUrl,
        genresCsv = genres.joinToString("|"),
        studiosCsv = studios.joinToString("|"),
        format = format,
        status = status,
        seasonYear = seasonYear,
        episodes = episodes,
        score = score,
        popularity = popularity,
        bucket = bucket,
        cachedAtMs = now,
    )

    private fun CachedAnimeEntity.toDomain() = AnimeTitle(
        id = id,
        title = title,
        nativeTitle = nativeTitle,
        synopsis = synopsis,
        coverUrl = coverUrl,
        bannerUrl = bannerUrl,
        genres = genresCsv.split("|").filter { it.isNotBlank() },
        studios = studiosCsv.split("|").filter { it.isNotBlank() },
        format = format,
        status = status,
        seasonYear = seasonYear,
        episodes = episodes,
        score = score,
        popularity = popularity,
        sourceProvider = "Cache",
    )
}
