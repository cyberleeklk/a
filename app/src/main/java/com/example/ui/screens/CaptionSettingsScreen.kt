package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CaptionFontChoice
import com.example.data.local.CaptionPosition
import com.example.data.local.CaptionStyleSettings
import com.example.data.subtitle.SubtitleParser
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTone
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NotoSansSinhalaFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.PlusJakartaFamily
import com.example.ui.theme.ProfileThemes
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun CaptionSettingsScreen(
    currentSettings: CaptionStyleSettings,
    onSave: (CaptionStyleSettings) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var draft by remember(currentSettings) { mutableStateOf(currentSettings) }

    val primaryFont = when (draft.fontChoice) {
        CaptionFontChoice.SINHALA_NOTO.key -> NotoSansSinhalaFamily
        CaptionFontChoice.OUTFIT.key -> OutfitFamily
        CaptionFontChoice.JETBRAINS_MONO.key -> JetBrainsMonoFamily
        else -> PlusJakartaFamily
    }
    val textColor = ProfileThemes.parseHexColorOrNull(draft.textColorHex) ?: Color.White
    val secondaryTextColor = ProfileThemes.parseHexColorOrNull(draft.secondaryTextColorHex) ?: Color(0xFFFFD27D)
    val bgColor = (ProfileThemes.parseHexColorOrNull(draft.backgroundColorHex) ?: Color.Black)
        .copy(alpha = draft.backgroundOpacity.coerceIn(0f, 1f))

    val previewText = when (draft.primaryLanguageCode) {
        "si" -> SubtitleParser.previewSinhalaSample
        "ja" -> SubtitleParser.previewJapaneseSample
        "ta" -> SubtitleParser.previewTamilSample
        "hi" -> SubtitleParser.previewHindiSample
        else -> SubtitleParser.previewEnglishSample
    }
    val secondaryPreview = when (draft.secondaryLanguageCode) {
        "si" -> SubtitleParser.previewSinhalaSample
        "ja" -> SubtitleParser.previewJapaneseSample
        "ta" -> SubtitleParser.previewTamilSample
        "hi" -> SubtitleParser.previewHindiSample
        else -> SubtitleParser.previewEnglishSample
    }

    val previewAlignment = when (draft.position) {
        CaptionPosition.TOP.key -> Alignment.TopCenter
        CaptionPosition.LOWER_CENTER.key -> Alignment.Center
        else -> Alignment.BottomCenter
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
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
            Column(modifier = Modifier.weight(1f)) {
                Text("Captions & Sinhala", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Live dual-subtitle appearance & sync studio", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            IconButton(onClick = { onReset() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset defaults", tint = TextSecondary)
            }
        }

        // Live Caption Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, GlassBorderLight, RoundedCornerShape(22.dp)),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_creator_banner_1797842991010),
                contentDescription = "Caption preview backdrop",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 16.dp, vertical = (draft.verticalMarginDp / 2f).dp),
                contentAlignment = previewAlignment,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = previewText,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            fontFamily = if (draft.primaryLanguageCode == "si") NotoSansSinhalaFamily else primaryFont,
                            fontSize = draft.fontSizeSp.sp,
                            fontWeight = if (draft.boldText) FontWeight.Bold else FontWeight.Normal,
                            lineHeight = (draft.fontSizeSp * draft.lineSpacingMultiplier).sp,
                            color = textColor,
                            shadow = if (draft.shadowEnabled) Shadow(
                                color = Color.Black,
                                offset = Offset(1.5f, 1.5f),
                                blurRadius = 4f,
                            ) else null,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(bgColor)
                            .border(
                                width = if (draft.outlineEnabled) 1.dp else 0.dp,
                                color = if (draft.outlineEnabled) Color.Black.copy(alpha = 0.7f) else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                    if (draft.dualSubtitlesEnabled) {
                        Spacer(modifier = Modifier.height(draft.dualSpacingDp.dp))
                        Text(
                            text = secondaryPreview,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                fontFamily = if (draft.secondaryLanguageCode == "si") NotoSansSinhalaFamily else PlusJakartaFamily,
                                fontSize = draft.secondaryFontSizeSp.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryTextColor,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(bgColor)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Primary Language", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CaptionStyleSettings.supportedLanguages) { (code, label) ->
                            GlassPillChip(
                                label = label,
                                selected = draft.primaryLanguageCode == code,
                                onClick = { draft = draft.copy(primaryLanguageCode = code) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dual Subtitles", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Display secondary track below primary (e.g., Sinhala + English)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Switch(
                            checked = draft.dualSubtitlesEnabled,
                            onCheckedChange = { draft = draft.copy(dualSubtitlesEnabled = it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                        )
                    }
                    if (draft.dualSubtitlesEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CaptionStyleSettings.supportedLanguages) { (code, label) ->
                                GlassPillChip(
                                    label = label,
                                    selected = draft.secondaryLanguageCode == code,
                                    onClick = { draft = draft.copy(secondaryLanguageCode = code) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Typography & Size (${draft.fontSizeSp.toInt()}sp)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = draft.fontSizeSp,
                        onValueChange = { draft = draft.copy(fontSizeSp = it) },
                        valueRange = 13f..30f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CaptionFontChoice.entries) { font ->
                            GlassPillChip(
                                label = font.label,
                                selected = draft.fontChoice == font.key,
                                onClick = { draft = draft.copy(fontChoice = font.key) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Bold text", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = draft.boldText,
                            onCheckedChange = { draft = draft.copy(boldText = it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                        )
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Colors & Background Opacity (${(draft.backgroundOpacity * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf("#FFFFFF", "#FFD27D", "#7DD3FC", "#86EFAC", "#FCA5A5").forEach { hex ->
                            val c = ProfileThemes.parseHexColorOrNull(hex) ?: Color.White
                            val selected = draft.textColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (selected) 3.dp else 1.dp, if (selected) EmberOrange else Color.White.copy(alpha = 0.3f), CircleShape)
                                    .clickable { draft = draft.copy(textColorHex = hex) },
                            )
                        }
                    }
                    Slider(
                        value = draft.backgroundOpacity,
                        onValueChange = { draft = draft.copy(backgroundOpacity = it) },
                        valueRange = 0f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Drop shadow", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = draft.shadowEnabled,
                            onCheckedChange = { draft = draft.copy(shadowEnabled = it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Subtle outline box", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = draft.outlineEnabled,
                            onCheckedChange = { draft = draft.copy(outlineEnabled = it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = EmberOrange),
                        )
                    }
                }
            }

            item {
                GlassCard(tone = GlassTone.DARK) {
                    Text("Position & Timing Sync (${draft.delayOffsetMs} ms)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CaptionPosition.entries) { pos ->
                            GlassPillChip(
                                label = pos.label,
                                selected = draft.position == pos.key,
                                onClick = { draft = draft.copy(position = pos.key) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = draft.delayOffsetMs.toFloat(),
                        onValueChange = { draft = draft.copy(delayOffsetMs = it.toInt()) },
                        valueRange = -5000f..5000f,
                        colors = SliderDefaults.colors(thumbColor = EmberOrange, activeTrackColor = EmberOrange),
                    )
                    Text(
                        text = "Tip: Negative values show captions earlier; positive values delay them. Subtitles only appear when a licensed track is available for that language.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = "Reset",
                        style = GlassButtonStyle.SECONDARY,
                        onClick = { onReset() },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Save Style",
                        onClick = { onSave(draft) },
                        modifier = Modifier.weight(1.4f),
                    )
                }
            }
        }
    }
}
