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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.AiSettings
import com.example.ai.AiUsageSummary
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AiSettingsScreen(
    settings: AiSettings,
    usage: AiUsageSummary,
    onUpdateSettings: (AiSettings) -> Unit,
    onClearRecommendationSignals: () -> Unit,
    onDeleteAllConversations: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("ai_settings_screen"),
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
                    Text("Assistant & Privacy", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Language, voice, personalization & chat data", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "toggles") {
            GlassCard(tone = GlassTone.DARK) {
                SettingToggleRow(
                    title = "Enable assistant",
                    subtitle = "Turns chat, search help, and subtitle tools on or off",
                    checked = settings.assistantEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(assistantEnabled = it)) },
                )
                SettingToggleRow(
                    title = "Personalize recommendations",
                    subtitle = "Use your watchlist and saved genres privately",
                    checked = settings.personalizationEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(personalizationEnabled = it)) },
                )
                SettingToggleRow(
                    title = "Hide spoilers by default",
                    subtitle = "Keep replies and summaries spoiler-free",
                    checked = settings.hideSpoilersByDefault,
                    onCheckedChange = { onUpdateSettings(settings.copy(hideSpoilersByDefault = it)) },
                )
                SettingToggleRow(
                    title = "Read replies aloud",
                    subtitle = "Automatically play spoken replies when voice is used",
                    checked = settings.voiceAutoSpeak,
                    onCheckedChange = { onUpdateSettings(settings.copy(voiceAutoSpeak = it)) },
                )
            }
        }

        item(key = "language") {
            GlassCard(tone = GlassTone.DARK) {
                Text("Reply language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("auto" to "Auto", "en" to "English", "si" to "සිංහල", "ja" to "日本語").forEach { (code, label) ->
                        GlassPillChip(
                            label = label,
                            selected = settings.preferredLanguage == code,
                            onClick = { onUpdateSettings(settings.copy(preferredLanguage = code)) },
                        )
                    }
                }
            }
        }

        item(key = "status") {
            GlassCard(tone = GlassTone.SUBTLE) {
                Text("Service & usage", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Requests today: ${usage.requestsToday}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text("Total recorded requests: ${usage.totalRequests}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                if (usage.lastModelUsed.isNotBlank()) {
                    Text("Assistant status: Active", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Requests are verified securely with no private API keys stored in the app. Your watch history is never shared with other users.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
        }

        item(key = "data_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Reset recommendation preferences",
                    leadingIcon = Icons.Rounded.RestartAlt,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = onClearRecommendationSignals,
                    modifier = Modifier.fillMaxWidth(),
                )
                GlassButton(
                    text = "Delete all chat history",
                    leadingIcon = Icons.Rounded.DeleteSweep,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = onDeleteAllConversations,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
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
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
