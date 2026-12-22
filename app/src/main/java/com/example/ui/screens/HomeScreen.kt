package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AnimeFeedBundle
import com.example.data.model.AnimeTitle
import com.example.data.model.AuthorizedTestStreams
import com.example.data.model.FeaturedSlide
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.example.ui.PlayerTarget
import com.example.ui.UiState
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.CinematicHeroCarousel
import com.example.ui.components.DeathAnimeWordmark
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkeletonBox
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun HomeScreen(
    homeState: UiState<AnimeFeedBundle>,
    featuredSlidesState: UiState<List<FeaturedSlide>>,
    watchlistState: UiState<List<WatchlistItem>>,
    historyState: UiState<List<WatchHistoryItem>>,
    profileState: UiState<UserProfile?>,
    platformConfigState: UiState<PlatformConfig>,
    onAnimeClick: (AnimeTitle) -> Unit,
    onToggleWatchlist: (AnimeTitle, Boolean) -> Unit,
    onPlayStream: (PlayerTarget) -> Unit,
    onDownloadStream: (AuthorizedTestStreams.OpenLicenseStream) -> Unit,
    onOpenRewards: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onRetry: () -> Unit,
) {
    val watchlistItems = (watchlistState as? UiState.Success)?.data.orEmpty()
    val watchlistIds = remember(watchlistItems) { watchlistItems.map { it.animeId.toInt() }.toSet() }
    val historyItems = (historyState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val backendSlides = (featuredSlidesState as? UiState.Success)?.data.orEmpty()
    val genrePicked = remember(homeState, profile?.favoriteGenres) {
        val feed = (homeState as? UiState.Success)?.data ?: return@remember emptyList()
        val favGenres = profile?.favoriteGenres.orEmpty().toSet()
        if (favGenres.isEmpty()) return@remember emptyList()
        (feed.popular + feed.trending + feed.seasonal + feed.completed)
            .distinctBy { it.id }
            .filter { anime -> anime.genres.any { it in favGenres } }
            .take(14)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_feed_list"),
            contentPadding = PaddingValues(bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Cinematic Hero Carousel (backend-managed first, live AniList trending fallback)
            item(key = "hero") {
                val slides = remember(backendSlides, homeState) {
                    if (backendSlides.isNotEmpty()) {
                        backendSlides.map { it.toAnimeTitle() }
                    } else {
                        val playableFeatured = AuthorizedTestStreams.catalog.firstOrNull()?.toAnimeTitle()
                            ?.copy(featuredLabel = "WATCH FREE")
                        val feed = (homeState as? UiState.Success)?.data
                        val trending = feed?.trending?.take(5)?.map {
                            it.copy(featuredLabel = "FEATURED")
                        }.orEmpty()
                        listOfNotNull(playableFeatured) + trending
                    }
                }
                CinematicHeroCarousel(
                    slides = slides,
                    watchlistIds = watchlistIds,
                    onWatchNow = { anime ->
                        val url = anime.authorizedStreamUrl ?: return@CinematicHeroCarousel
                        onPlayStream(
                            PlayerTarget(
                                animeId = anime.id,
                                title = anime.title,
                                episodeNumber = 1,
                                episodeTitle = "Authorized Feature",
                                streamUrl = url,
                                coverUrl = anime.bannerUrl.ifBlank { anime.coverUrl },
                                licenseLabel = anime.streamLicenseLabel ?: "Authorized Stream",
                            ),
                        )
                    },
                    onViewDetails = onAnimeClick,
                    onToggleWatchlist = onToggleWatchlist,
                )
            }

            // Continue Watching (Real Firestore History)
            if (historyItems.isNotEmpty()) {
                item(key = "continue_watching") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = "Continue watching")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(historyItems, key = { it.id }) { item ->
                                ContinueWatchingCard(
                                    item = item,
                                    onClick = {
                                        if (item.streamUrl.isNotBlank()) {
                                            onPlayStream(
                                                PlayerTarget(
                                                    animeId = item.animeId.toInt(),
                                                    title = item.title,
                                                    episodeNumber = item.episodeNumber.toInt(),
                                                    episodeTitle = item.episodeTitle.ifBlank { "Episode ${item.episodeNumber}" },
                                                    streamUrl = item.streamUrl,
                                                    coverUrl = item.coverUrl,
                                                    licenseLabel = "Resume Playback",
                                                    startPositionMs = item.positionMs,
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Verified Free Real Anime & Open Animation (Direct Media3 H.264 MP4 + Offline Downloads)
            item(key = "authorized_streams") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Watch now — Real anime",
                        subtitle = "Free public-domain & Creative Commons anime • Full in-app playback",
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(AuthorizedTestStreams.catalog, key = { it.id }) { stream ->
                            AuthorizedStreamCard(
                                stream = stream,
                                onOpenDetails = { onAnimeClick(stream.toAnimeTitle()) },
                                onPlay = {
                                    onPlayStream(
                                        PlayerTarget(
                                            animeId = stream.animeId,
                                            title = stream.title,
                                            episodeNumber = 1,
                                            episodeTitle = listOfNotNull(
                                                stream.year.takeIf { it > 0 }?.toString(),
                                                stream.durationLabel.takeIf { it.isNotBlank() },
                                            ).joinToString(" • ").ifBlank { stream.formatLabel },
                                            streamUrl = stream.url,
                                            coverUrl = stream.coverUrl,
                                            licenseLabel = stream.license,
                                        ),
                                    )
                                },
                                onDownload = { onDownloadStream(stream) },
                            )
                        }
                    }
                }
            }

            // Main Catalog Feeds
            when (homeState) {
                is UiState.Loading -> {
                    item(key = "loading_skeleton") {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SectionHeader(title = "Loading anime…")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(5) {
                                    SkeletonBox(
                                        modifier = Modifier
                                            .width(136.dp)
                                            .height(194.dp),
                                        cornerRadius = 18.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error_state") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.Refresh,
                                title = "Couldn't load anime",
                                subtitle = "Check your connection and try again.",
                                actionLabel = "Try again",
                                onAction = onRetry,
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val feed = homeState.data
                    if (feed.trending.isNotEmpty()) {
                        item(key = "trending") {
                            CatalogRail(
                                title = "Trending",
                                items = feed.trending,
                                onAnimeClick = onAnimeClick,
                                onSeeAll = onOpenExplore,
                            )
                        }
                    }
                    if (genrePicked.isNotEmpty()) {
                        item(key = "for_you_genres") {
                            CatalogRail(
                                title = "From your genres",
                                items = genrePicked,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (watchlistItems.isNotEmpty()) {
                        item(key = "watchlist") {
                            CatalogRail(
                                title = "Your watchlist",
                                items = watchlistItems.map { it.toAnimeTitle() },
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (feed.seasonal.isNotEmpty()) {
                        item(key = "seasonal") {
                            CatalogRail(
                                title = "Airing now",
                                items = feed.seasonal,
                                onAnimeClick = onAnimeClick,
                                badgeBuilder = { it.nextAiringEpisode?.let { ep -> "EP $ep" } },
                            )
                        }
                    }
                    if (feed.popular.isNotEmpty()) {
                        item(key = "popular") {
                            CatalogRail(
                                title = "Popular this week",
                                items = feed.popular,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (feed.topMovies.isNotEmpty()) {
                        item(key = "movies") {
                            CatalogRail(
                                title = "Movies",
                                items = feed.topMovies,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (feed.recentlyAired.isNotEmpty()) {
                        item(key = "recent") {
                            CatalogRail(
                                title = "Recently updated",
                                items = feed.recentlyAired,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (feed.upcoming.isNotEmpty()) {
                        item(key = "upcoming") {
                            CatalogRail(
                                title = "Coming soon",
                                items = feed.upcoming,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                    if (feed.completed.isNotEmpty()) {
                        item(key = "completed") {
                            CatalogRail(
                                title = "Finished series",
                                items = feed.completed,
                                onAnimeClick = onAnimeClick,
                            )
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass Top Brand Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color(0xBB050507), Color.Transparent)),
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeathAnimeWordmark(compact = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiquidIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search anime",
                    onClick = onOpenSearch,
                    iconSize = 20.dp,
                    testTag = "home_search_button",
                )
                GlassCard(
                    shape = RoundedCornerShape(20.dp),
                    tone = GlassTone.DARK,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = onOpenRewards,
                    modifier = Modifier.testTag("home_rewards_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Death Coins",
                            tint = CoinGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${profile?.coinBalance ?: 0L} DC",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                    }
                }
                LiquidIconButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = "Notifications",
                    onClick = onOpenNotifications,
                    iconSize = 20.dp,
                    testTag = "home_notifications_button",
                )
            }
        }
    }
}

@Composable
private fun CatalogRail(
    title: String,
    subtitle: String? = null,
    items: List<AnimeTitle>,
    onAnimeClick: (AnimeTitle) -> Unit,
    onSeeAll: (() -> Unit)? = null,
    badgeBuilder: ((AnimeTitle) -> String?)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            title = title,
            subtitle = subtitle,
            actionLabel = if (onSeeAll != null) "Explore" else null,
            onAction = onSeeAll,
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { "${title}_${it.id}" }) { anime ->
                AnimePosterCard(
                    anime = anime,
                    onClick = { onAnimeClick(anime) },
                    badge = badgeBuilder?.invoke(anime),
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: WatchHistoryItem,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = GlassTone.DARK,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.width(236.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF15151C)),
            ) {
                if (item.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color(0xB8050507)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume",
                        tint = EmberOrange,
                        modifier = Modifier.size(24.dp),
                    )
                }
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    color = EmberOrange,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Ep ${item.episodeNumber} • ${(item.progressFraction * 100).toInt()}% watched",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun AuthorizedStreamCard(
    stream: AuthorizedTestStreams.OpenLicenseStream,
    onOpenDetails: () -> Unit,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.width(268.dp),
        tone = GlassTone.DARK,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(12.dp),
        onClick = onOpenDetails,
    ) {
        if (stream.coverUrl.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.4f)),
            ) {
                AsyncImage(
                    model = stream.coverUrl,
                    contentDescription = stream.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stream.formatLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusSuccess,
                    )
                }
                if (stream.durationLabel.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = stream.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = StatusSuccess,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = listOfNotNull(
                    stream.year.takeIf { it > 0 }?.toString(),
                    stream.studio.takeIf { it.isNotBlank() },
                ).joinToString(" • ").ifBlank { stream.formatLabel },
                style = MaterialTheme.typography.labelSmall,
                color = StatusSuccess,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stream.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stream.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassButton(
                text = "Play",
                leadingIcon = Icons.Rounded.PlayArrow,
                onClick = onPlay,
                modifier = Modifier.weight(1f),
                testTag = "play_stream_${stream.id}",
            )
            if (stream.downloadable) {
                LiquidIconButton(
                    icon = Icons.Rounded.Download,
                    contentDescription = "Save for offline viewing",
                    onClick = onDownload,
                    iconSize = 20.dp,
                    testTag = "download_stream_${stream.id}",
                )
            }
        }
    }
}
