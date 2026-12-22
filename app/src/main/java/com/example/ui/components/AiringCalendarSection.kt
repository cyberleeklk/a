package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AiringScheduleItem
import com.example.data.model.AnimeTitle
import com.example.ui.UiState
import com.example.ui.liquid.LiquidFilterCapsule
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AiringCalendarSection(
    calendarState: UiState<List<AiringScheduleItem>>,
    watchlistIds: Set<Int>,
    onAnimeClick: (AnimeTitle) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var followedOnly by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.calendar_local_time_note),
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            LiquidFilterCapsule(
                label = stringResource(R.string.calendar_followed_only),
                selected = followedOnly,
                onClick = { followedOnly = !followedOnly },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (calendarState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(5) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth().height(84.dp), cornerRadius = 18.dp)
                    }
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Schedule unavailable",
                        subtitle = calendarState.message,
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = onRetry,
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(calendarState.data, followedOnly, watchlistIds) {
                    if (followedOnly) calendarState.data.filter { it.animeId in watchlistIds }
                    else calendarState.data
                }
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.CalendarMonth,
                            title = stringResource(R.string.empty_default_title),
                            subtitle = if (followedOnly) {
                                "None of the anime in your watchlist have upcoming episodes this week."
                            } else {
                                stringResource(R.string.calendar_empty)
                            },
                        )
                    }
                } else {
                    val dayFormat = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }
                    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
                    val grouped = remember(filtered) {
                        filtered.groupBy { dayFormat.format(Date(it.airingAtEpochSec * 1000L)) }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 116.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        grouped.forEach { (dayLabel, entries) ->
                            item(key = "day_$dayLabel") {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = EmberOrange,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                )
                            }
                            items(entries, key = { it.id }) { item ->
                                val timeText = remember(item.airingAtEpochSec) {
                                    timeFormat.format(Date(item.airingAtEpochSec * 1000L))
                                }
                                GlassCard(
                                    tone = GlassTone.DARK,
                                    contentPadding = PaddingValues(10.dp),
                                    onClick = {
                                        onAnimeClick(
                                            AnimeTitle(
                                                id = item.animeId,
                                                title = item.title,
                                                coverUrl = item.coverUrl,
                                                bannerUrl = item.coverUrl,
                                                format = item.format,
                                                score = item.score,
                                            ),
                                        )
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        AsyncImage(
                                            model = item.coverUrl,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 52.dp, height = 74.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(CharcoalCard),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "Episode ${item.episode} • ${item.format}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = null,
                                                    tint = EmberOrange,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = timeText,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = EmberOrange,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
