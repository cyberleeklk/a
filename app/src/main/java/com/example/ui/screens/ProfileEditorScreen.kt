package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.UserProfile
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassStatusIndicator
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ProfileThemes
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileEditorScreen(
    profile: UserProfile?,
    onSaveProfile: (
        displayName: String,
        username: String,
        bio: String,
        themeId: String,
        accentHex: String,
        profilePublic: Boolean,
        showHistory: Boolean,
        showFavorites: Boolean,
        allowDms: Boolean,
    ) -> Unit,
    onQueueImageMetadata: (slotType: String, caption: String) -> Unit,
    onBack: () -> Unit,
) {
    var displayName by rememberSaveable(profile?.userId) { mutableStateOf(profile?.displayName.orEmpty()) }
    var username by rememberSaveable(profile?.userId) { mutableStateOf(profile?.username.orEmpty()) }
    var bio by rememberSaveable(profile?.userId) { mutableStateOf(profile?.bio.orEmpty()) }
    var selectedTheme by rememberSaveable(profile?.userId) { mutableStateOf(profile?.profileTheme ?: ProfileThemes.OBSIDIAN) }
    var accentHex by rememberSaveable(profile?.userId) { mutableStateOf(profile?.accentHex ?: "#FF6B2B") }
    var profilePublic by rememberSaveable(profile?.userId) { mutableStateOf(profile?.privacyProfilePublic ?: true) }
    var showHistory by rememberSaveable(profile?.userId) { mutableStateOf(profile?.privacyShowHistory ?: false) }
    var showFavorites by rememberSaveable(profile?.userId) { mutableStateOf(profile?.privacyShowFavorites ?: true) }
    var allowDms by rememberSaveable(profile?.userId) { mutableStateOf(profile?.privacyAllowDms ?: true) }

    var previewAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var previewBannerUri by remember { mutableStateOf<Uri?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            previewAvatarUri = uri
            onQueueImageMetadata("AVATAR", "Local avatar preview selected")
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            previewBannerUri = uri
            onQueueImageMetadata("BANNER", "Local banner preview selected")
        }
    }

    val activeTheme = ProfileThemes.resolve(selectedTheme, accentHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(activeTheme.backgroundBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column {
                Text("Edit Profile", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Themes, photo previews, and privacy", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Avatar & Banner Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(activeTheme.cardTint)
                            .border(1.dp, activeTheme.borderTint, RoundedCornerShape(16.dp))
                            .clickable {
                                bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (previewBannerUri != null) {
                            AsyncImage(
                                model = previewBannerUri,
                                contentDescription = "Selected banner preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = activeTheme.primaryAccent)
                                Text("Tap to pick banner preview", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(activeTheme.primaryAccent.copy(alpha = 0.2f))
                                .border(2.dp, activeTheme.primaryAccent, CircleShape)
                                .clickable {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (previewAvatarUri != null) {
                                AsyncImage(
                                    model = previewAvatarUri,
                                    contentDescription = "Selected avatar preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = activeTheme.primaryAccent)
                            }
                        }
                        Text(
                            text = "Saved on this device for now. Cloud uploads aren't enabled yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassInput(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = "Display name",
                            placeholder = "Death Legion Member",
                        )
                        LiquidGlassInput(
                            value = username,
                            onValueChange = { username = it },
                            label = "Public username",
                            placeholder = "e.g., shadow_reader",
                            helperText = "Used for discovery & direct messages. Email is never shown publicly.",
                        )
                        LiquidGlassInput(
                            value = bio,
                            onValueChange = { bio = it.take(300) },
                            label = "Bio (${bio.length}/300)",
                            placeholder = "Tell fellow fans your favorite worlds...",
                            singleLine = false,
                        )
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = activeTheme.primaryAccent, modifier = Modifier.size(18.dp))
                        Text("Profile Theme (${activeTheme.displayName})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ProfileThemes.all) { theme ->
                            val isSelected = selectedTheme == theme.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(86.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(theme.backgroundBrush)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) theme.primaryAccent else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedTheme = theme.id }
                                    .padding(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(theme.accentBrush),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (selectedTheme == ProfileThemes.CUSTOM) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LiquidGlassInput(
                            value = accentHex,
                            onValueChange = { accentHex = it },
                            label = "Custom Accent Hex",
                            placeholder = "#FF6B2B",
                        )
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Privacy Controls", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    PrivacyToggleRow("Public profile discoverable by username", profilePublic) { profilePublic = it }
                    PrivacyToggleRow("Allow direct message requests", allowDms) { allowDms = it }
                    PrivacyToggleRow("Show favorite anime on profile", showFavorites) { showFavorites = it }
                    PrivacyToggleRow("Share watch history publicly", showHistory) { showHistory = it }
                }
            }

            item {
                GlassButton(
                    text = "Save Profile Changes",
                    onClick = {
                        onSaveProfile(
                            displayName.trim().ifBlank { "Death Legion Member" },
                            username.trim(),
                            bio.trim(),
                            selectedTheme,
                            accentHex.trim().ifBlank { "#FF6B2B" },
                            profilePublic,
                            showHistory,
                            showFavorites,
                            allowDms,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PrivacyToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
        )
    }
}
