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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AnimeCommunity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun CommunitiesScreen(
    communities: List<AnimeCommunity>,
    currentUserId: String,
    onCreateCommunity: (name: String, description: String, category: String, rules: String, requiresApproval: Boolean) -> Unit,
    onJoinCommunity: (AnimeCommunity) -> Unit,
    onLeaveCommunity: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var search by remember { mutableStateOf("") }
    var showCreate by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftDesc by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf("General") }
    var draftRules by remember { mutableStateOf("Be respectful. Tag spoilers before posting.") }
    var draftApproval by remember { mutableStateOf(false) }

    val filtered = remember(communities, search) {
        if (search.isBlank()) communities
        else communities.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true) ||
                it.description.contains(search, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("communities_screen"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text("Communities", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Groups, rules, and fan discussions", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Find a community...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                GlassButton(
                    text = "Create",
                    leadingIcon = Icons.Rounded.Add,
                    onClick = { showCreate = true },
                    testTag = "create_community_button",
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Groups,
                    title = "No communities yet",
                    subtitle = "Create the first anime community group with your own rules.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { community ->
                val isOwner = community.ownerUid == currentUserId
                GlassCard(tone = GlassTone.DARK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(community.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                            Text(
                                text = community.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (community.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(community.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (community.rules.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Rules: ${community.rules}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isOwner) {
                            GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.SUBTLE) {
                                Text("Owner", style = MaterialTheme.typography.labelSmall, color = EmberOrange, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        } else {
                            GlassButton(
                                text = if (community.requiresApproval) "Request to join" else "Join",
                                onClick = { onJoinCommunity(community) },
                                modifier = Modifier.weight(1f),
                            )
                            GlassButton(
                                text = "Leave",
                                style = GlassButtonStyle.SECONDARY,
                                onClick = { onLeaveCommunity(community.id) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        GlassModal(onDismiss = { showCreate = false }, title = "Create community") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = draftName, onValueChange = { draftName = it }, label = { Text("Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = draftDesc, onValueChange = { draftDesc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("General", "Action", "Fantasy", "Sinhala").forEach { cat ->
                        GlassPillChip(label = cat, selected = draftCategory == cat, onClick = { draftCategory = cat })
                    }
                }
                OutlinedTextField(value = draftRules, onValueChange = { draftRules = it }, label = { Text("Rules") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Approve members before joining", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Switch(checked = draftApproval, onCheckedChange = { draftApproval = it })
                }
                GlassButton(
                    text = "Create community",
                    enabled = draftName.trim().length >= 3,
                    onClick = {
                        onCreateCommunity(draftName, draftDesc, draftCategory, draftRules, draftApproval)
                        draftName = ""
                        draftDesc = ""
                        showCreate = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
