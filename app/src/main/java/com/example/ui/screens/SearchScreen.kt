package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AnimeTitle
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTone
import com.example.ui.components.SkeletonBox
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private val QUICK_SEARCH_SUGGESTIONS = listOf(
    "Frieren", "Attack on Titan", "Jujutsu Kaisen", "Solo Leveling",
    "Cyberpunk", "Vinland Saga", "Demon Slayer", "Chainsaw Man",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    searchState: UiState<List<AnimeTitle>>,
    searchHistory: List<String>,
    semanticSummary: String? = null,
    isSemanticSearching: Boolean = false,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onSemanticSearch: (String) -> Unit = {},
    onClearHistory: () -> Unit,
    onAnimeClick: (AnimeTitle) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("search_screen"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            GlassSearchBar(
                query = query,
                onQueryChange = onQueryChange,
                placeholder = "Describe an anime mood, plot, or title…",
                onSearch = onSearchSubmit,
            )
            if (query.trim().split(" ").size >= 2) {
                Spacer(modifier = Modifier.height(8.dp))
                GlassButton(
                    text = if (isSemanticSearching) "Understanding query..." else "Find by description",
                    leadingIcon = Icons.Rounded.AutoAwesome,
                    style = GlassButtonStyle.SECONDARY,
                    enabled = !isSemanticSearching,
                    onClick = { onSemanticSearch(query.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "semantic_search_button",
                )
            }
            if (!semanticSummary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = semanticSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmberOrange,
                )
            }
        }

        if (query.isBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp, top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (searchHistory.isNotEmpty()) {
                    item(key = "history") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                )
                                IconButton(onClick = onClearHistory) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Clear search history",
                                        tint = TextSecondary,
                                    )
                                }
                            }
                            searchHistory.forEach { term ->
                                GlassCard(
                                    onClick = { onQueryChange(term) },
                                    tone = GlassTone.SUBTLE,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = TextTertiary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "suggestions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Popular Searches",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QUICK_SEARCH_SUGGESTIONS.forEach { term ->
                                GlassPillChip(
                                    label = term,
                                    selected = false,
                                    onClick = { onQueryChange(term) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (searchState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        repeat(5) {
                            SkeletonBox(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                cornerRadius = 18.dp,
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.SearchOff,
                            title = "Search failed",
                            subtitle = searchState.message,
                            actionLabel = "Try again",
                            onAction = onSearchSubmit,
                        )
                    }
                }

                is UiState.Success -> {
                    if (searchState.data.isEmpty()) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.SearchOff,
                                title = "No titles found",
                                subtitle = "No results for \"$query\".",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(searchState.data, key = { it.id }) { anime ->
                                SearchResultRow(anime = anime, onClick = { onAnimeClick(anime) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    anime: AnimeTitle,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = GlassTone.DARK,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = anime.coverUrl.ifBlank { anime.bannerUrl },
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 66.dp, height = 94.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anime.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (anime.nativeTitle.isNotBlank()) {
                    Text(
                        text = anime.nativeTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (anime.score > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = anime.formattedScore,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                        }
                    }
                    Text(
                        text = listOfNotNull(
                            anime.format.takeIf { it.isNotBlank() },
                            anime.seasonYear.takeIf { it > 0 }?.toString(),
                            anime.episodes.takeIf { it > 0 }?.let { "$it ep" },
                        ).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                if (anime.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = anime.genres.take(3).joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmberOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
