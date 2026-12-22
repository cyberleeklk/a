package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.PersonalWatchingInsights
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun PersonalInsightsScreen(
    insights: PersonalWatchingInsights,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val maxGenreCount = (insights.topGenres.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("personal_insights_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "topbar") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                    borderColor = GlassBorderSubtle,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Watching Insights", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Private stats from your account activity", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "summary_grid") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${insights.completedCount}", style = MaterialTheme.typography.headlineMedium, color = StatusSuccess)
                    Text("Completed", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${insights.watchingCount}", style = MaterialTheme.typography.headlineMedium, color = EmberOrange)
                    Text("Watching", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${insights.collectionCount}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Lists", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }
        }

        item(key = "genres") {
            GlassCard(tone = GlassTone.DARK) {
                Text("Top genres", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                if (insights.topGenres.isEmpty()) {
                    Text("Add anime to your watchlist to see your genre breakdown.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    insights.topGenres.forEach { (genre, count) ->
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(genre, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text("$count title(s)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { count.toFloat() / maxGenreCount.toFloat() },
                                color = EmberOrange,
                                trackColor = Color(0x22FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }
            }
        }

        item(key = "milestones") {
            GlassCard(tone = GlassTone.DARK) {
                Text("Milestones", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                if (insights.milestones.isEmpty()) {
                    Text("Your viewing milestones show up here as you watch and save titles.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    insights.milestones.forEach { m ->
                        Text("• $m", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        }
    }
}
