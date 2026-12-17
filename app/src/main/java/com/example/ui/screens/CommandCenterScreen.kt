package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.commands.CommandCategory
import com.example.commands.CommandRegistry
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ToolsAndCommandsViewModel

@Composable
fun CommandCenterScreen(
    viewModel: ToolsAndCommandsViewModel,
    prefix: String,
    modifier: Modifier = Modifier
) {
    val cmdState by viewModel.commandState.collectAsStateWithLifecycle()
    val history by viewModel.commandHistory.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var commandInput by remember { mutableStateOf("${prefix}alive") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf<CommandCategory?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberDeepNavy.copy(alpha = 0.9f))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = NeonCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Command Center", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                CyberBadge(text = "PREFIX: $prefix", color = ElectricPurple)
            }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text("Type ${prefix}menu, ${prefix}song, ${prefix}ai...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_terminal_input"),
                    colors = cyberTextFieldColors()
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { viewModel.executeCommand(commandInput, prefix) },
                    enabled = !cmdState.isRunning && commandInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NeonCyan)
                        .testTag("command_run_button")
                ) {
                    if (cmdState.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = CyberObsidian, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Execute command", tint = CyberObsidian)
                    }
                }
            }

            // Quick command chips
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("${prefix}menu", "${prefix}alive", "${prefix}ping", "${prefix}song ", "${prefix}ai ", "${prefix}sinhala ").forEach { quick ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            commandInput = quick
                            if (!quick.endsWith(" ")) {
                                viewModel.executeCommand(quick, prefix)
                            }
                        },
                        label = { Text(quick.trim(), fontFamily = JetBrainsMonoFontFamily) }
                    )
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Terminal & Registry") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History (${history.size})") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Latest execution result
                cmdState.lastResult?.let { result ->
                    item {
                        GlassCard(
                            borderColor = if (result.success) NeonCyan.copy(alpha = 0.7f) else StatusError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("command_output_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyberBadge(text = "$prefix${result.commandName}", color = if (result.success) StatusSuccess else StatusError)
                                Text("${result.executionTimeMs} ms", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = result.outputText,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )

                            if (result.attachedTracks.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                result.attachedTracks.forEach { track ->
                                    val playing = musicState.playingTrackId == track.trackId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(track.trackName ?: "Unknown", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                            Text(track.artistName ?: "Artist", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                        if (!track.previewUrl.isNullOrBlank()) {
                                            IconButton(onClick = { viewModel.toggleAudioPreview(track) }) {
                                                Icon(
                                                    if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                    contentDescription = "Preview track",
                                                    tint = NeonCyan
                                                )
                                            }
                                            IconButton(onClick = {
                                                viewModel.startDownload(
                                                    title = "${track.trackName} - ${track.artistName}",
                                                    url = track.previewUrl,
                                                    fileName = "${track.trackName ?: "track"}_${track.trackId}.m4a",
                                                    category = "AUDIO",
                                                    mimeType = "audio/mp4"
                                                )
                                            }) {
                                                Icon(Icons.Default.Download, contentDescription = "Download preview", tint = ElectricPurple)
                                            }
                                        }
                                    }
                                }
                            }

                            result.suggestedActionUrl?.let { url ->
                                Spacer(Modifier.height(10.dp))
                                NeonOutlinedButton(
                                    text = "Open Link",
                                    icon = Icons.Default.OpenInNew,
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Category filter row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${CommandRegistry.commands.size})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan.copy(alpha = 0.2f), selectedLabelColor = NeonCyan)
                        )
                        CommandCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.title) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan.copy(alpha = 0.2f), selectedLabelColor = NeonCyan)
                            )
                        }
                    }
                }

                val filtered = CommandRegistry.commands.filter { selectedCategory == null || it.category == selectedCategory }
                items(filtered, key = { it.name }) { cmd ->
                    GlassCard(
                        onClick = { commandInput = cmd.example.replaceFirst(".", prefix) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$prefix${cmd.name}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                            CyberBadge(text = cmd.category.title, color = ElectricPurple)
                        }
                        if (cmd.aliases.isNotEmpty()) {
                            Text(
                                text = "Aliases: ${cmd.aliases.joinToString(", ") { "$prefix$it" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(cmd.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Example: ${cmd.example.replaceFirst(".", prefix)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricPurple
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (history.isEmpty()) {
                    item {
                        CyberEmptyState(
                            icon = Icons.Default.Terminal,
                            title = "No command history",
                            subtitle = "Commands executed in the terminal appear here with execution timing."
                        )
                    }
                } else {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { viewModel.clearCommandHistory() }) {
                                Text("Clear History", color = StatusError)
                            }
                        }
                    }
                    items(history, key = { it.id }) { item ->
                        GlassCard(
                            onClick = {
                                commandInput = item.commandInput
                                selectedTab = 0
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.commandInput, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                CyberBadge(text = "${item.executionTimeMs}ms", color = if (item.success) StatusSuccess else StatusError)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.outputText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 3)
                            Spacer(Modifier.height(4.dp))
                            Text(formatShortTime(item.timestamp), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}
