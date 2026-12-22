package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AnimeCollection
import com.example.ui.UiState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassLoadingIndicator
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CollectionsScreen(
    collectionsState: UiState<List<AnimeCollection>>,
    onCreateCollection: (name: String, type: String, description: String) -> Unit,
    onBack: () -> Unit,
) {
    var showCreate by rememberSaveable { mutableStateOf(false) }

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
                Text("Collections", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Organize anime shelves & custom lists", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        GlassButton(
            text = "New Collection",
            leadingIcon = Icons.Rounded.Add,
            onClick = { showCreate = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (collectionsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LiquidGlassLoadingIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(collectionsState.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            is UiState.Success -> {
                val lists = collectionsState.data
                if (lists.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        GlassCard(tone = GlassTone.SUBTLE) {
                            Text("No custom collections yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text(
                                "Group anime into Watching, Completed, Plan to Watch, or your own lists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(lists, key = { it.id }) { col ->
                            GlassCard(tone = GlassTone.DARK) {
                                Text(col.collectionType.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = EmberOrange)
                                Text(col.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                if (col.description.isNotBlank()) {
                                    Text(col.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by rememberSaveable { mutableStateOf("") }
        var desc by rememberSaveable { mutableStateOf("") }
        var type by rememberSaveable { mutableStateOf("CUSTOM") }

        GlassModal(onDismiss = { showCreate = false }, title = "Create Collection") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("WATCHING", "COMPLETED", "PLAN_TO_WATCH", "FAVORITES", "DROPPED", "CUSTOM")) { t ->
                        GlassPillChip(
                            label = t.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            selected = type == t,
                            onClick = { type = t },
                        )
                    }
                }
                LiquidGlassInput(value = name, onValueChange = { name = it }, label = "Name", placeholder = "Late Night Classics")
                LiquidGlassInput(value = desc, onValueChange = { desc = it }, label = "Description", placeholder = "Optional note")
                GlassButton(
                    text = "Create Shelf",
                    enabled = name.trim().length >= 2,
                    onClick = {
                        onCreateCollection(name.trim(), type, desc.trim())
                        showCreate = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
