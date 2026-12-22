package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.PublicProfile
import com.example.ui.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSearchBar
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassLoadingIndicator
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun MessagesInboxScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    discoveredProfiles: List<PublicProfile>,
    onSearchUsers: (String) -> Unit,
    onOpenConversation: (Conversation) -> Unit,
    onStartDirectChat: (PublicProfile) -> Unit,
    onBack: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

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
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                borderColor = GlassBorderSubtle,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("Messages", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    "Private member-only direct & group chats",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        GlassSearchBar(
            query = searchQuery,
            onQueryChange = {
                searchQuery = it
                onSearchUsers(it)
            },
            placeholder = "Find member by username...",
            onSearch = { onSearchUsers(searchQuery) },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (searchQuery.isNotBlank()) {
                item {
                    Text(
                        text = "Members",
                        style = MaterialTheme.typography.titleSmall,
                        color = EmberOrange,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                val filtered = discoveredProfiles.filter { it.userId != currentUserId }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "No matching public profiles found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                        )
                    }
                } else {
                    items(filtered, key = { it.userId }) { profile ->
                        GlassCard(tone = GlassTone.SUBTLE, onClick = { onStartDirectChat(profile) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(EmberOrange.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = EmberOrange)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    if (profile.username.isNotBlank()) {
                                        Text("@${profile.username}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                    }
                                }
                                Text("Message", style = MaterialTheme.typography.labelLarge, color = EmberOrange)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Conversations",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                )
            }

            when (conversationsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        LiquidGlassLoadingIndicator()
                    }
                }
                is UiState.Error -> item {
                    Text(conversationsState.message, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
                is UiState.Success -> {
                    val convs = conversationsState.data
                    if (convs.isEmpty()) {
                        item {
                            GlassCard(tone = GlassTone.SUBTLE) {
                                Text("No conversations yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Search by username above to start a private, encrypted-in-transit direct message. Email addresses are never exposed.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    } else {
                        items(convs, key = { it.id }) { conv ->
                            val otherName = conv.title.ifBlank {
                                conv.memberNames.entries.firstOrNull { it.key != currentUserId }?.value ?: "Death Legion Member"
                            }
                            GlassCard(tone = GlassTone.DARK, onClick = { onOpenConversation(conv) }) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(EmberOrange.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = otherName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = EmberOrange,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(otherName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(
                                            text = conv.lastMessagePreview.ifBlank { "Tap to send a message" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatRoomThreadScreen(
    roomName: String,
    currentUserId: String,
    messages: List<ChatMessage>,
    onSendMessage: (body: String, spoiler: Boolean) -> Unit,
    onDeleteOwnMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var spoiler by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                borderColor = GlassBorderSubtle,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(roomName, style = MaterialTheme.typography.titleLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Live chat", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                var revealed by remember(msg.id) { mutableStateOf(!msg.spoiler) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isMine) EmberOrange.copy(alpha = 0.22f) else CharcoalCard)
                            .border(
                                1.dp,
                                if (isMine) EmberOrange.copy(alpha = 0.45f) else GlassBorderSubtle,
                                RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isMine) "You" else msg.senderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) EmberOrange else TextSecondary,
                            )
                            if (isMine && !msg.deleted) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete message",
                                    tint = TextTertiary,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onDeleteOwnMessage(msg.id) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        if (msg.spoiler && !revealed && !msg.deleted) {
                            Row(
                                modifier = Modifier.clickable { revealed = true },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(14.dp))
                                Text("Spoiler — tap to reveal", style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            }
                        } else {
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.deleted) TextTertiary else TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LiquidGlassInput(
                value = draft,
                onValueChange = { draft = it },
                label = if (spoiler) "Message (Spoiler tagged)" else "Message",
                placeholder = "Write a message...",
                modifier = Modifier.weight(1f),
                trailingContent = {
                    IconButton(onClick = { spoiler = !spoiler }) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = "Toggle spoiler tag",
                            tint = if (spoiler) StatusWarning else TextTertiary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                testTag = "room_message_input",
            )
            val canSendRoom = draft.trim().isNotEmpty()
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send",
                enabled = canSendRoom,
                onClick = {
                    onSendMessage(draft.trim(), spoiler)
                    draft = ""
                    spoiler = false
                },
                tint = if (canSendRoom) TextOnAccent else TextTertiary,
                accentGlow = EmberOrange,
                containerFill = if (canSendRoom) {
                    listOf(EmberOrange.copy(alpha = 0.95f), EmberOrange)
                } else {
                    listOf(CharcoalCard, CharcoalCard)
                },
                borderColor = if (canSendRoom) Color.White.copy(alpha = 0.45f) else GlassBorderSubtle,
                iconSize = 20.dp,
                modifier = Modifier.size(52.dp),
                testTag = "room_send_button",
            )
        }
    }
}

@Composable
fun DirectChatThreadScreen(
    title: String,
    currentUserId: String,
    messages: List<DirectMessage>,
    onSendMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                borderColor = GlassBorderSubtle,
                iconSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Private conversation", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 285.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isMine) EmberOrange else CharcoalCard)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = msg.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMine) TextOnAccent else TextPrimary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LiquidGlassInput(
                value = draft,
                onValueChange = { draft = it },
                label = "Direct message",
                placeholder = "Type a message...",
                modifier = Modifier.weight(1f),
                testTag = "dm_message_input",
            )
            val canSendDm = draft.trim().isNotEmpty()
            LiquidIconButton(
                icon = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send",
                enabled = canSendDm,
                onClick = {
                    onSendMessage(draft.trim())
                    draft = ""
                },
                tint = if (canSendDm) TextOnAccent else TextTertiary,
                accentGlow = EmberOrange,
                containerFill = if (canSendDm) {
                    listOf(EmberOrange.copy(alpha = 0.95f), EmberOrange)
                } else {
                    listOf(CharcoalCard, CharcoalCard)
                },
                borderColor = if (canSendDm) Color.White.copy(alpha = 0.45f) else GlassBorderSubtle,
                iconSize = 20.dp,
                modifier = Modifier.size(52.dp),
                testTag = "dm_send_button",
            )
        }
    }
}
