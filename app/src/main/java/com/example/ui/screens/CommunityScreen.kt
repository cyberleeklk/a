package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatRoom
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityPost
import com.example.data.model.PostReactionType
import com.example.ui.UiState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTabBar
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassLoadingIndicator
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun CommunityScreen(
    postsState: UiState<List<CommunityPost>>,
    roomsState: UiState<List<ChatRoom>>,
    commentsForSelectedPost: List<CommunityComment>,
    unreadMessagesCount: Int,
    savedPostIds: Set<String> = emptySet(),
    onSelectPostForComments: (String?) -> Unit,
    onCreatePost: (title: String, body: String, postType: String, animeTitle: String, spoiler: Boolean) -> Unit,
    onAddComment: (postId: String, body: String, spoiler: Boolean) -> Unit,
    onCreateRoom: (name: String, description: String, roomType: String, spoilerProtected: Boolean) -> Unit,
    onOpenRoom: (ChatRoom) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenCommunities: () -> Unit = {},
    onToggleReaction: (postId: String, PostReactionType) -> Unit = { _, _ -> },
    onToggleSavePost: (postId: String, title: String, currentlySaved: Boolean) -> Unit = { _, _, _ -> },
    onReportContent: (targetType: String, targetId: String, authorId: String, reason: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showCreatePost by rememberSaveable { mutableStateOf(false) }
    var showCreateRoom by rememberSaveable { mutableStateOf(false) }
    var selectedPost by remember { mutableStateOf<CommunityPost?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // Header with Messages button & live unread badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Community",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Discussions, spoiler-safe rooms & fan reviews",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmberOrange.copy(alpha = 0.14f))
                        .border(1.dp, EmberOrange.copy(alpha = 0.4f), CircleShape)
                        .clickable { onOpenMessages() }
                        .testTag("community_messages_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MailOutline,
                        contentDescription = "Direct Messages",
                        tint = EmberOrange,
                        modifier = Modifier.size(22.dp),
                    )
                    if (unreadMessagesCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(StatusError),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = unreadMessagesCount.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }

        GlassTabBar(
            tabs = listOf("Feed", "Live Rooms", "Reviews"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassButton(
                text = if (selectedTab == 1) "New Room" else "New Post",
                leadingIcon = Icons.Rounded.Add,
                onClick = { if (selectedTab == 1) showCreateRoom = true else showCreatePost = true },
                modifier = Modifier.weight(1f),
                testTag = "community_create_button",
            )
            GlassButton(
                text = "Groups",
                leadingIcon = Icons.Rounded.Groups,
                style = GlassButtonStyle.SECONDARY,
                onClick = onOpenCommunities,
                modifier = Modifier.weight(1f),
                testTag = "community_open_groups_button",
            )
            GlassButton(
                text = "Messages",
                leadingIcon = Icons.Rounded.Forum,
                style = GlassButtonStyle.SECONDARY,
                onClick = onOpenMessages,
                modifier = Modifier.weight(1f),
                testTag = "community_open_dms_button",
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            1 -> {
                when (roomsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LiquidGlassLoadingIndicator()
                    }
                    is UiState.Error -> EmptyCommunityState(
                        title = "Unable to load live rooms",
                        subtitle = roomsState.message,
                    )
                    is UiState.Success -> {
                        val rooms = roomsState.data
                        if (rooms.isEmpty()) {
                            EmptyCommunityState(
                                title = "No live chat rooms yet",
                                subtitle = "Start the first spoiler-safe anime or episode room for Death Legion members.",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(rooms, key = { it.id }) { room ->
                                    ChatRoomCard(room = room, onClick = { onOpenRoom(room) })
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                when (postsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LiquidGlassLoadingIndicator()
                    }
                    is UiState.Error -> EmptyCommunityState(
                        title = "Unable to load feed",
                        subtitle = postsState.message,
                    )
                    is UiState.Success -> {
                        val filtered = if (selectedTab == 2) {
                            postsState.data.filter { it.postType == "REVIEW" }
                        } else {
                            postsState.data
                        }
                        if (filtered.isEmpty()) {
                            EmptyCommunityState(
                                title = if (selectedTab == 2) "No community reviews yet" else "No posts yet",
                                subtitle = "Share your thoughts on a series, ask for recommendations, or post a spoiler-tagged episode reaction.",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(filtered, key = { it.id }) { post ->
                                    val isSaved = post.id in savedPostIds
                                    CommunityPostCard(
                                        post = post,
                                        isSaved = isSaved,
                                        onOpenComments = {
                                            selectedPost = post
                                            onSelectPostForComments(post.id)
                                        },
                                        onToggleReaction = { type -> onToggleReaction(post.id, type) },
                                        onToggleSave = { onToggleSavePost(post.id, post.title, isSaved) },
                                        onReport = {
                                            onReportContent("POST", post.id, post.authorId, "Community guideline violation")
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePost) {
        CreatePostModal(
            defaultType = if (selectedTab == 2) "REVIEW" else "DISCUSSION",
            onDismiss = { showCreatePost = false },
            onSubmit = { title, body, postType, animeTitle, spoiler ->
                onCreatePost(title, body, postType, animeTitle, spoiler)
                showCreatePost = false
            },
        )
    }

    if (showCreateRoom) {
        CreateRoomModal(
            onDismiss = { showCreateRoom = false },
            onSubmit = { name, desc, type, spoiler ->
                onCreateRoom(name, desc, type, spoiler)
                showCreateRoom = false
            },
        )
    }

    selectedPost?.let { post ->
        CommentsSheet(
            post = post,
            comments = commentsForSelectedPost,
            onDismiss = {
                selectedPost = null
                onSelectPostForComments(null)
            },
            onAddComment = { body, spoiler ->
                onAddComment(post.id, body, spoiler)
            },
        )
    }
}

@Composable
private fun CommunityPostCard(
    post: CommunityPost,
    isSaved: Boolean,
    onOpenComments: () -> Unit,
    onToggleReaction: (PostReactionType) -> Unit,
    onToggleSave: () -> Unit,
    onReport: () -> Unit,
) {
    var spoilerRevealed by remember(post.id) { mutableStateOf(!post.spoiler) }
    var selectedReaction by remember(post.id) { mutableStateOf<PostReactionType?>(null) }

    GlassCard(
        tone = GlassTone.DARK,
        onClick = onOpenComments,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = post.authorName.ifBlank { "Member" },
                    style = MaterialTheme.typography.titleSmall,
                    color = EmberOrange,
                )
                Text(
                    text = "• ${post.postType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
                if (post.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = EmberOrange,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_post_${post.id}"),
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove saved post" else "Save post",
                        tint = if (isSaved) EmberOrange else TextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onReport) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = "Report post",
                        tint = TextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (post.animeTitle.isNotBlank()) {
            Text(
                text = post.animeTitle,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (post.spoiler && !spoilerRevealed) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StatusWarning.copy(alpha = 0.14f))
                    .border(1.dp, StatusWarning.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable { spoilerRevealed = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                Text(
                    text = "Spoiler hidden — tap to reveal",
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusWarning,
                )
            }
        } else {
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
            if (post.spoiler) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clickable { spoilerRevealed = false },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(14.dp))
                    Text("  Hide spoiler", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                PostReactionType.entries.forEach { reaction ->
                    val active = selectedReaction == reaction
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (active) EmberOrange.copy(alpha = 0.2f) else ObsidianVoid.copy(alpha = 0.0f))
                            .clickable {
                                selectedReaction = if (active) null else reaction
                                onToggleReaction(reaction)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("react_${post.id}_${reaction.key}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = reaction.emoji,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenComments)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Open replies", tint = TextTertiary, modifier = Modifier.size(16.dp))
                Text(text = "Replies", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun ChatRoomCard(room: ChatRoom, onClick: () -> Unit) {
    GlassCard(tone = GlassTone.DARK, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(EmberOrange.copy(alpha = 0.16f))
                    .border(1.dp, EmberOrange.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Forum, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (room.description.isNotBlank()) {
                    Text(
                        text = room.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(room.roomType)
                        if (room.episodeNumber > 0) append(" • EP ${room.episodeNumber}")
                        if (room.spoilerProtected) append(" • Spoiler-safe")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberOrange,
                )
            }
        }
    }
}

@Composable
private fun EmptyCommunityState(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(tone = GlassTone.SUBTLE) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun CreatePostModal(
    defaultType: String,
    onDismiss: () -> Unit,
    onSubmit: (title: String, body: String, postType: String, animeTitle: String, spoiler: Boolean) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var animeTitle by rememberSaveable { mutableStateOf("") }
    var postType by rememberSaveable { mutableStateOf(defaultType) }
    var spoiler by rememberSaveable { mutableStateOf(false) }

    GlassModal(onDismiss = onDismiss, title = "New Community Post") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DISCUSSION", "REVIEW", "CREATOR").forEach { type ->
                    GlassPillChip(
                        label = type.lowercase().replaceFirstChar { it.uppercase() },
                        selected = postType == type,
                        onClick = { postType = type },
                    )
                }
            }
            LiquidGlassInput(
                value = title,
                onValueChange = { title = it },
                label = "Title",
                placeholder = "Share a thought or question",
            )
            LiquidGlassInput(
                value = animeTitle,
                onValueChange = { animeTitle = it },
                label = "Anime (optional)",
                placeholder = "e.g., Frieren: Beyond Journey's End",
            )
            LiquidGlassInput(
                value = body,
                onValueChange = { body = it },
                label = "Post details",
                placeholder = "Write your message...",
                singleLine = false,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { spoiler = !spoiler },
            ) {
                Checkbox(
                    checked = spoiler,
                    onCheckedChange = { spoiler = it },
                    colors = CheckboxDefaults.colors(checkedColor = EmberOrange, checkmarkColor = TextOnAccent),
                )
                Text("Contains spoilers", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            GlassButton(
                text = "Publish Post",
                enabled = title.trim().length >= 2 && body.trim().length >= 2,
                onClick = { onSubmit(title.trim(), body.trim(), postType, animeTitle.trim(), spoiler) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CreateRoomModal(
    onDismiss: () -> Unit,
    onSubmit: (name: String, description: String, roomType: String, spoilerProtected: Boolean) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var roomType by rememberSaveable { mutableStateOf("ANIME") }
    var spoilerProtected by rememberSaveable { mutableStateOf(true) }

    GlassModal(onDismiss = onDismiss, title = "Create Live Chat Room") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ANIME", "EPISODE", "GENERAL").forEach { type ->
                    GlassPillChip(
                        label = type.lowercase().replaceFirstChar { it.uppercase() },
                        selected = roomType == type,
                        onClick = { roomType = type },
                    )
                }
            }
            LiquidGlassInput(
                value = name,
                onValueChange = { name = it },
                label = "Room name",
                placeholder = "e.g., Attack on Titan Finale Talk",
            )
            LiquidGlassInput(
                value = description,
                onValueChange = { description = it },
                label = "Topic",
                placeholder = "Keep discussions respectful",
                singleLine = false,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { spoilerProtected = !spoilerProtected },
            ) {
                Checkbox(
                    checked = spoilerProtected,
                    onCheckedChange = { spoilerProtected = it },
                    colors = CheckboxDefaults.colors(checkedColor = EmberOrange, checkmarkColor = TextOnAccent),
                )
                Text("Spoiler-protected room", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            GlassButton(
                text = "Create Room",
                enabled = name.trim().length >= 2,
                onClick = { onSubmit(name.trim(), description.trim(), roomType, spoilerProtected) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CommentsSheet(
    post: CommunityPost,
    comments: List<CommunityComment>,
    onDismiss: () -> Unit,
    onAddComment: (body: String, spoiler: Boolean) -> Unit,
) {
    var replyText by rememberSaveable { mutableStateOf("") }
    var spoiler by rememberSaveable { mutableStateOf(false) }

    GlassBottomSheet(onDismiss = onDismiss, title = "Replies") {
        Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))

        if (comments.isEmpty()) {
            Text(
                text = "No replies yet. Start the conversation below.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comments.take(15).forEach { c ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    ) {
                        Text(c.authorName, style = MaterialTheme.typography.labelMedium, color = EmberOrange)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (c.spoiler) "[Spoiler] ${c.body}" else c.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        LiquidGlassInput(
            value = replyText,
            onValueChange = { replyText = it },
            label = "Write a reply",
            placeholder = "Join the discussion...",
        )
        AnimatedVisibility(visible = replyText.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = spoiler,
                    onCheckedChange = { spoiler = it },
                    colors = CheckboxDefaults.colors(checkedColor = EmberOrange, checkmarkColor = TextOnAccent),
                )
                Text("Mark reply as spoiler", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        GlassButton(
            text = "Post Reply",
            enabled = replyText.trim().isNotEmpty(),
            onClick = {
                onAddComment(replyText.trim(), spoiler)
                replyText = ""
                spoiler = false
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
