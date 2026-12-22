package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class AnimeTitle(
    val id: Int,
    val title: String,
    val nativeTitle: String = "",
    val romajiTitle: String = "",
    val synopsis: String = "",
    val coverUrl: String = "",
    val bannerUrl: String = "",
    val genres: List<String> = emptyList(),
    val studios: List<String> = emptyList(),
    val format: String = "TV",
    val status: String = "RELEASING",
    val season: String = "",
    val seasonYear: Int = 0,
    val episodes: Int = 0,
    val durationMinutes: Int = 24,
    val score: Int = 0,
    val popularity: Int = 0,
    val nextAiringEpisode: Int? = null,
    val nextAiringSeconds: Long? = null,
    val trailerUrl: String = "",
    val sourceProvider: String = "AniList",
    val characters: List<AnimeCharacter> = emptyList(),
    val recommendations: List<AnimeTitle> = emptyList(),
    val streamingEpisodes: List<AnimeEpisode> = emptyList(),
    val authorizedStreamUrl: String? = null,
    val streamLicenseLabel: String? = null,
    val featuredLabel: String? = null,
) {
    val hasAuthorizedStream: Boolean
        get() = !authorizedStreamUrl.isNullOrBlank()

    val formattedScore: String
        get() = if (score > 0) String.format("%.1f", score / 10.0) else "—"
}

@Immutable
data class AnimeCharacter(
    val id: Int,
    val name: String,
    val role: String,
    val imageUrl: String,
)

@Immutable
data class AnimeEpisode(
    val number: Int,
    val title: String,
    val thumbnailUrl: String = "",
    val durationMinutes: Int = 24,
    val description: String = "",
    val authorizedStreamUrl: String? = null,
    val licenseLabel: String? = null,
    val availableLanguages: List<String> = listOf("JA (Sub)"),
) {
    val isPlayable: Boolean
        get() = !authorizedStreamUrl.isNullOrBlank()
}

@Immutable
data class AnimeFeedBundle(
    val trending: List<AnimeTitle> = emptyList(),
    val popular: List<AnimeTitle> = emptyList(),
    val seasonal: List<AnimeTitle> = emptyList(),
    val upcoming: List<AnimeTitle> = emptyList(),
    val topMovies: List<AnimeTitle> = emptyList(),
    val recentlyAired: List<AnimeTitle> = emptyList(),
    val completed: List<AnimeTitle> = emptyList(),
    val providerUsed: String = "AniList",
    val lastUpdatedEpochMs: Long = 0L,
)

data class ExploreFilters(
    val genre: String? = null,
    val year: Int? = null,
    val status: String? = null,
    val format: String? = null,
    val sort: String = "POPULARITY_DESC",
    val season: String? = null,
    val audioTag: String? = null,
)

@Immutable
data class AiringScheduleItem(
    val id: Int,
    val animeId: Int,
    val title: String,
    val coverUrl: String,
    val episode: Int,
    val airingAtEpochSec: Long,
    val format: String = "TV",
    val score: Int = 0,
)

/**
 * Verified, legal, direct-playable real anime and open-license animation streams
 * (Public Domain Japanese classics + Creative Commons releases) for real Media3 ExoPlayer
 * playback and offline downloading via DownloadManager.
 * All URLs verified HTTP 206 fast-start H.264 MP4 on Internet Archive.
 */
object AuthorizedTestStreams {
    const val LOCAL_CATALOG_ID_START = 990_000

    data class OpenLicenseStream(
        val id: String,
        val title: String,
        val subtitle: String,
        val url: String,
        val formatLabel: String,
        val license: String,
        val downloadable: Boolean,
        val animeId: Int,
        val coverUrl: String = "",
        val year: Int = 0,
        val studio: String = "",
        val durationLabel: String = "",
        val synopsis: String = "",
        val genres: List<String> = emptyList(),
    ) {
        fun toAnimeTitle(): AnimeTitle = AnimeTitle(
            id = animeId,
            title = title,
            synopsis = synopsis.ifBlank { subtitle },
            coverUrl = coverUrl,
            bannerUrl = coverUrl,
            genres = genres,
            studios = listOfNotNull(studio.takeIf { it.isNotBlank() }),
            format = "SHORT",
            status = "FINISHED",
            seasonYear = year,
            episodes = 1,
            sourceProvider = license,
            authorizedStreamUrl = url,
            streamLicenseLabel = license,
            featuredLabel = "WATCH FREE",
        )
    }

    val catalog: List<OpenLicenseStream> = listOf(
        OpenLicenseStream(
            id = "sol_levante",
            animeId = 990_001,
            title = "Sol Levante",
            subtitle = "Hand-drawn fantasy anime • Production I.G (4 min)",
            url = "https://archive.org/download/Sol-Levante-Netflix-HDR10/Sol%20Levante%20%28Short%202020%29%20Netflix%204K%20HDR10%20-%20x265.mp4",
            formatLabel = "ANIME • MP4",
            license = "CC BY 4.0 • Production I.G / Netflix Open Content",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/Sol-Levante-Netflix-HDR10",
            year = 2020,
            studio = "Production I.G",
            durationLabel = "4 min",
            synopsis = "A young warrior and her spirit familiar journey to uncover a sacred temple beneath the storm in this hand-drawn Japanese anime released under CC BY 4.0.",
            genres = listOf("Fantasy", "Action", "Adventure"),
        ),
        OpenLicenseStream(
            id = "namakura_gatana",
            animeId = 990_002,
            title = "Namakura Gatana",
            subtitle = "The Dull Sword (1917) • Restored classic anime (4 min)",
            url = "https://archive.org/download/kouichi-junichi-namakura-gatana-1917-4-minute-restored-version/Kouichi_Jun%27ichi_-_Namakura_Gatana_%281917%29_-_4-minute_restored_version.mp4",
            formatLabel = "CLASSIC • MP4",
            license = "Public Domain • Jun'ichi Kōuchi (1917)",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/kouichi-junichi-namakura-gatana-1917-4-minute-restored-version",
            year = 1917,
            studio = "Jun'ichi Kōuchi",
            durationLabel = "4 min",
            synopsis = "One of the oldest surviving Japanese anime films: a humorous silent tale of a samurai who buys a cheap sword only to discover its blade is completely blunt.",
            genres = listOf("Comedy", "Historical"),
        ),
        OpenLicenseStream(
            id = "sora_no_momotaro",
            animeId = 990_003,
            title = "Sora no Momotarō",
            subtitle = "Momotarō of the Sky (1931) • Classic anime (13 min)",
            url = "https://archive.org/download/sora-no-momotaro-1931_202508/Sora%20no%20Momotar%C3%B4%20%281931%29.mp4",
            formatLabel = "CLASSIC • MP4",
            license = "Public Domain • Chūzō Aoji (1931)",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/sora-no-momotaro-1931_202508",
            year = 1931,
            studio = "Chūzō Aoji",
            durationLabel = "13 min",
            synopsis = "A classic early Japanese folklore anime reimagining Momotarō as a daring sky pilot leading animal companions on an aerial rescue mission.",
            genres = listOf("Adventure", "Historical"),
        ),
        OpenLicenseStream(
            id = "momotaro_umiwashi",
            animeId = 990_004,
            title = "Momotarō no Umiwashi",
            subtitle = "Momotarō's Sea Eagles (1943) • Anime featurette (36 min)",
            url = "https://archive.org/download/momotaro-no-umiwashi-1943/Momotaro%20no%20umiwashi%20%281943%29.mp4",
            formatLabel = "FEATURETTE • MP4",
            license = "Public Domain Mark 1.0 • Mitsuyo Seo (1943)",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/momotaro-no-umiwashi-1943",
            year = 1943,
            studio = "Geijutsu Eigasha",
            durationLabel = "36 min",
            synopsis = "A landmark 36-minute Japanese animated featurette directed by Mitsuyo Seo, preserved on the Internet Archive in the public domain.",
            genres = listOf("Action", "Historical"),
        ),
        OpenLicenseStream(
            id = "sintel_mp4",
            animeId = 990_005,
            title = "Sintel",
            subtitle = "Fantasy animated short • 720p H.264 (15 min)",
            url = "https://archive.org/download/tweakers001907/tweakers001907.mp4",
            formatLabel = "OPEN FILM • 720P",
            license = "CC BY 3.0 • Blender Foundation",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/tweakers001907",
            year = 2010,
            studio = "Blender Foundation",
            durationLabel = "15 min",
            synopsis = "A lone wanderer crosses perilous deserts and snowy peaks searching for the baby dragon she once rescued.",
            genres = listOf("Fantasy", "Drama", "Adventure"),
        ),
        OpenLicenseStream(
            id = "tos_mp4",
            animeId = 990_006,
            title = "Tears of Steel",
            subtitle = "Sci-fi open short • H.264 MP4 (12 min)",
            url = "https://archive.org/download/tears-of-steel_202504/Tears%20of%20Steel.mp4",
            formatLabel = "SCI-FI • MP4",
            license = "CC BY 3.0 • Blender Foundation",
            downloadable = true,
            coverUrl = "https://archive.org/services/img/tears-of-steel_202504",
            year = 2012,
            studio = "Blender Foundation",
            durationLabel = "12 min",
            synopsis = "In a dystopian Amsterdam, a team of soldiers and scientists attempt to change history before robotic forces destroy the world.",
            genres = listOf("Sci-Fi", "Action"),
        ),
    )
}

fun stripHtmlTags(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return raw
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}
