package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AnimeEpisode
import com.example.data.model.AnimeTitle
import com.example.data.model.WatchlistItem
import com.example.ui.PlayerTarget
import com.example.ui.UiState
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.components.SkeletonBox
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailScreen(
    detailState: UiState<AnimeTitle>,
    watchlistItems: List<WatchlistItem>,
    onBack: () -> Unit,
    onToggleWatchlist: (AnimeTitle, Boolean) -> Unit,
    onToggleFavorite: (Int, Boolean) -> Unit,
    onOpenAnime: (AnimeTitle) -> Unit,
    onPlayStream: (PlayerTarget) -> Unit,
    onReportIssue: (Int, String, String, String) -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var showReportModal by remember { mutableStateOf(false) }
    var reportCategory by remember { mutableStateOf("PLAYBACK_ERROR") }
    var reportDetails by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        when (detailState) {
            is UiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(340.dp), cornerRadius = 0.dp)
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(28.dp))
                        SkeletonBox(modifier = Modifier.fillMaxWidth().height(90.dp))
                    }
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = detailState.message, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    GlassButton(text = "Go Back", onClick = onBack)
                }
            }

            is UiState.Success -> {
                val anime = detailState.data
                val watchlistEntry = remember(watchlistItems, anime.id) {
                    watchlistItems.firstOrNull { it.animeId.toInt() == anime.id }
                }
                val isSaved = watchlistEntry != null
                val isFav = watchlistEntry?.favorite == true

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("anime_detail_screen"),
                    contentPadding = PaddingValues(bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Hero Banner & Cover Art
                    item(key = "header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp),
                        ) {
                            AsyncImage(
                                model = anime.bannerUrl.ifBlank { anime.coverUrl },
                                contentDescription = anime.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0x99050507),
                                                Color(0x33050507),
                                                Color(0xCC050507),
                                                ObsidianVoid,
                                            ),
                                        ),
                                    ),
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                AsyncImage(
                                    model = anime.coverUrl.ifBlank { anime.bannerUrl },
                                    contentDescription = "${anime.title} poster",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 160.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = anime.title,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = TextPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (anime.nativeTitle.isNotBlank()) {
                                        Text(
                                            text = anime.nativeTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (anime.score > 0) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Star, null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(anime.formattedScore, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                            }
                                        }
                                        Text(
                                            text = listOfNotNull(
                                                anime.format.takeIf { it.isNotBlank() },
                                                anime.seasonYear.takeIf { it > 0 }?.toString(),
                                                anime.episodes.takeIf { it > 0 }?.let { "$it ep" },
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Action Buttons Deck
                    item(key = "actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (anime.hasAuthorizedStream) {
                                GlassButton(
                                    text = "Watch Now",
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        onPlayStream(
                                            PlayerTarget(
                                                animeId = anime.id,
                                                title = anime.title,
                                                episodeNumber = 1,
                                                episodeTitle = "Authorized Stream",
                                                streamUrl = anime.authorizedStreamUrl.orEmpty(),
                                                coverUrl = anime.bannerUrl,
                                                licenseLabel = anime.streamLicenseLabel ?: "Authorized Stream",
                                            ),
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "detail_watch_now_button",
                                )
                            } else if (anime.trailerUrl.isNotBlank()) {
                                GlassButton(
                                    text = "Watch Trailer",
                                    leadingIcon = Icons.Rounded.PlayCircleOutline,
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(anime.trailerUrl)),
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "detail_watch_trailer_button",
                                )
                                GlassSurface(shape = CircleShape, tone = if (isSaved) GlassTone.ACCENT else GlassTone.FROSTED) {
                                    IconButton(
                                        onClick = { onToggleWatchlist(anime, isSaved) },
                                        modifier = Modifier.testTag("detail_watchlist_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                            contentDescription = if (isSaved) "Remove from watchlist" else "Add to watchlist",
                                            tint = if (isSaved) EmberOrange else TextPrimary,
                                        )
                                    }
                                }
                            } else {
                                GlassButton(
                                    text = if (isSaved) "In Watchlist" else "Add to Watchlist",
                                    leadingIcon = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                    style = if (isSaved) GlassButtonStyle.SECONDARY else GlassButtonStyle.PRIMARY,
                                    onClick = { onToggleWatchlist(anime, isSaved) },
                                    modifier = Modifier.weight(1f),
                                    testTag = "detail_watchlist_button",
                                )
                            }
                            if (isSaved) {
                                GlassSurface(shape = CircleShape, tone = if (isFav) GlassTone.ACCENT else GlassTone.FROSTED) {
                                    IconButton(onClick = { onToggleFavorite(anime.id, !isFav) }) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = if (isFav) EmberOrange else TextPrimary,
                                        )
                                    }
                                }
                            }
                            GlassSurface(shape = CircleShape, tone = GlassTone.FROSTED) {
                                IconButton(
                                    onClick = { showReportModal = true },
                                    modifier = Modifier.testTag("detail_report_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = "Report issue or copyright",
                                        tint = TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    // Licensing Transparency Card
                    if (!anime.hasAuthorizedStream) {
                        item(key = "license_notice") {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                tone = GlassTone.SUBTLE,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lock, null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "METADATA ONLY — LICENSING REQUIRED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusWarning,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Verified info via ${anime.sourceProvider}. Direct playback activates only when Death Anime attaches an authorized streaming license for this title.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }

                    // Metadata & Synopsis
                    item(key = "synopsis") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            tone = GlassTone.DARK,
                        ) {
                            Text("Synopsis", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = anime.synopsis.ifBlank { "No synopsis available from provider." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            if (anime.genres.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    anime.genres.forEach { genre ->
                                        GlassSurface(shape = RoundedCornerShape(12.dp), tone = GlassTone.FROSTED) {
                                            Text(
                                                text = genre,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (anime.studios.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Studio: ${anime.studios.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary,
                                )
                            }
                            Text(
                                text = "Status: ${anime.status.replace('_', ' ')} • Source: ${anime.sourceProvider}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary,
                            )
                        }
                    }

                    // Episodes List
                    if (anime.streamingEpisodes.isNotEmpty()) {
                        item(key = "ep_header") {
                            Text(
                                text = "Episodes (${anime.streamingEpisodes.size})",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        items(anime.streamingEpisodes, key = { "ep_${it.number}" }) { ep ->
                            EpisodeRowCard(
                                episode = ep,
                                onClick = {
                                    if (ep.isPlayable) {
                                        onPlayStream(
                                            PlayerTarget(
                                                animeId = anime.id,
                                                title = anime.title,
                                                episodeNumber = ep.number,
                                                episodeTitle = ep.title,
                                                streamUrl = ep.authorizedStreamUrl.orEmpty(),
                                                coverUrl = ep.thumbnailUrl.ifBlank { anime.bannerUrl },
                                                licenseLabel = ep.licenseLabel ?: "Authorized Stream",
                                            ),
                                        )
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    // Characters Rail
                    if (anime.characters.isNotEmpty()) {
                        item(key = "characters") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Characters",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(anime.characters, key = { it.id }) { ch ->
                                        Column(modifier = Modifier.width(88.dp)) {
                                            AsyncImage(
                                                model = ch.imageUrl,
                                                contentDescription = ch.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(width = 88.dp, height = 112.dp)
                                                    .clip(RoundedCornerShape(14.dp)),
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = ch.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = ch.role,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextTertiary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Recommendations Rail
                    if (anime.recommendations.isNotEmpty()) {
                        item(key = "recs") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "More Like This",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(anime.recommendations, key = { "rec_${it.id}" }) { rec ->
                                        AnimePosterCard(anime = rec, onClick = { onOpenAnime(rec) })
                                    }
                                }
                            }
                        }
                    }
                }

                if (showReportModal) {
                    GlassModal(
                        onDismiss = { showReportModal = false },
                        title = "Report Issue / Copyright",
                    ) {
                        Text(
                            text = "Submit playback errors, subtitle corrections, or copyright takedown notices directly to Death Legion moderation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("PLAYBACK_ERROR" to "Playback", "COPYRIGHT_REPORT" to "Copyright", "SUBTITLE_ISSUE" to "Subtitles", "AUDIO_ISSUE" to "Audio").forEach { (key, label) ->
                                GlassPillChip(
                                    label = label,
                                    selected = reportCategory == key,
                                    onClick = { reportCategory = key },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it },
                            label = { Text("Details") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        GlassButton(
                            text = "Submit Report",
                            onClick = {
                                onReportIssue(anime.id, anime.title, reportCategory, reportDetails)
                                reportDetails = ""
                                showReportModal = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Back button overlay
        GlassSurface(
            shape = CircleShape,
            tone = GlassTone.DARK,
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(14.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("detail_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun EpisodeRowCard(
    episode: AnimeEpisode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        onClick = if (episode.isPlayable) onClick else null,
        shape = RoundedCornerShape(16.dp),
        tone = GlassTone.SUBTLE,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 96.dp, height = 60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A22)),
            ) {
                if (episode.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = episode.thumbnailUrl,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Icon(
                    imageVector = if (episode.isPlayable) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (episode.isPlayable) EmberOrange else TextSecondary,
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.Center),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${episode.number}. ${episode.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.licenseLabel ?: "${episode.durationMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (episode.isPlayable) EmberOrange else TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
