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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.auth.ProviderConnectionState
import com.example.auth.ProviderStatusItem
import com.example.data.deathlegion.AppReleaseInfo
import com.example.data.deathlegion.DeveloperApplication
import com.example.data.model.CreatorSubmission
import com.example.data.model.FeaturedSlide
import com.example.data.model.PlatformConfig
import com.example.ui.UiState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTabBar
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AdminConsoleScreen(
    isAdmin: Boolean,
    platformConfigState: UiState<PlatformConfig>,
    adminSubmissionsState: UiState<List<CreatorSubmission>>,
    adminDeveloperApps: List<DeveloperApplication> = emptyList(),
    providerStatuses: List<ProviderStatusItem> = emptyList(),
    pendingReviewCount: Int = 0,
    onSaveConfig: (PlatformConfig) -> Unit,
    onSaveHeroSlide: (FeaturedSlide) -> Unit,
    onReviewSubmission: (submissionId: String, status: String, notes: String) -> Unit,
    onRevokeDeveloperApp: (appId: String) -> Unit = {},
    onPublishRelease: (AppReleaseInfo) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()
    val submissions = (adminSubmissionsState as? UiState.Success)?.data.orEmpty()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    var premiumLkr by remember(config.premiumMonthlyLkr) { mutableStateOf(config.premiumMonthlyLkr.toString()) }
    var ultimateLkr by remember(config.ultimateMonthlyLkr) { mutableStateOf(config.ultimateMonthlyLkr.toString()) }
    var creatorShare by remember(config.creatorRevenueSharePct) { mutableStateOf(config.creatorRevenueSharePct.toString()) }
    var dailyCoins by remember(config.dailyCheckinCoins) { mutableStateOf(config.dailyCheckinCoins.toString()) }
    var adCoins by remember(config.rewardedAdCoins) { mutableStateOf(config.rewardedAdCoins.toString()) }
    var nativeAds by remember(config.nativeAdsEnabled) { mutableStateOf(config.nativeAdsEnabled) }
    var prerollAds by remember(config.prerollAdsEnabled) { mutableStateOf(config.prerollAdsEnabled) }

    var heroAnimeId by remember { mutableStateOf("154587") }
    var heroTitle by remember { mutableStateOf("") }
    var heroSynopsis by remember { mutableStateOf("") }
    var heroBanner by remember { mutableStateOf("") }
    var heroStream by remember { mutableStateOf("") }

    var reviewNoteDraft by remember { mutableStateOf("") }

    var relVersionName by remember { mutableStateOf("") }
    var relVersionCode by remember { mutableStateOf((BuildConfig.VERSION_CODE + 1).toString()) }
    var relChannel by remember { mutableStateOf("STABLE") }
    var relDate by remember { mutableStateOf("2026-12-21") }
    var relNotes by remember { mutableStateOf("") }
    var relStoreUrl by remember { mutableStateOf("") }
    var relSecurityUpdate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("admin_console_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Text("Admin Console", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Admin access verified", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                }
            }
        }

        if (!isAdmin) {
            item(key = "denied") {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Access Restricted", style = MaterialTheme.typography.titleLarge, color = StatusError)
                    Text("Only verified Death Legion administrators may access platform controls.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            return@LazyColumn
        }

        item(key = "admin_tabs") {
            GlassTabBar(
                tabs = listOf("Platform", "Reviews", "Releases", "Apps"),
                selectedIndex = activeTab,
                onSelect = { activeTab = it },
            )
        }

        when (activeTab) {
            0 -> {
                item(key = "monetization_cfg") {
                    GlassCard(tone = GlassTone.DARK) {
                        Text("Pricing & rewards", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = premiumLkr, onValueChange = { premiumLkr = it }, label = { Text("Premium LKR") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = ultimateLkr, onValueChange = { ultimateLkr = it }, label = { Text("Ultimate LKR") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = creatorShare, onValueChange = { creatorShare = it }, label = { Text("Creator %") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = dailyCoins, onValueChange = { dailyCoins = it }, label = { Text("Daily DC") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = adCoins, onValueChange = { adCoins = it }, label = { Text("Ad DC") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Native ad slots", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = nativeAds, onCheckedChange = { nativeAds = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Pre-roll ad slots", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prerollAds, onCheckedChange = { prerollAds = it })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassButton(
                            text = "Save config",
                            leadingIcon = Icons.Rounded.Save,
                            onClick = {
                                onSaveConfig(
                                    config.copy(
                                        premiumMonthlyLkr = premiumLkr.toLongOrNull() ?: config.premiumMonthlyLkr,
                                        ultimateMonthlyLkr = ultimateLkr.toLongOrNull() ?: config.ultimateMonthlyLkr,
                                        creatorRevenueSharePct = creatorShare.toLongOrNull() ?: config.creatorRevenueSharePct,
                                        dailyCheckinCoins = dailyCoins.toLongOrNull() ?: config.dailyCheckinCoins,
                                        rewardedAdCoins = adCoins.toLongOrNull() ?: config.rewardedAdCoins,
                                        nativeAdsEnabled = nativeAds,
                                        prerollAdsEnabled = prerollAds,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "hero_publisher") {
                    GlassCard(tone = GlassTone.DARK) {
                        Text("Publish featured slide", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = heroAnimeId, onValueChange = { heroAnimeId = it }, label = { Text("Anime ID") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = heroSynopsis, onValueChange = { heroSynopsis = it }, label = { Text("Short synopsis") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = heroBanner, onValueChange = { heroBanner = it }, label = { Text("Banner HTTPS URL") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = heroStream, onValueChange = { heroStream = it }, label = { Text("Optional stream URL") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassButton(
                            text = "Publish slide",
                            onClick = {
                                onSaveHeroSlide(
                                    FeaturedSlide(
                                        animeId = heroAnimeId.toLongOrNull() ?: 1L,
                                        title = heroTitle,
                                        synopsis = heroSynopsis,
                                        bannerUrl = heroBanner,
                                        genres = listOf("Featured"),
                                        releaseYear = 2026L,
                                        score = 90L,
                                        featuredLabel = "FEATURED",
                                        sortOrder = 0L,
                                        enabled = true,
                                        authorizedStreamUrl = heroStream,
                                        streamLicenseLabel = if (heroStream.isNotBlank()) "Authorized Featured Stream" else "",
                                    ),
                                )
                                heroTitle = ""
                                heroSynopsis = ""
                            },
                            enabled = heroTitle.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "security_overview") {
                    GlassCard(tone = GlassTone.DARK) {
                        Text("Security & sign-in status", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Pending creator reviews: $pendingReviewCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        providerStatuses.forEach { item ->
                            val badgeColor = when (item.state) {
                                ProviderConnectionState.CONNECTED -> StatusSuccess
                                ProviderConnectionState.NOT_CONFIGURED -> TextTertiary
                                ProviderConnectionState.NOT_LINKED -> EmberOrange
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(item.type.displayName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = if (item.state == ProviderConnectionState.NOT_CONFIGURED) "Not configured" else "Configured",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                item(key = "mod_note_input") {
                    OutlinedTextField(
                        value = reviewNoteDraft,
                        onValueChange = { reviewNoteDraft = it },
                        label = { Text("Review feedback note (sent to creator)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item(key = "mod_header") {
                    Text("Creator review queue (${submissions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                items(submissions, key = { it.id }) { sub ->
                    GlassCard(tone = GlassTone.SUBTLE) {
                        Text(sub.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${sub.creatorName} • ${sub.status}", style = MaterialTheme.typography.labelSmall, color = EmberOrange)
                        Text(sub.rightsDeclaration, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        if (sub.moderationNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Last note: ${sub.moderationNotes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Approve",
                                leadingIcon = Icons.Rounded.Check,
                                onClick = {
                                    onReviewSubmission(sub.id, "APPROVED", reviewNoteDraft)
                                    reviewNoteDraft = ""
                                },
                                modifier = Modifier.weight(1f),
                            )
                            GlassButton(
                                text = "Request edits",
                                leadingIcon = Icons.Rounded.Close,
                                style = GlassButtonStyle.SECONDARY,
                                onClick = {
                                    onReviewSubmission(sub.id, "REJECTED", reviewNoteDraft.ifBlank { "Please update rights or media details." })
                                    reviewNoteDraft = ""
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            2 -> {
                item(key = "release_publisher") {
                    GlassCard(tone = GlassTone.DARK) {
                        Text("Publish release notes", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = relVersionName, onValueChange = { relVersionName = it }, label = { Text("Version * (e.g. 1.1)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = relVersionCode, onValueChange = { relVersionCode = it.filter(Char::isDigit) }, label = { Text("Build # *") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("STABLE", "BETA", "INTERNAL").forEach { ch ->
                                GlassPillChip(label = ch, selected = relChannel == ch, onClick = { relChannel = ch })
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(value = relDate, onValueChange = { relDate = it }, label = { Text("Release date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = relNotes, onValueChange = { relNotes = it }, label = { Text("Changes (one per line)") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = relStoreUrl, onValueChange = { relStoreUrl = it }, label = { Text("Official HTTPS store URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Mark as security update", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = relSecurityUpdate, onCheckedChange = { relSecurityUpdate = it })
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassButton(
                            text = "Publish release",
                            enabled = relVersionName.isNotBlank() && (relVersionCode.toLongOrNull() ?: 0L) > 0L,
                            onClick = {
                                val lines = relNotes.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                onPublishRelease(
                                    AppReleaseInfo(
                                        versionName = relVersionName.trim(),
                                        versionCode = relVersionCode.toLongOrNull() ?: 1L,
                                        channel = relChannel,
                                        releaseDate = relDate.trim(),
                                        minSupportedVersionCode = 1L,
                                        features = lines,
                                        securityUpdate = relSecurityUpdate,
                                        storeUrl = relStoreUrl.trim(),
                                        packageId = BuildConfig.APPLICATION_ID,
                                        published = true,
                                    ),
                                )
                                relVersionName = ""
                                relNotes = ""
                                relStoreUrl = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            else -> {
                item(key = "dev_apps_header") {
                    Text("Registered developer apps (${adminDeveloperApps.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                items(adminDeveloperApps, key = { it.id }) { app ->
                    GlassCard(tone = GlassTone.SUBTLE) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(app.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.DARK) {
                                Text(app.status, style = MaterialTheme.typography.labelSmall, color = if (app.status == "ACTIVE") StatusSuccess else StatusError, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text("App ID: ${app.publicAppId}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        if (app.status != "REVOKED") {
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassButton(
                                text = "Revoke access",
                                leadingIcon = Icons.Rounded.Block,
                                style = GlassButtonStyle.SECONDARY,
                                onClick = { onRevokeDeveloperApp(app.id) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
