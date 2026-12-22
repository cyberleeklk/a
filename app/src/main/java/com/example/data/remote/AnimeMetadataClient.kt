package com.example.data.remote

import android.util.Log
import com.example.data.model.AiringScheduleItem
import com.example.data.model.AnimeCharacter
import com.example.data.model.AnimeEpisode
import com.example.data.model.AnimeFeedBundle
import com.example.data.model.AnimeTitle
import com.example.data.model.ExploreFilters
import com.example.data.model.stripHtmlTags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Real metadata client querying AniList GraphQL API (primary) with Jikan v4 REST API fallback.
 * Never fabricates anime entries or confuses metadata with streaming licensing rights.
 */
class AnimeMetadataClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchHomeFeeds(): AnimeFeedBundle = withContext(Dispatchers.IO) {
        try {
            val query = """
                query HomeFeeds {
                  trending: Page(page: 1, perPage: 15) {
                    media(type: ANIME, sort: TRENDING_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  popular: Page(page: 1, perPage: 15) {
                    media(type: ANIME, sort: POPULARITY_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  seasonal: Page(page: 1, perPage: 15) {
                    media(type: ANIME, status: RELEASING, sort: POPULARITY_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  upcoming: Page(page: 1, perPage: 12) {
                    media(type: ANIME, status: NOT_YET_RELEASED, sort: POPULARITY_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  movies: Page(page: 1, perPage: 12) {
                    media(type: ANIME, format: MOVIE, sort: SCORE_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  recent: Page(page: 1, perPage: 12) {
                    media(type: ANIME, status: RELEASING, sort: UPDATED_AT_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                  completed: Page(page: 1, perPage: 12) {
                    media(type: ANIME, status: FINISHED, sort: SCORE_DESC, isAdult: false) { $MEDIA_CARD_FIELDS }
                  }
                }
            """.trimIndent()

            val data = executeAniList(query, JSONObject()).getJSONObject("data")
            AnimeFeedBundle(
                trending = parseMediaPage(data.optJSONObject("trending")),
                popular = parseMediaPage(data.optJSONObject("popular")),
                seasonal = parseMediaPage(data.optJSONObject("seasonal")),
                upcoming = parseMediaPage(data.optJSONObject("upcoming")),
                topMovies = parseMediaPage(data.optJSONObject("movies")),
                recentlyAired = parseMediaPage(data.optJSONObject("recent")),
                completed = parseMediaPage(data.optJSONObject("completed")),
                providerUsed = "AniList",
                lastUpdatedEpochMs = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            Log.w(TAG, "AniList home feed unavailable, falling back to Jikan v4", e)
            fetchJikanHomeFeeds()
        }
    }

    suspend fun searchAnime(
        query: String,
        filters: ExploreFilters = ExploreFilters(),
        page: Int = 1,
    ): List<AnimeTitle> = withContext(Dispatchers.IO) {
        try {
            val variables = JSONObject().apply {
                put("page", page)
                put("perPage", 24)
                put("sort", JSONArray().put(filters.sort))
                if (query.isNotBlank()) put("search", query.trim())
                if (!filters.genre.isNullOrBlank()) put("genre", filters.genre)
                if (filters.year != null && filters.year > 1950) put("seasonYear", filters.year)
                if (!filters.status.isNullOrBlank()) put("status", filters.status)
                if (!filters.format.isNullOrBlank()) put("format", filters.format)
                if (!filters.season.isNullOrBlank()) put("season", filters.season)
            }

            val gql = """
                query SearchAnime(
                  ${'$'}page: Int,
                  ${'$'}perPage: Int,
                  ${'$'}search: String,
                  ${'$'}genre: String,
                  ${'$'}seasonYear: Int,
                  ${'$'}status: MediaStatus,
                  ${'$'}format: MediaFormat,
                  ${'$'}season: MediaSeason,
                  ${'$'}sort: [MediaSort]
                ) {
                  Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                    media(
                      type: ANIME,
                      isAdult: false,
                      search: ${'$'}search,
                      genre: ${'$'}genre,
                      seasonYear: ${'$'}seasonYear,
                      status: ${'$'}status,
                      format: ${'$'}format,
                      season: ${'$'}season,
                      sort: ${'$'}sort
                    ) { $MEDIA_CARD_FIELDS }
                  }
                }
            """.trimIndent()

            val data = executeAniList(gql, variables).getJSONObject("data")
            parseMediaPage(data.optJSONObject("Page"))
        } catch (e: Exception) {
            Log.w(TAG, "AniList search failed, falling back to Jikan", e)
            searchJikan(query, filters)
        }
    }

    suspend fun fetchAnimeDetails(animeId: Int): AnimeTitle = withContext(Dispatchers.IO) {
        try {
            val gql = """
                query MediaDetails(${'$'}id: Int) {
                  Media(id: ${'$'}id, type: ANIME, isAdult: false) {
                    $MEDIA_CARD_FIELDS
                    characters(sort: ROLE, perPage: 10) {
                      edges {
                        role
                        node {
                          id
                          name { full }
                          image { large medium }
                        }
                      }
                    }
                    recommendations(sort: RATING_DESC, perPage: 10) {
                      nodes {
                        mediaRecommendation {
                          $MEDIA_CARD_FIELDS
                        }
                      }
                    }
                    streamingEpisodes {
                      title
                      thumbnail
                      url
                      site
                    }
                  }
                }
            """.trimIndent()

            val vars = JSONObject().put("id", animeId)
            val media = executeAniList(gql, vars)
                .getJSONObject("data")
                .getJSONObject("Media")
            parseAniListMedia(media, includeExtras = true)
        } catch (e: Exception) {
            Log.w(TAG, "AniList detail fetch failed for $animeId, trying Jikan", e)
            fetchJikanDetails(animeId)
        }
    }

    suspend fun fetchAiringSchedule(
        startEpochSec: Long,
        endEpochSec: Long,
        perPage: Int = 40,
    ): List<AiringScheduleItem> = withContext(Dispatchers.IO) {
        val vars = JSONObject().apply {
            put("start", startEpochSec)
            put("end", endEpochSec)
            put("perPage", perPage)
        }
        val gql = """
            query AiringCalendar(${'$'}start: Int, ${'$'}end: Int, ${'$'}perPage: Int) {
              Page(page: 1, perPage: ${'$'}perPage) {
                airingSchedules(airingAt_greater: ${'$'}start, airingAt_lesser: ${'$'}end, sort: TIME) {
                  id
                  airingAt
                  episode
                  media {
                    id
                    isAdult
                    title { english romaji }
                    coverImage { large }
                    format
                    averageScore
                  }
                }
              }
            }
        """.trimIndent()
        val data = executeAniList(gql, vars).getJSONObject("data")
        val arr = data.optJSONObject("Page")?.optJSONArray("airingSchedules") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val media = obj.optJSONObject("media") ?: continue
                if (media.optBoolean("isAdult", false)) continue
                val titleObj = media.optJSONObject("title")
                val english = titleObj?.optString("english", "").orEmpty().takeIf { it != "null" }.orEmpty()
                val romaji = titleObj?.optString("romaji", "").orEmpty().takeIf { it != "null" }.orEmpty()
                val cover = media.optJSONObject("coverImage")?.optString("large", "").orEmpty().takeIf { it != "null" }.orEmpty()
                add(
                    AiringScheduleItem(
                        id = obj.optInt("id"),
                        animeId = media.optInt("id"),
                        title = english.ifBlank { romaji.ifBlank { "Untitled" } },
                        coverUrl = cover,
                        episode = obj.optInt("episode", 1),
                        airingAtEpochSec = obj.optLong("airingAt", 0L),
                        format = media.optString("format", "TV").takeIf { it != "null" } ?: "TV",
                        score = media.optInt("averageScore", 0),
                    ),
                )
            }
        }
    }

    private fun executeAniList(query: String, variables: JSONObject): JSONObject {
        val body = JSONObject().apply {
            put("query", query)
            put("variables", variables)
        }.toString().toRequestBody(jsonMediaType)

        val request = Request.Builder()
            .url(ANILIST_URL)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .post(body)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("AniList HTTP ${response.code}: ${raw.take(200)}")
            }
            val parsed = JSONObject(raw)
            if (parsed.has("errors") && !parsed.has("data")) {
                error("AniList GraphQL error: ${parsed.optJSONArray("errors")}")
            }
            return parsed
        }
    }

    private fun fetchJikanHomeFeeds(): AnimeFeedBundle {
        val trending = getJikanList("https://api.jikan.moe/v4/top/anime?filter=airing&limit=15")
        val popular = getJikanList("https://api.jikan.moe/v4/top/anime?filter=bypopularity&limit=15")
        val upcoming = getJikanList("https://api.jikan.moe/v4/top/anime?filter=upcoming&limit=12")
        val movies = getJikanList("https://api.jikan.moe/v4/top/anime?type=movie&limit=12")
        return AnimeFeedBundle(
            trending = trending,
            popular = popular,
            seasonal = trending,
            upcoming = upcoming,
            topMovies = movies,
            recentlyAired = trending.reversed(),
            completed = popular.filter { it.status == "FINISHED" }.ifEmpty { popular },
            providerUsed = "Jikan v4",
            lastUpdatedEpochMs = System.currentTimeMillis(),
        )
    }

    private fun searchJikan(query: String, filters: ExploreFilters): List<AnimeTitle> {
        val encoded = java.net.URLEncoder.encode(query.trim(), "UTF-8")
        val statusParam = when (filters.status) {
            "RELEASING" -> "&status=airing"
            "FINISHED" -> "&status=complete"
            "NOT_YET_RELEASED" -> "&status=upcoming"
            else -> ""
        }
        val typeParam = when (filters.format) {
            "MOVIE" -> "&type=movie"
            "OVA" -> "&type=ova"
            "ONA" -> "&type=ona"
            "TV" -> "&type=tv"
            else -> ""
        }
        return getJikanList("https://api.jikan.moe/v4/anime?q=$encoded&sfw=true&limit=20$statusParam$typeParam")
    }

    private fun fetchJikanDetails(malId: Int): AnimeTitle {
        val request = Request.Builder()
            .url("https://api.jikan.moe/v4/anime/$malId/full")
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Jikan HTTP ${response.code}")
            val data = JSONObject(response.body?.string().orEmpty()).getJSONObject("data")
            return parseJikanAnime(data)
        }
    }

    private fun getJikanList(url: String): List<AnimeTitle> {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        return okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Jikan HTTP ${response.code}")
            val arr = JSONObject(response.body?.string().orEmpty()).optJSONArray("data") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(parseJikanAnime(it)) }
                }
            }
        }
    }

    private fun parseMediaPage(pageObj: JSONObject?): List<AnimeTitle> {
        val arr = pageObj?.optJSONArray("media") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(parseAniListMedia(it, includeExtras = false)) }
            }
        }
    }

    private fun parseAniListMedia(obj: JSONObject, includeExtras: Boolean): AnimeTitle {
        val titleObj = obj.optJSONObject("title")
        val english = titleObj?.optString("english", "").orEmpty().takeIf { it != "null" }.orEmpty()
        val romaji = titleObj?.optString("romaji", "").orEmpty().takeIf { it != "null" }.orEmpty()
        val native = titleObj?.optString("native", "").orEmpty().takeIf { it != "null" }.orEmpty()

        val coverObj = obj.optJSONObject("coverImage")
        val cover = coverObj?.optString("extraLarge", "").orEmpty()
            .ifBlank { coverObj?.optString("large", "").orEmpty() }
            .takeIf { it != "null" }.orEmpty()
        val banner = obj.optString("bannerImage", "").takeIf { it != "null" }.orEmpty().ifBlank { cover }

        val genresArr = obj.optJSONArray("genres") ?: JSONArray()
        val genres = buildList {
            for (i in 0 until genresArr.length()) {
                val g = genresArr.optString(i)
                if (g.isNotBlank()) add(g)
            }
        }

        val studioEdges = obj.optJSONObject("studios")?.optJSONArray("nodes") ?: JSONArray()
        val studios = buildList {
            for (i in 0 until studioEdges.length()) {
                val s = studioEdges.optJSONObject(i)?.optString("name", "").orEmpty()
                if (s.isNotBlank()) add(s)
            }
        }

        val nextAiring = obj.optJSONObject("nextAiringEpisode")
        val trailerObj = obj.optJSONObject("trailer")
        val trailerUrl = if (trailerObj?.optString("site") == "youtube") {
            "https://www.youtube.com/watch?v=${trailerObj.optString("id")}"
        } else {
            ""
        }

        val characters = if (includeExtras) {
            val edges = obj.optJSONObject("characters")?.optJSONArray("edges") ?: JSONArray()
            buildList {
                for (i in 0 until edges.length()) {
                    val edge = edges.optJSONObject(i) ?: continue
                    val node = edge.optJSONObject("node") ?: continue
                    val img = node.optJSONObject("image")
                    add(
                        AnimeCharacter(
                            id = node.optInt("id"),
                            name = node.optJSONObject("name")?.optString("full", "").orEmpty(),
                            role = edge.optString("role", "SUPPORTING"),
                            imageUrl = img?.optString("large", "").orEmpty().ifBlank { img?.optString("medium", "").orEmpty() },
                        ),
                    )
                }
            }
        } else {
            emptyList()
        }

        val recs = if (includeExtras) {
            val nodes = obj.optJSONObject("recommendations")?.optJSONArray("nodes") ?: JSONArray()
            buildList {
                for (i in 0 until nodes.length()) {
                    val m = nodes.optJSONObject(i)?.optJSONObject("mediaRecommendation") ?: continue
                    add(parseAniListMedia(m, includeExtras = false))
                }
            }
        } else {
            emptyList()
        }

        val streamingEps = if (includeExtras) {
            val arr = obj.optJSONArray("streamingEpisodes") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val ep = arr.optJSONObject(i) ?: continue
                    add(
                        AnimeEpisode(
                            number = i + 1,
                            title = ep.optString("title", "Episode ${i + 1}"),
                            thumbnailUrl = ep.optString("thumbnail", ""),
                            durationMinutes = obj.optInt("duration", 24).takeIf { it > 0 } ?: 24,
                            description = "Episode listing from ${ep.optString("site", "external catalog")}. Streaming isn't available in this app yet.",
                            authorizedStreamUrl = null,
                            licenseLabel = "Not available to stream",
                        ),
                    )
                }
            }
        } else {
            emptyList()
        }

        val epCount = obj.optInt("episodes", 0)
        val duration = obj.optInt("duration", 24).takeIf { it > 0 } ?: 24
        val finalEpisodes = if (streamingEps.isNotEmpty()) {
            streamingEps
        } else if (epCount > 0) {
            (1..epCount.coerceAtMost(24)).map { num ->
                AnimeEpisode(
                    number = num,
                    title = "Episode $num",
                    thumbnailUrl = banner,
                    durationMinutes = duration,
                    description = "Episode details only. Playback unlocks when licensed.",
                    authorizedStreamUrl = null,
                    licenseLabel = "Unavailable",
                )
            }
        } else {
            emptyList()
        }

        return AnimeTitle(
            id = obj.optInt("id"),
            title = english.ifBlank { romaji.ifBlank { "Untitled Anime" } },
            nativeTitle = native,
            romajiTitle = romaji,
            synopsis = stripHtmlTags(obj.optString("description", "")),
            coverUrl = cover,
            bannerUrl = banner,
            genres = genres,
            studios = studios,
            format = obj.optString("format", "TV").takeIf { it != "null" } ?: "TV",
            status = obj.optString("status", "UNKNOWN").takeIf { it != "null" } ?: "UNKNOWN",
            season = obj.optString("season", "").takeIf { it != "null" }.orEmpty(),
            seasonYear = obj.optInt("seasonYear", 0),
            episodes = epCount,
            durationMinutes = duration,
            score = obj.optInt("averageScore", 0),
            popularity = obj.optInt("popularity", 0),
            nextAiringEpisode = nextAiring?.optInt("episode")?.takeIf { it > 0 },
            nextAiringSeconds = nextAiring?.optLong("timeUntilAiring")?.takeIf { it > 0L },
            trailerUrl = trailerUrl,
            sourceProvider = "AniList",
            characters = characters,
            recommendations = recs,
            streamingEpisodes = finalEpisodes,
        )
    }

    private fun parseJikanAnime(obj: JSONObject): AnimeTitle {
        val images = obj.optJSONObject("images")?.optJSONObject("jpg")
        val cover = images?.optString("large_image_url", "").orEmpty()
            .ifBlank { images?.optString("image_url", "").orEmpty() }
        val genresArr = obj.optJSONArray("genres") ?: JSONArray()
        val genres = buildList {
            for (i in 0 until genresArr.length()) {
                genresArr.optJSONObject(i)?.optString("name")?.let { if (it.isNotBlank()) add(it) }
            }
        }
        val studiosArr = obj.optJSONArray("studios") ?: JSONArray()
        val studios = buildList {
            for (i in 0 until studiosArr.length()) {
                studiosArr.optJSONObject(i)?.optString("name")?.let { if (it.isNotBlank()) add(it) }
            }
        }
        val statusRaw = obj.optString("status", "")
        val normalizedStatus = when {
            statusRaw.contains("Currently", ignoreCase = true) -> "RELEASING"
            statusRaw.contains("Finished", ignoreCase = true) -> "FINISHED"
            statusRaw.contains("Not yet", ignoreCase = true) -> "NOT_YET_RELEASED"
            else -> "UNKNOWN"
        }
        val scoreDouble = obj.optDouble("score", 0.0)
        return AnimeTitle(
            id = obj.optInt("mal_id"),
            title = obj.optString("title_english", "").takeIf { it != "null" && it.isNotBlank() }
                ?: obj.optString("title", "Untitled Anime"),
            nativeTitle = obj.optString("title_japanese", "").takeIf { it != "null" }.orEmpty(),
            romajiTitle = obj.optString("title", ""),
            synopsis = stripHtmlTags(obj.optString("synopsis", "")),
            coverUrl = cover,
            bannerUrl = cover,
            genres = genres,
            studios = studios,
            format = obj.optString("type", "TV").uppercase(),
            status = normalizedStatus,
            season = obj.optString("season", "").uppercase(),
            seasonYear = obj.optInt("year", 0),
            episodes = obj.optInt("episodes", 0),
            score = if (scoreDouble.isNaN()) 0 else (scoreDouble * 10).toInt(),
            popularity = obj.optInt("members", 0),
            sourceProvider = "Jikan v4",
        )
    }

    private companion object {
        const val TAG = "AnimeMetadataClient"
        const val ANILIST_URL = "https://graphql.anilist.co"
        const val MEDIA_CARD_FIELDS = """
            id
            title { english romaji native }
            description(asHtml: false)
            coverImage { extraLarge large }
            bannerImage
            genres
            studios(isMain: true) { nodes { name } }
            format
            status
            season
            seasonYear
            episodes
            duration
            averageScore
            popularity
            nextAiringEpisode { episode timeUntilAiring }
            trailer { id site }
        """
    }
}
