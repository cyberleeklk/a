package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.SubtitleCue
import com.example.ai.SubtitleParser
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun AiSubtitleStudioScreen(
    cues: List<SubtitleCue>,
    isTranslating: Boolean,
    errorMessage: String?,
    onImportRaw: (String) -> Unit,
    onTranslate: (sourceLang: String, targetLang: String, glossary: String) -> Unit,
    onUpdateCueTranslation: (cueIndex: Int, newText: String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var sourceLang by remember { mutableStateOf("Japanese") }
    var targetLang by remember { mutableStateOf("Sinhala") }
    var glossary by remember { mutableStateOf("") }
    var exportFormat by remember { mutableStateOf("SRT") }

    val issues = remember(cues) { SubtitleParser.detectIssues(cues) }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onImportRaw)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(if (exportFormat == "VTT") "text/vtt" else "application/x-subrip"),
    ) { uri ->
        if (uri != null && cues.isNotEmpty()) {
            val content = if (exportFormat == "VTT") SubtitleParser.exportVtt(cues) else SubtitleParser.exportSrt(cues)
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("subtitle_studio_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Text("Subtitle Studio", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Import, translate & check authorized SRT/VTT files", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "disclaimer") {
            GlassCard(tone = GlassTone.SUBTLE) {
                Text(
                    "Only import subtitles you own or have permission to edit. Translations preserve exact timestamps and are marked as drafts for your review — never official studio tracks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarning,
                )
            }
        }

        item(key = "controls") {
            GlassCard(tone = GlassTone.DARK) {
                GlassButton(
                    text = "Import SRT or VTT file",
                    leadingIcon = Icons.Rounded.UploadFile,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = { openLauncher.launch(arrayOf("text/*", "application/*")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Source language", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Japanese", "English", "Sinhala").forEach { lang ->
                        GlassPillChip(label = lang, selected = sourceLang == lang, onClick = { sourceLang = lang })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Target language", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Sinhala", "English", "Japanese").forEach { lang ->
                        GlassPillChip(label = lang, selected = targetLang == lang, onClick = { targetLang = lang })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = glossary,
                    onValueChange = { glossary = it },
                    label = { Text("Character names / glossary (optional)") },
                    placeholder = { Text("e.g. Sung Jinwoo, Frieren") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = if (isTranslating) "Translating..." else "Translate cues (${cues.size})",
                    leadingIcon = Icons.Rounded.Translate,
                    enabled = cues.isNotEmpty() && !isTranslating && sourceLang != targetLang,
                    onClick = { onTranslate(sourceLang, targetLang, glossary) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        }

        if (cues.isNotEmpty()) {
            item(key = "export_card") {
                GlassCard(tone = GlassTone.DARK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (issues.isEmpty()) "No timing issues detected" else "${issues.size} timing issue(s) found",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (issues.isEmpty()) StatusSuccess else StatusWarning,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("SRT", "VTT").forEach { fmt ->
                                GlassPillChip(label = fmt, selected = exportFormat == fmt, onClick = { exportFormat = fmt })
                            }
                        }
                    }
                    if (issues.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        issues.take(4).forEach { issue ->
                            Text("• ${issue.message}", style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassButton(
                        text = "Export $exportFormat",
                        leadingIcon = Icons.Rounded.Download,
                        onClick = { exportLauncher.launch("subtitles_draft.${exportFormat.lowercase()}") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            itemsIndexed(cues, key = { _, cue -> "${cue.index}_${cue.startMs}" }) { _, cue ->
                GlassCard(tone = GlassTone.SUBTLE, contentPadding = PaddingValues(12.dp)) {
                    Text(
                        "#${cue.index}  •  ${SubtitleParser.formatTimestamp(cue.startMs, comma = true)} → ${SubtitleParser.formatTimestamp(cue.endMs, comma = true)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(cue.text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = cue.translatedText,
                        onValueChange = { onUpdateCueTranslation(cue.index, it) },
                        label = { Text("Draft translation ($targetLang)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
