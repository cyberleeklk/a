package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadEntity
import com.example.data.model.AuthorizedTestStreams
import com.example.ui.PlayerTarget
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onRefreshStatuses: () -> Unit,
    onEnqueueDownload: (AuthorizedTestStreams.OpenLicenseStream, String) -> Unit,
    onPlayOffline: (PlayerTarget) -> Unit,
    onRemoveDownload: (DownloadEntity) -> Unit,
) {
    var selectedQuality by remember { mutableStateOf("1080P") }

    // Periodically poll real Android DownloadManager progress while any download is active
    LaunchedEffect(downloads) {
        if (downloads.any { it.status == "DOWNLOADING" || it.status == "QUEUED" }) {
            while (true) {
                onRefreshStatuses()
                delay(2000L)
            }
        }
    }

    val totalBytes = remember(downloads) { downloads.sumOf { it.bytesDownloaded } }
    val totalMb = totalBytes / (1024.0 * 1024.0)
    val downloadableCatalog = remember { AuthorizedTestStreams.catalog.filter { it.downloadable } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("downloads_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Downloads", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                    Text(
                        text = "Offline library powered by Android DownloadManager",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
                GlassSurface(shape = CircleShape, tone = GlassTone.FROSTED) {
                    IconButton(onClick = onRefreshStatuses, modifier = Modifier.testTag("downloads_refresh_button")) {
                        Icon(Icons.Rounded.Refresh, "Refresh download progress", tint = TextPrimary)
                    }
                }
            }
        }

        // Storage Summary Card
        item(key = "storage") {
            GlassCard(tone = GlassTone.DARK, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, null, tint = EmberOrange, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Device Storage Used", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "${downloads.size} item(s) • 30-day license expiry policy",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextTertiary,
                            )
                        }
                    }
                    Text(
                        text = String.format("%.1f MB", totalMb),
                        style = MaterialTheme.typography.titleLarge,
                        color = EmberOrange,
                    )
                }
            }
        }

        // Quality selector for new authorized downloads
        item(key = "quality") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Quality:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                listOf("1080P", "720P", "480P").forEach { q ->
                    GlassPillChip(label = q, selected = selectedQuality == q, onClick = { selectedQuality = q })
                }
            }
        }

        // Saved Offline Queue
        if (downloads.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.OfflinePin,
                    title = "No downloads yet",
                    subtitle = "Save available videos here to watch offline.",
                )
            }
        } else {
            item(key = "queue_title") {
                Text("Offline Library", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
            items(downloads, key = { it.id }) { item ->
                val expiryText = remember(item.expiresAtMs) {
                    SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(item.expiresAtMs))
                }
                val isCompleted = item.status == "COMPLETED"
                GlassCard(tone = GlassTone.DARK, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = if (isCompleted) StatusSuccess else EmberOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${item.status} • ${item.quality}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCompleted) StatusSuccess else EmberOrange,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Expires $expiryText • ${item.licenseLabel}", style = MaterialTheme.typography.bodySmall, color = TextTertiary, maxLines = 1)
                        }
                        IconButton(onClick = { onRemoveDownload(item) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove download", tint = TextSecondary)
                        }
                    }
                    if (!isCompleted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { item.progressPct / 100f },
                            color = EmberOrange,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${item.progressPct}% downloaded", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    } else if (!item.localFileUri.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassButton(
                            text = "Play Offline",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            onClick = {
                                onPlayOffline(
                                    PlayerTarget(
                                        animeId = item.id.hashCode().and(0x7FFFFFFF).coerceAtLeast(1),
                                        title = item.title,
                                        episodeNumber = 1,
                                        episodeTitle = "Offline (${item.quality})",
                                        streamUrl = item.localFileUri,
                                        coverUrl = "",
                                        licenseLabel = "Offline • ${item.licenseLabel}",
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Authorized Downloadable Streams
        item(key = "catalog_header") {
            Text("Authorized Downloadable Media", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }
        items(downloadableCatalog, key = { "dl_${it.id}" }) { stream ->
            GlassCard(tone = GlassTone.SUBTLE, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stream.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(stream.license, style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        Text(stream.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassButton(
                        text = "Get",
                        leadingIcon = Icons.Rounded.Download,
                        onClick = { onEnqueueDownload(stream, selectedQuality) },
                    )
                }
            }
        }
    }
}
