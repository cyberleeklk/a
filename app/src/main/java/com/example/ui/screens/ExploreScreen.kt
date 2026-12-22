package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.data.model.AiringScheduleItem
import com.example.data.model.AnimeTitle
import com.example.data.model.ExploreFilters
import com.example.ui.UiState
import com.example.ui.components.AiringCalendarSection
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTabBar
import com.example.ui.components.SkeletonBox
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val GENRES = listOf("All", "Action", "Adventure", "Fantasy", "Sci-Fi", "Thriller", "Drama", "Romance", "Mystery", "Supernatural")
private val FORMAT_TABS = listOf("All", "TV", "Movie", "OVA", "ONA")
private val SORT_OPTIONS = listOf("Popular" to "POPULARITY_DESC", "Top Rated" to "SCORE_DESC", "Trending" to "TRENDING_DESC", "A-Z" to "TITLE_ROMAJI")
private val STATUS_OPTIONS = listOf("Any Status" to null, "Airing" to "RELEASING", "Completed" to "FINISHED", "Upcoming" to "NOT_YET_RELEASED")

@Composable
fun ExploreScreen(
    exploreState: UiState<List<AnimeTitle>>,
    calendarState: UiState<List<AiringScheduleItem>> = UiState.Loading,
    watchlistIds: Set<Int> = emptySet(),
    filters: ExploreFilters,
    onFiltersChange: (ExploreFilters) -> Unit,
    onAnimeClick: (AnimeTitle) -> Unit,
    onOpenSearch: () -> Unit = {},
    onRetry: () -> Unit,
    onRetryCalendar: () -> Unit = {},
) {
    var modeTab by rememberSaveable { mutableIntStateOf(0) }
    val selectedFormatIndex = when (filters.format) {
        "TV" -> 1
        "MOVIE" -> 2
        "OVA" -> 3
        "ONA" -> 4
        else -> 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("explore_screen"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Explore",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                LiquidIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search anime",
                    onClick = onOpenSearch,
                    iconSize = 21.dp,
                    testTag = "explore_search_button",
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlassTabBar(
                tabs = listOf("Browse", "Calendar"),
                selectedIndex = modeTab,
                onSelect = { modeTab = it },
            )
            if (modeTab == 0) {
                Spacer(modifier = Modifier.height(10.dp))
                GlassTabBar(
                    tabs = FORMAT_TABS,
                    selectedIndex = selectedFormatIndex,
                    onSelect = { idx ->
                        val newFormat = when (idx) {
                            1 -> "TV"
                            2 -> "MOVIE"
                            3 -> "OVA"
                            4 -> "ONA"
                            else -> null
                        }
                        onFiltersChange(filters.copy(format = newFormat))
                    },
                )
            }
        }

        if (modeTab == 1) {
            AiringCalendarSection(
                calendarState = calendarState,
                watchlistIds = watchlistIds,
                onAnimeClick = onAnimeClick,
                onRetry = onRetryCalendar,
                modifier = Modifier.weight(1f),
            )
            return@Column
        }

        // Genre filter rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GENRES) { genre ->
                val selected = (genre == "All" && filters.genre == null) || filters.genre == genre
                GlassPillChip(
                    label = genre,
                    selected = selected,
                    onClick = {
                        onFiltersChange(filters.copy(genre = if (genre == "All") null else genre))
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Sort + status row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SORT_OPTIONS) { (label, sortKey) ->
                GlassPillChip(
                    label = label,
                    selected = filters.sort == sortKey,
                    onClick = { onFiltersChange(filters.copy(sort = sortKey)) },
                )
            }
            items(STATUS_OPTIONS) { (label, statusKey) ->
                GlassPillChip(
                    label = label,
                    selected = filters.status == statusKey && statusKey != null,
                    onClick = { onFiltersChange(filters.copy(status = statusKey)) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (exploreState) {
            is UiState.Loading -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(9) {
                        SkeletonBox(modifier = Modifier.height(190.dp), cornerRadius = 18.dp)
                    }
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.ExploreOff,
                        title = "Could not load catalog",
                        subtitle = exploreState.message,
                        actionLabel = "Retry",
                        onAction = onRetry,
                    )
                }
            }

            is UiState.Success -> {
                if (exploreState.data.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ExploreOff,
                            title = "No matching anime",
                            subtitle = "Try clearing one of your genre or release status filters.",
                            actionLabel = "Reset Filters",
                            onAction = { onFiltersChange(ExploreFilters()) },
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 116.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(exploreState.data, key = { it.id }) { anime ->
                            AnimePosterCard(
                                anime = anime,
                                onClick = { onAnimeClick(anime) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
