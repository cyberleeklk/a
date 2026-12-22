package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.deathlegion.AppReleaseInfo
import com.example.data.deathlegion.UpdateChannel
import com.example.data.deathlegion.UpdateCheckResult
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun UpdateCentreScreen(
    isAdmin: Boolean,
    releases: List<AppReleaseInfo>,
    updateResult: UpdateCheckResult?,
    isChecking: Boolean,
    onCheckUpdates: (UpdateChannel) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val allowedChannels = if (isAdmin) UpdateChannel.entries else listOf(UpdateChannel.STABLE)
    var selectedChannel by rememberSaveable { mutableStateOf(UpdateChannel.STABLE) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("update_centre_screen"),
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
                    Text("Updates & Changelog", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Check installed version and release notes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "installed") {
            GlassCard(tone = GlassTone.DARK) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Installed version", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        Text(
                            "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(32.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (allowedChannels.size > 1) {
                    Text("Release channel", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        allowedChannels.forEach { ch ->
                            GlassPillChip(
                                label = ch.label,
                                selected = selectedChannel == ch,
                                onClick = { selectedChannel = ch },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                GlassButton(
                    text = if (isChecking) "Checking…" else "Check for updates",
                    leadingIcon = Icons.Rounded.Refresh,
                    enabled = !isChecking,
                    onClick = { onCheckUpdates(selectedChannel) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "check_updates_button",
                )
            }
        }

        if (updateResult != null) {
            item(key = "result") {
                when (updateResult) {
                    is UpdateCheckResult.UpToDate -> {
                        GlassCard(tone = GlassTone.SUBTLE) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                                Text("You're up to date (${updateResult.channel.label})", style = MaterialTheme.typography.titleSmall, color = StatusSuccess)
                            }
                            if (updateResult.latest != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Latest published build: ${updateResult.latest.versionName} (${updateResult.latest.versionCode}).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                    is UpdateCheckResult.NoReleasesPublished -> {
                        GlassCard(tone = GlassTone.SUBTLE) {
                            Text("No ${updateResult.channel.label.lowercase()} release published yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("You are running the current installed build.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    is UpdateCheckResult.Error -> {
                        GlassCard(tone = GlassTone.SUBTLE) {
                            Text("Couldn't check for updates", style = MaterialTheme.typography.titleSmall, color = StatusError)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(updateResult.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    is UpdateCheckResult.UpdateAvailable -> {
                        val rel = updateResult.release
                        GlassCard(tone = GlassTone.DARK) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    if (updateResult.isRequired || rel.securityUpdate) Icons.Rounded.Security else Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (updateResult.isRequired) StatusError else EmberOrange,
                                )
                                Text(
                                    if (updateResult.isRequired) "Required update: ${rel.versionName}" else "Update available: ${rel.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Build ${rel.versionCode}  •  ${rel.releaseDate}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                updateResult.verificationReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateResult.manifestVerified) StatusSuccess else StatusWarning,
                            )
                            val targetUrl = rel.storeUrl.ifBlank { rel.apkUrl }
                            if (updateResult.manifestVerified && targetUrl.startsWith("https://")) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = if (rel.storeUrl.isNotBlank()) "Open store update" else "Open verified download",
                                    leadingIcon = Icons.Rounded.OpenInBrowser,
                                    style = GlassButtonStyle.PRIMARY,
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                        context.startActivity(intent)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "changelog_header") {
            Text("Release notes", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        val visibleReleases = releases.filter { isAdmin || it.channel.equals("STABLE", ignoreCase = true) }
        if (visibleReleases.isEmpty()) {
            item(key = "changelog_empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.History,
                    title = "No published release notes",
                    subtitle = "Verified release announcements and changelogs appear here once published.",
                )
            }
        } else {
            items(visibleReleases, key = { it.id }) { release ->
                ReleaseCard(release)
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: AppReleaseInfo) {
    GlassCard(tone = GlassTone.DARK) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${release.versionName} (Build ${release.versionCode})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                Text(
                    release.channel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (release.securityUpdate) StatusWarning else StatusInfo,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        if (release.releaseDate.isNotBlank()) {
            Text(release.releaseDate, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
        ReleaseSection("What's new", release.features)
        ReleaseSection("Improvements", release.improvements)
        ReleaseSection("Fixes", release.fixes)
        ReleaseSection("Security", release.securityNotes)
        ReleaseSection("Known issues", release.knownIssues)
    }
}

@Composable
private fun ReleaseSection(title: String, items: List<String>) {
    if (items.isEmpty()) return
    Spacer(modifier = Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.labelMedium, color = EmberOrange)
    Spacer(modifier = Modifier.height(2.dp))
    items.forEach { line ->
        Text("• $line", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
