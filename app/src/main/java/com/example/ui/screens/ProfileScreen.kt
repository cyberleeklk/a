package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import com.example.ui.components.LiquidGlassPasswordField
import com.example.ui.theme.ProfileThemes
import com.example.ui.theme.StatusError
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UserProfile
import com.example.data.model.WatchlistItem
import com.example.ui.UiState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    watchlistItems: List<WatchlistItem>,
    isAdmin: Boolean,
    onOpenRewards: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenCreatorStudio: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onOpenDeveloperPortal: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenSubtitleStudio: () -> Unit = {},
    onOpenWatchingInsights: () -> Unit = {},
    onOpenCommunities: () -> Unit = {},
    onOpenAiSettings: () -> Unit = {},
    onOpenProfileEditor: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenCaptionSettings: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onUpdatePreferences: (
        displayName: String?,
        notifyNewEpisodes: Boolean?,
        notifyReleases: Boolean?,
        autoplayNext: Boolean?,
        preferredQuality: String?,
        preferredAudio: String?,
        reducedMotion: Boolean?,
    ) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (currentPassword: String) -> Unit = {},
) {
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val activeTheme = ProfileThemes.resolve(profile.profileTheme, profile.accentHex)
    var showEditName by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var editedName by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onUpdatePreferences(null, granted, null, null, null, null, null)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.backgroundBrush)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Atmospheric Profile Banner
        item(key = "banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_profile_banner_1797842988694),
                    contentDescription = "Profile glass banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x55050507), Color(0xBB050507), ObsidianVoid)),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A1A22))
                                .border(2.dp, GlassBorderLight, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (profile.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = profile.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.Person, null, tint = TextSecondary, modifier = Modifier.size(34.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                IconButton(onClick = { showEditName = true }) {
                                    Icon(Icons.Rounded.Edit, "Edit name", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (profile.email.isNotBlank()) {
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.ACCENT) {
                                    Text(
                                        text = "${profile.planTier} PLAN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.FROSTED) {
                                    Text(
                                        text = "${profile.coinBalance} DC",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoinGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Stats Row
        item(key = "stats") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${watchlistItems.size}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Watchlist", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${watchlistItems.count { it.favorite }}", style = MaterialTheme.typography.headlineMedium, color = EmberOrange)
                    Text("Favorites", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                GlassCard(modifier = Modifier.weight(1f), tone = GlassTone.SUBTLE) {
                    Text("${profile.coinBalance}", style = MaterialTheme.typography.headlineMedium, color = CoinGold)
                    Text("Death Coins", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }
        }

        // Hub Navigation Cards
        item(key = "hubs") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileNavRow(
                    icon = Icons.Rounded.Palette,
                    iconTint = activeTheme.primaryAccent,
                    title = "Edit Profile & Themes",
                    subtitle = "Theme: ${activeTheme.displayName} • Avatar, bio, username & privacy",
                    onClick = onOpenProfileEditor,
                    testTag = "profile_editor_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Subtitles,
                    iconTint = StatusInfo,
                    title = "Captions & Sinhala",
                    subtitle = "Noto Sans Sinhala, dual subtitles, styling & delay sync",
                    onClick = onOpenCaptionSettings,
                    testTag = "profile_captions_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.CollectionsBookmark,
                    iconTint = EmberOrange,
                    title = "Anime Collections",
                    subtitle = "Watching, Completed, Plan to Watch & custom lists",
                    onClick = onOpenCollections,
                    testTag = "profile_collections_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.MailOutline,
                    iconTint = activeTheme.secondaryAccent,
                    title = "Messages",
                    subtitle = "Private direct & group conversations",
                    onClick = onOpenMessages,
                    testTag = "profile_messages_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Notifications,
                    iconTint = CoinGold,
                    title = "Notification Center",
                    subtitle = "Episode alerts, coin confirmations & updates",
                    onClick = onOpenNotifications,
                    testTag = "profile_notifications_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.MonetizationOn,
                    iconTint = CoinGold,
                    title = "Death Coins & Shop",
                    subtitle = "Daily calendar, cosmetic shop, inventory & ledger",
                    onClick = onOpenRewards,
                    testTag = "profile_rewards_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.WorkspacePremium,
                    iconTint = EmberOrange,
                    title = "Subscriptions & Billing",
                    subtitle = "Compare FREE, PREMIUM, ULTIMATE & CREATOR tiers",
                    onClick = onOpenSubscriptions,
                    testTag = "profile_subscriptions_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.VideoLibrary,
                    iconTint = StatusInfo,
                    title = "Creator Studio",
                    subtitle = "Drafts, submissions, processing status, and reviews",
                    onClick = onOpenCreatorStudio,
                    testTag = "profile_creator_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Code,
                    iconTint = TextSecondary,
                    title = "Developer Portal",
                    subtitle = "Apps, docs, service status, and test console",
                    onClick = onOpenDeveloperPortal,
                    testTag = "profile_developer_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.AutoAwesome,
                    iconTint = EmberOrange,
                    title = "Anime Assistant",
                    subtitle = "Chat, recommendations & voice in English, සිංහල, 日本語",
                    onClick = onOpenAiAssistant,
                    testTag = "profile_ai_assistant_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Translate,
                    iconTint = StatusInfo,
                    title = "Subtitle Studio",
                    subtitle = "Translate & check SRT/VTT files you own",
                    onClick = onOpenSubtitleStudio,
                    testTag = "profile_subtitle_studio_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Insights,
                    iconTint = StatusSuccess,
                    title = "Watching Insights",
                    subtitle = "Private stats from your watchlist and history",
                    onClick = onOpenWatchingInsights,
                    testTag = "profile_insights_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Groups,
                    iconTint = activeTheme.primaryAccent,
                    title = "Communities",
                    subtitle = "Anime groups, rules, and fan clubs",
                    onClick = onOpenCommunities,
                    testTag = "profile_communities_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Tune,
                    iconTint = TextSecondary,
                    title = "Assistant & Privacy",
                    subtitle = "Language, personalization & chat history",
                    onClick = onOpenAiSettings,
                    testTag = "profile_ai_settings_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.Security,
                    iconTint = StatusSuccess,
                    title = "Security",
                    subtitle = "Sign-in methods, sessions, and activity",
                    onClick = onOpenSecurity,
                    testTag = "profile_security_row",
                )
                ProfileNavRow(
                    icon = Icons.Rounded.SystemUpdate,
                    iconTint = EmberOrange,
                    title = "Updates & Changelog",
                    subtitle = "Installed version, update check, and release notes",
                    onClick = onOpenUpdates,
                    testTag = "profile_updates_row",
                )
                if (isAdmin) {
                    ProfileNavRow(
                        icon = Icons.Rounded.AdminPanelSettings,
                        iconTint = StatusSuccess,
                        title = "Admin Console",
                        subtitle = "Slides, reviews, releases, and developer apps",
                        onClick = onOpenAdminConsole,
                        testTag = "profile_admin_row",
                    )
                }
            }
        }

        // Playback Preferences
        item(key = "playback_prefs") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                tone = GlassTone.DARK,
            ) {
                Text("Playback & Accessibility", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Default Quality", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AUTO", "1080P", "720P", "480P").forEach { q ->
                        GlassPillChip(
                            label = q,
                            selected = profile.preferredQuality == q,
                            onClick = { onUpdatePreferences(null, null, null, null, q, null, null) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Audio Preference", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("SUB" to "Japanese (Sub)", "DUB" to "English (Dub)").forEach { (code, label) ->
                        GlassPillChip(
                            label = label,
                            selected = profile.preferredAudio == code,
                            onClick = { onUpdatePreferences(null, null, null, null, null, code, null) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                PreferenceToggleRow(
                    title = "Auto-play next episode",
                    checked = profile.autoplayNext,
                    onCheckedChange = { onUpdatePreferences(null, null, null, it, null, null, null) },
                )
                PreferenceToggleRow(
                    title = "Reduced motion animations",
                    subtitle = "Disables parallax and continuous carousel transitions",
                    checked = profile.reducedMotion,
                    onCheckedChange = { onUpdatePreferences(null, null, null, null, null, null, it) },
                )
            }
        }

        // Notifications
        item(key = "notif_prefs") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                tone = GlassTone.DARK,
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                PreferenceToggleRow(
                    title = "New episode alerts",
                    subtitle = "Requires Android notification permission",
                    checked = profile.notifyNewEpisodes,
                    onCheckedChange = { checked ->
                        if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdatePreferences(null, checked, null, null, null, null, null)
                        }
                    },
                )
                PreferenceToggleRow(
                    title = "Seasonal & release reminders",
                    checked = profile.notifyReleases,
                    onCheckedChange = { onUpdatePreferences(null, null, it, null, null, null, null) },
                )
            }
        }

        // Sign Out & Delete Account
        item(key = "sign_out") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    text = "Sign Out",
                    leadingIcon = Icons.AutoMirrored.Rounded.ExitToApp,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_sign_out_button",
                )
                com.example.ui.liquid.LiquidButton(
                    text = "Delete Account",
                    leadingIcon = Icons.Rounded.DeleteForever,
                    variant = com.example.ui.liquid.LiquidButtonVariant.DESTRUCTIVE,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_delete_account_button",
                )
            }
        }
    }

    if (showEditName) {
        GlassModal(onDismiss = { showEditName = false }, title = "Edit Display Name") {
            OutlinedTextField(
                value = editedName,
                onValueChange = { editedName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
            GlassButton(
                text = "Save",
                onClick = {
                    onUpdatePreferences(editedName, null, null, null, null, null, null)
                    showEditName = false
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDeleteConfirm) {
        GlassModal(onDismiss = { showDeleteConfirm = false }, title = "Delete Account Permanently") {
            Text(
                text = "Enter your password to permanently delete your account. This can't be undone.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusError,
            )
            Spacer(modifier = Modifier.height(12.dp))
            LiquidGlassPasswordField(
                value = deletePassword,
                onValueChange = { deletePassword = it },
                label = "Current password",
                placeholder = "Confirm password",
            )
            Spacer(modifier = Modifier.height(14.dp))
            com.example.ui.liquid.LiquidButton(
                text = "Confirm Deletion",
                variant = com.example.ui.liquid.LiquidButtonVariant.DESTRUCTIVE,
                enabled = deletePassword.isNotBlank(),
                onClick = {
                    onDeleteAccount(deletePassword)
                    deletePassword = ""
                    showDeleteConfirm = false
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_confirm_delete_button",
            )
        }
    }
}

@Composable
private fun ProfileNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    GlassCard(
        onClick = onClick,
        tone = GlassTone.DARK,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = TextTertiary)
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = EmberOrange,
            ),
        )
    }
}
