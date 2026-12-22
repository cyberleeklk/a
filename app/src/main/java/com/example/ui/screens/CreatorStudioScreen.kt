package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.deathlegion.CreatorProcessingStage
import com.example.data.model.CreatorSubmission
import com.example.data.model.PlatformConfig
import com.example.ui.PlayerTarget
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTabBar
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.CoinGold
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatorStudioScreen(
    submissionsState: UiState<List<CreatorSubmission>>,
    platformConfigState: UiState<PlatformConfig>,
    onSubmitContent: (
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String,
        thumbnailUrl: String,
        subtitleLabel: String,
        subtitleUri: String,
        tags: List<String>,
        rightsDeclaration: String,
        rightsConfirmed: Boolean,
        asDraft: Boolean,
    ) -> Unit,
    onUpdateContent: (
        submissionId: String,
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String,
        thumbnailUrl: String,
        subtitleLabel: String,
        subtitleUri: String,
        tags: List<String>,
        rightsDeclaration: String,
        submitForReview: Boolean,
    ) -> Unit,
    onDeleteContent: (submissionId: String) -> Unit,
    onPreviewStream: (PlayerTarget) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val submissions = (submissionsState as? UiState.Success)?.data.orEmpty()
    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()
    val publishedCount = remember(submissions) { submissions.count { it.status == "APPROVED" } }
    val draftCount = remember(submissions) { submissions.count { it.status == "DRAFT" } }
    val reviewCount = remember(submissions) { submissions.count { it.status == "UNDER_REVIEW" } }
    val rejectedCount = remember(submissions) { submissions.count { it.status == "REJECTED" } }
    val totalViews = remember(submissions) { submissions.sumOf { it.viewsCount } }

    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var showEditorModal by remember { mutableStateOf(false) }
    var editingSubmission by remember { mutableStateOf<CreatorSubmission?>(null) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("ORIGINAL_ANIME") }
    var genre by remember { mutableStateOf("Action") }
    var language by remember { mutableStateOf("English") }
    var tagsText by remember { mutableStateOf("") }
    var seasonText by remember { mutableStateOf("1") }
    var episodeText by remember { mutableStateOf("1") }
    var videoUrl by remember { mutableStateOf("") }
    var localVideoUri by remember { mutableStateOf("") }
    var selectedThumbUri by remember { mutableStateOf("") }
    var subtitleLabel by remember { mutableStateOf("") }
    var subtitleUri by remember { mutableStateOf("") }
    var rightsDeclaration by remember { mutableStateOf("") }
    var rightsConfirmed by remember { mutableStateOf(false) }

    fun openComposer(existing: CreatorSubmission?) {
        editingSubmission = existing
        title = existing?.title.orEmpty()
        description = existing?.description.orEmpty()
        contentType = existing?.contentType ?: "ORIGINAL_ANIME"
        genre = existing?.genre ?: "Action"
        language = existing?.language ?: "English"
        tagsText = existing?.tags?.joinToString(", ").orEmpty()
        seasonText = (existing?.seasonNumber ?: 1L).toString()
        episodeText = (existing?.episodeNumber ?: 1L).toString()
        videoUrl = existing?.videoUrl.orEmpty()
        localVideoUri = existing?.localVideoUri.orEmpty()
        selectedThumbUri = existing?.thumbnailUrl.orEmpty()
        subtitleLabel = existing?.subtitleLabel.orEmpty()
        subtitleUri = existing?.subtitleUri.orEmpty()
        rightsDeclaration = existing?.rightsDeclaration.orEmpty()
        rightsConfirmed = existing?.rightsConfirmed ?: false
        showEditorModal = true
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) selectedThumbUri = uri.toString() }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) localVideoUri = uri.toString() }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            subtitleUri = uri.toString()
            if (subtitleLabel.isBlank()) subtitleLabel = "Attached subtitle file"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("creator_studio_screen"),
        contentPadding = PaddingValues(bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_creator_banner_1797842991010),
                    contentDescription = "Creator Studio banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0x88050507), Color(0xCC050507), ObsidianVoid))),
                )
                LiquidIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    containerFill = listOf(Color(0x33000000), Color(0x18000000)),
                    borderColor = GlassBorderSubtle,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(14.dp),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text("CREATOR STUDIO", style = MaterialTheme.typography.labelSmall, color = EmberOrange)
                    Text("Your original work", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Submit videos you own or have permission to share.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "tabs") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                GlassTabBar(
                    tabs = listOf("Overview", "Content", "Analytics"),
                    selectedIndex = activeTab,
                    onSelect = { activeTab = it },
                )
            }
        }

        when (activeTab) {
            0 -> {
                item(key = "kpis") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudioStatCard(modifier = Modifier.weight(1f), value = "$publishedCount", label = "Published", color = StatusSuccess)
                        StudioStatCard(modifier = Modifier.weight(1f), value = "$reviewCount", label = "In review", color = StatusWarning)
                        StudioStatCard(modifier = Modifier.weight(1f), value = "$draftCount", label = "Drafts", color = TextPrimary)
                    }
                }

                item(key = "new_cta") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        GlassButton(
                            text = "New submission",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { openComposer(null) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "creator_new_submission_button",
                        )
                    }
                }

                if (rejectedCount > 0) {
                    item(key = "needs_changes") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            tone = GlassTone.SUBTLE,
                        ) {
                            Text("Needs attention ($rejectedCount)", style = MaterialTheme.typography.titleMedium, color = StatusError)
                            Text(
                                "Open Content to review moderation feedback, update your submission, and send it back for review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                item(key = "pipeline_note") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        tone = GlassTone.DARK,
                    ) {
                        Text("How publishing works", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Every submission goes through file validation, rights checks, and moderation review before it can appear publicly. Cloud video upload activates once media storage is connected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }

                item(key = "earnings_note") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        tone = GlassTone.SUBTLE,
                    ) {
                        Text("Creator payouts", style = MaterialTheme.typography.titleSmall, color = CoinGold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Configured share: ${config.creatorRevenueSharePct}%. Payout tracking starts after payment processing and tax verification are enabled. Creators under 18 require guardian consent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            1 -> {
                item(key = "content_cta") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        GlassButton(
                            text = "Create draft or submit",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { openComposer(null) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (submissions.isEmpty()) {
                    item(key = "empty_content") {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStatePanel(
                                icon = Icons.Rounded.VideoLibrary,
                                title = "No submissions yet",
                                subtitle = "Save a draft or submit original animation, trailers, or commentary with your rights details.",
                            )
                        }
                    }
                } else {
                    items(submissions, key = { it.id }) { sub ->
                        CreatorSubmissionCard(
                            sub = sub,
                            onEdit = { openComposer(sub) },
                            onDelete = { onDeleteContent(sub.id) },
                            onPreview = {
                                onPreviewStream(
                                    PlayerTarget(
                                        animeId = sub.id.hashCode().and(0x7FFFFFFF).coerceAtLeast(1),
                                        title = sub.title,
                                        episodeNumber = sub.episodeNumber.toInt(),
                                        episodeTitle = "Creator preview",
                                        streamUrl = sub.videoUrl,
                                        coverUrl = sub.thumbnailUrl,
                                        licenseLabel = "Creator preview",
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            else -> {
                item(key = "analytics_summary") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        tone = GlassTone.DARK,
                    ) {
                        Text("Recorded totals", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$totalViews", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                Text("Views recorded", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$publishedCount", style = MaterialTheme.typography.headlineMedium, color = StatusSuccess)
                                Text("Published titles", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            if (totalViews == 0L) {
                                "No audience events have been recorded yet. Metrics update here as viewers watch published videos."
                            } else {
                                "Watch duration, completion rate, and comments appear once viewer playback events are collected."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }

    if (showEditorModal) {
        val editing = editingSubmission
        GlassModal(
            onDismiss = { showEditorModal = false },
            title = if (editing == null) "New submission" else "Edit submission",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())

                Text("Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ORIGINAL_ANIME" to "Original", "INDIE_ANIMATION" to "Indie", "TRAILER" to "Trailer", "COMMENTARY" to "Commentary").forEach { (code, label) ->
                        GlassPillChip(label = label, selected = contentType == code, onClick = { contentType = code })
                    }
                }

                Text("Genre", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Action", "Adventure", "Fantasy", "Sci-Fi", "Drama", "Slice of Life").forEach { g ->
                        GlassPillChip(label = g, selected = genre == g, onClick = { genre = g })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = seasonText, onValueChange = { seasonText = it.filter(Char::isDigit) }, label = { Text("Season") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = episodeText, onValueChange = { episodeText = it.filter(Char::isDigit) }, label = { Text("Ep.") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }

                OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("HTTPS video link (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = if (localVideoUri.isBlank()) "Pick video" else "Video selected",
                        leadingIcon = Icons.Rounded.Movie,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = { videoPicker.launch(arrayOf("video/*")) },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = if (selectedThumbUri.isBlank()) "Cover image" else "Cover added",
                        leadingIcon = Icons.Rounded.Image,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f),
                    )
                }

                GlassButton(
                    text = if (subtitleUri.isBlank()) "Attach subtitles (.srt / .vtt)" else "Subtitles attached",
                    leadingIcon = Icons.Rounded.Subtitles,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = { subtitlePicker.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (subtitleUri.isNotBlank()) {
                    OutlinedTextField(value = subtitleLabel, onValueChange = { subtitleLabel = it }, label = { Text("Subtitle label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (localVideoUri.isNotBlank()) {
                    Text(
                        "Local video selected for metadata. Cloud upload activates once media storage is enabled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarning,
                    )
                }

                OutlinedTextField(value = rightsDeclaration, onValueChange = { rightsDeclaration = it }, label = { Text("Ownership or license note *") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rightsConfirmed, onCheckedChange = { rightsConfirmed = it })
                    Text(
                        "I confirm I own or have written permission to distribute this video.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                val parsedTags = tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(10)
                val seasonNum = seasonText.toIntOrNull()?.coerceIn(1, 50) ?: 1
                val epNum = episodeText.toIntOrNull()?.coerceIn(1, 1000) ?: 1
                val canSave = title.trim().length >= 2 && rightsConfirmed

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Save draft",
                        style = GlassButtonStyle.SECONDARY,
                        enabled = canSave,
                        onClick = {
                            if (editing == null) {
                                onSubmitContent(title, description, contentType, genre, language, seasonNum, epNum, videoUrl, localVideoUri, selectedThumbUri, subtitleLabel, subtitleUri, parsedTags, rightsDeclaration, rightsConfirmed, true)
                            } else {
                                onUpdateContent(editing.id, title, description, contentType, genre, language, seasonNum, epNum, videoUrl, localVideoUri, selectedThumbUri, subtitleLabel, subtitleUri, parsedTags, rightsDeclaration, false)
                            }
                            showEditorModal = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Submit",
                        enabled = canSave,
                        onClick = {
                            if (editing == null) {
                                onSubmitContent(title, description, contentType, genre, language, seasonNum, epNum, videoUrl, localVideoUri, selectedThumbUri, subtitleLabel, subtitleUri, parsedTags, rightsDeclaration, rightsConfirmed, false)
                            } else {
                                onUpdateContent(editing.id, title, description, contentType, genre, language, seasonNum, epNum, videoUrl, localVideoUri, selectedThumbUri, subtitleLabel, subtitleUri, parsedTags, rightsDeclaration, true)
                            }
                            showEditorModal = false
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioStatCard(
    modifier: Modifier,
    value: String,
    label: String,
    color: Color,
) {
    GlassCard(modifier = modifier, tone = GlassTone.DARK) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
    }
}

@Composable
private fun CreatorSubmissionCard(
    sub: CreatorSubmission,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPreview: () -> Unit,
) {
    val stage = CreatorProcessingStage.fromWire(sub.processingStage, sub.status)
    val statusColor = when (sub.status) {
        "APPROVED" -> StatusSuccess
        "REJECTED" -> StatusError
        "DRAFT" -> TextSecondary
        else -> StatusWarning
    }
    val statusLabel = when (sub.status) {
        "APPROVED" -> "Published"
        "REJECTED" -> "Changes requested"
        "DRAFT" -> "Draft"
        else -> "In review"
    }
    val canEdit = sub.status in setOf("DRAFT", "UNDER_REVIEW", "REJECTED")

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        tone = GlassTone.DARK,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(sub.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.SUBTLE) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("${sub.genre} • ${sub.language} • S${sub.seasonNumber}E${sub.episodeNumber}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
        if (sub.tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(sub.tags.joinToString("  •  "), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (stage == CreatorProcessingStage.PUBLISHED) StatusSuccess else StatusInfo,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (stage.stepIndex > 0) "Stage ${stage.stepIndex}/10: ${stage.label}" else "Status: ${stage.label}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
        if (sub.moderationNotes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.SUBTLE) {
                Text(
                    text = "Review note: ${sub.moderationNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarning,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (sub.videoUrl.startsWith("https://")) {
                GlassButton(
                    text = "Preview",
                    leadingIcon = Icons.Rounded.PlayArrow,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = onPreview,
                    modifier = Modifier.weight(1f),
                )
            }
            if (canEdit) {
                GlassButton(
                    text = "Edit",
                    leadingIcon = Icons.Rounded.Edit,
                    style = GlassButtonStyle.SECONDARY,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete submission", tint = StatusError)
                }
            }
        }
    }
}
