package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiCallState
import com.example.ai.AiConversation
import com.example.ai.AiMessageRecord
import com.example.ai.AiSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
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

private val ASSISTANT_PROMPTS = listOf(
    "What should I watch next?",
    "Find short fantasy anime",
    "Anime like Solo Leveling, less violent",
    "හොඳ fantasy anime එකක් කියන්න",
)

@Composable
fun AiAssistantScreen(
    settings: AiSettings,
    conversations: List<AiConversation>,
    messages: List<AiMessageRecord>,
    streamState: AiCallState<String>,
    activeConversationId: String?,
    isListeningVoice: Boolean,
    onSendMessage: (String) -> Unit,
    onStopGenerating: () -> Unit,
    onRetryLast: () -> Unit,
    onNewConversation: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var draft by remember { mutableStateOf("") }
    var showHistory by remember { mutableStateOf(false) }
    var historyFilter by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartVoiceInput()
    }

    val isBusy = streamState is AiCallState.Loading || streamState is AiCallState.Streaming
    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty() || streamState is AiCallState.Streaming) {
            runCatching { listState.animateScrollToItem((messages.size + 1).coerceAtLeast(0)) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("ai_assistant_screen"),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                borderColor = GlassBorderSubtle,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Anime Assistant", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    if (settings.assistantEnabled) "English • සිංහල • 日本語" else "Turned off in settings",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.assistantEnabled) StatusSuccess else StatusError,
                )
            }
            IconButton(onClick = onNewConversation) {
                Icon(Icons.Rounded.AddComment, "New chat", tint = TextSecondary)
            }
            IconButton(onClick = { showHistory = true }) {
                Icon(Icons.Rounded.History, "History", tint = TextSecondary)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, "Assistant settings", tint = TextSecondary)
            }
        }

        // Suggestions
        AnimatedVisibility(visible = messages.isEmpty() && !isBusy) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Try asking", style = MaterialTheme.typography.labelMedium, color = TextTertiary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ASSISTANT_PROMPTS) { prompt ->
                        GlassPillChip(
                            label = prompt,
                            selected = false,
                            onClick = { if (settings.assistantEnabled) onSendMessage(prompt) },
                        )
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty() && streamState is AiCallState.Idle) {
                item(key = "welcome") {
                    GlassCard(tone = GlassTone.DARK) {
                        Text("Ask anything about anime", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Get spoiler-free explanations, mood picks, short series ideas, or Sinhala/English help. Responses come straight from the connected model.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 310.dp),
                        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
                    ) {
                        GlassSurface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (isUser) 18.dp else 6.dp,
                                bottomEnd = if (isUser) 6.dp else 18.dp,
                            ),
                            tone = if (isUser) GlassTone.ACCENT else GlassTone.DARK,
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.error) StatusError else TextPrimary,
                                )
                            }
                        }

                        if (!isUser && msg.text.isNotBlank()) {
                            Row(
                                modifier = Modifier.padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(msg.text)) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy", tint = TextTertiary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { onSpeakText(msg.text) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Read aloud", tint = TextTertiary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg.text)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share reply"))
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, "Share", tint = TextTertiary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = onRetryLast,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, "Regenerate", tint = TextTertiary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (streamState is AiCallState.Loading) {
                item(key = "typing") { TypingBubble() }
            }

            if (streamState is AiCallState.Streaming) {
                item(key = "streaming") {
                    GlassSurface(
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp),
                        tone = GlassTone.DARK,
                    ) {
                        Text(
                            text = streamState.partialText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (streamState is AiCallState.Error) {
                item(key = "error") {
                    GlassCard(tone = GlassTone.SUBTLE) {
                        Text(streamState.message, style = MaterialTheme.typography.bodySmall, color = StatusError)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassPillChip(label = "Retry", selected = true, onClick = onRetryLast)
                            GlassPillChip(label = "Stop voice", selected = false, onClick = onStopSpeaking)
                        }
                    }
                }
            }
        }

        // Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isListeningVoice) EmberOrange else Color(0x1FFFFFFF))
                    .border(1.dp, if (isListeningVoice) EmberOrange else GlassBorderSubtle, CircleShape)
                    .clickable {
                        if (isListeningVoice) {
                            onStopVoiceInput()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    .testTag("ai_voice_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isListeningVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListeningVoice) "Stop recording" else "Voice input",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(if (isListeningVoice) "Listening..." else "Ask about anime...", color = TextTertiary) },
                enabled = settings.assistantEnabled,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmberOrange,
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = EmberOrange,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
            )

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isBusy || draft.isNotBlank()) EmberOrange else Color(0x1FFFFFFF))
                    .clickable(enabled = settings.assistantEnabled && (isBusy || draft.isNotBlank())) {
                        if (isBusy) {
                            onStopGenerating()
                        } else {
                            val toSend = draft.trim()
                            draft = ""
                            onSendMessage(toSend)
                        }
                    }
                    .testTag("ai_send_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isBusy) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                    contentDescription = if (isBusy) "Stop" else "Send",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    if (showHistory) {
        GlassModal(onDismiss = { showHistory = false }, title = "Past conversations") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = historyFilter,
                    onValueChange = { historyFilter = it },
                    placeholder = { Text("Search chats...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val filtered = remember(conversations, historyFilter) {
                    if (historyFilter.isBlank()) conversations
                    else conversations.filter {
                        it.title.contains(historyFilter, ignoreCase = true) ||
                            it.lastMessagePreview.contains(historyFilter, ignoreCase = true)
                    }
                }
                if (filtered.isEmpty()) {
                    Text("No saved conversations yet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    filtered.take(15).forEach { conv ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (conv.id == activeConversationId) EmberOrange.copy(alpha = 0.16f) else Color(0x14FFFFFF))
                                .clickable {
                                    onSelectConversation(conv.id)
                                    showHistory = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(conv.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(conv.lastMessagePreview, style = MaterialTheme.typography.bodySmall, color = TextTertiary, maxLines = 1)
                            }
                            IconButton(onClick = { onDeleteConversation(conv.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete conversation", tint = TextTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    val transition = rememberInfiniteTransition(label = "typing")
    val a1 by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse), label = "d1")
    val a2 by transition.animateFloat(1f, 0.3f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse), label = "d2")
    GlassSurface(shape = RoundedCornerShape(18.dp), tone = GlassTone.DARK) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(7.dp).alpha(a1).clip(CircleShape).background(TextSecondary))
            Box(Modifier.size(7.dp).alpha(a2).clip(CircleShape).background(TextSecondary))
            Box(Modifier.size(7.dp).alpha(a1).clip(CircleShape).background(TextSecondary))
        }
    }
}
