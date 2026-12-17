package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.GeminiAiService
import com.example.data.local.AppConfigEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.UserEntity
import com.example.tools.ImageAndFileTools
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ToolsAndCommandsViewModel
import java.io.File

@Composable
fun DownloadsScreen(
    viewModel: ToolsAndCommandsViewModel,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var directUrl by remember { mutableStateOf("") }
    var directTitle by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        if (onBack != null) {
            CyberTopBar(title = "Download Manager", onBack = onBack)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack == null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Download Manager", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        CyberBadge(text = "${downloads.size} items", color = NeonCyan)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Direct File Download", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = directTitle,
                        onValueChange = { directTitle = it },
                        label = { Text("Label (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = cyberTextFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = directUrl,
                        onValueChange = { directUrl = it },
                        label = { Text("Direct HTTPS URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_url_input"),
                        colors = cyberTextFieldColors()
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "Start Download",
                        icon = Icons.Default.Download,
                        enabled = directUrl.isNotBlank(),
                        onClick = {
                            val cleanUrl = directUrl.trim()
                            val guessedName = cleanUrl.substringAfterLast('/').substringBefore('?')
                                .ifBlank { "file_${System.currentTimeMillis()}" }
                            viewModel.startDownload(
                                title = directTitle.trim().ifBlank { guessedName },
                                url = cleanUrl,
                                fileName = guessedName,
                                category = "FILE",
                                mimeType = "application/octet-stream"
                            )
                            directUrl = ""
                            directTitle = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_start_button")
                    )
                }
            }

            if (downloads.isEmpty()) {
                item {
                    CyberEmptyState(
                        icon = Icons.Default.Download,
                        title = "No downloads yet",
                        subtitle = "Audio previews, thumbnails, GitHub release APKs, and direct downloads appear here with live progress."
                    )
                }
            } else {
                items(downloads, key = { it.id }) { item ->
                    val statusColor = when (item.status) {
                        "COMPLETED" -> StatusSuccess
                        "DOWNLOADING" -> NeonCyan
                        "FAILED" -> StatusError
                        else -> StatusWarning
                    }
                    GlassCard(borderColor = statusColor.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.sourceUrl, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            CyberBadge(text = item.status, color = statusColor)
                        }

                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = statusColor
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.progress}% • ${ImageAndFileTools.formatFileSize(item.downloadedBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Row {
                                val file = item.localFilePath?.let { File(it) }?.takeIf { it.exists() }
                                if (item.status == "COMPLETED" && file != null) {
                                    IconButton(onClick = { ImageAndFileTools.openFileWithSystem(context, file, item.mimeType) }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = "Open downloaded file", tint = NeonCyan)
                                    }
                                    IconButton(onClick = { ImageAndFileTools.shareFile(context, file, item.mimeType) }) {
                                        Icon(Icons.Default.Share, contentDescription = "Share downloaded file", tint = ElectricPurple)
                                    }
                                } else if (item.status == "FAILED") {
                                    IconButton(onClick = {
                                        viewModel.startDownload(
                                            title = item.title,
                                            url = item.sourceUrl,
                                            fileName = "${item.title}_${System.currentTimeMillis()}",
                                            category = item.category,
                                            mimeType = item.mimeType
                                        )
                                    }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Retry download", tint = StatusWarning)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteDownload(item) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete download record", tint = StatusError)
                                }
                            }
                        }
                        if (!item.errorMessage.isNullOrBlank()) {
                            Text(item.errorMessage, style = MaterialTheme.typography.labelSmall, color = StatusError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    viewModel: ToolsAndCommandsViewModel,
    aiSessions: List<ChatSessionEntity>,
    onBack: () -> Unit
) {
    val cmdHistory by viewModel.commandHistory.collectAsStateWithLifecycle()
    val stats by viewModel.recentStats.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Activity History", onBack = onBack)
            TabRow(selectedTabIndex = tab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Commands (${cmdHistory.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("AI Chats (${aiSessions.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Events (${stats.size})") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (cmdHistory.isEmpty()) {
                            item {
                                CyberEmptyState(Icons.Default.History, "No command logs", "Executed commands appear here.")
                            }
                        } else {
                            items(cmdHistory, key = { it.id }) { cmd ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(cmd.commandInput, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                        CyberBadge(text = cmd.category, color = ElectricPurple)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(cmd.outputText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 3)
                                    Text(formatShortTime(cmd.timestamp), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                    1 -> {
                        if (aiSessions.isEmpty()) {
                            item {
                                CyberEmptyState(Icons.Default.History, "No AI chats", "Your Gemini conversations appear here.")
                            }
                        } else {
                            items(aiSessions, key = { it.id }) { session ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(session.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text("Mode: ${session.modeId} • ${formatShortTime(session.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                    }
                    2 -> {
                        if (stats.isEmpty()) {
                            item {
                                CyberEmptyState(Icons.Default.History, "No telemetry yet", "Tool usage events appear here.")
                            }
                        } else {
                            items(stats, key = { it.id }) { st ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(st.featureType, style = MaterialTheme.typography.titleMedium, color = CyberBlue)
                                        CyberBadge(text = if (st.success) "OK" else "FAIL", color = if (st.success) StatusSuccess else StatusError)
                                    }
                                    Text("${st.modelOrDetail} • ${formatShortTime(st.timestamp)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
fun ProfileScreen(
    user: UserEntity,
    appConfig: AppConfigEntity,
    commandCount: Int,
    downloadCount: Int,
    chatCount: Int,
    cloudEmail: String?,
    onOpenCloudSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.img_ninja_avatar),
                        contentDescription = "Profile Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, NeonCyan, CircleShape)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.username, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        if (!user.email.isNullOrBlank()) {
                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CyberBadge(
                                text = user.role,
                                color = if (user.role == "ADMIN") StatusWarning else NeonCyan
                            )
                            CyberBadge(text = "v${BuildConfig.VERSION_NAME}", color = ElectricPurple)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    StatColumn("AI Chats", chatCount.toString())
                    StatColumn("Commands", commandCount.toString())
                    StatColumn("Downloads", downloadCount.toString())
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Account & System", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(10.dp))

                ProfileActionRow(
                    title = "Firebase Cloud Sync",
                    subtitle = cloudEmail?.let { "Synced as $it" } ?: "Sign in with Google to sync notes & commands",
                    icon = Icons.Default.CloudSync,
                    onClick = onOpenCloudSync,
                    tag = "profile_cloud_sync_button"
                )
                ProfileActionRow(
                    title = "Settings & Models",
                    subtitle = "Model: ${appConfig.defaultGeminiModel} • Prefix: ${appConfig.commandPrefix}",
                    icon = Icons.Default.Settings,
                    onClick = onOpenSettings,
                    tag = "profile_settings_button"
                )
                ProfileActionRow(
                    title = "Activity History",
                    subtitle = "View AI sessions, commands, and usage logs",
                    icon = Icons.Default.History,
                    onClick = onOpenHistory,
                    tag = "profile_history_button"
                )
                ProfileActionRow(
                    title = "Check App Updates",
                    subtitle = "GitHub Releases: ${appConfig.githubRepo}",
                    icon = Icons.Default.SystemUpdate,
                    onClick = onOpenUpdates,
                    tag = "profile_updates_button"
                )
                if (user.role == "ADMIN") {
                    ProfileActionRow(
                        title = "Admin Dashboard",
                        subtitle = "Manage users, announcements, models & versions",
                        icon = Icons.Default.AdminPanelSettings,
                        onClick = onOpenAdmin,
                        tag = "profile_admin_button"
                    )
                }
            }
        }

        item {
            NeonOutlinedButton(
                text = "Logout",
                icon = Icons.AutoMirrored.Filled.Logout,
                onClick = onLogout,
                accentColor = StatusError,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_logout_button")
            )
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun ProfileActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    GlassCard(
        onClick = onClick,
        containerColor = CyberDeepNavy.copy(alpha = 0.6f),
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag(tag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = NeonCyan)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    appConfig: AppConfigEntity,
    backendHealthText: String?,
    onSaveSettings: (botName: String, prefix: String, defaultModel: String, githubRepo: String, backendUrl: String) -> Unit,
    onTestBackend: (String) -> Unit,
    onBack: () -> Unit
) {
    var botName by remember(appConfig.botName) { mutableStateOf(appConfig.botName) }
    var prefix by remember(appConfig.commandPrefix) { mutableStateOf(appConfig.commandPrefix) }
    var selectedModel by remember(appConfig.defaultGeminiModel) { mutableStateOf(appConfig.defaultGeminiModel) }
    var githubRepo by remember(appConfig.githubRepo) { mutableStateOf(appConfig.githubRepo) }
    var backendUrl by remember(appConfig.backendBaseUrl) { mutableStateOf(appConfig.backendBaseUrl) }
    var savedBanner by remember { mutableStateOf(false) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Settings", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("General & Command Config", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = botName,
                            onValueChange = { botName = it },
                            label = { Text("App / Assistant Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prefix,
                            onValueChange = { prefix = it.take(2) },
                            label = { Text("Command Prefix (e.g. . or !)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Default Gemini Model", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Spacer(Modifier.height(6.dp))
                        GeminiAiService.SUPPORTED_MODELS.forEach { model ->
                            FilterChip(
                                selected = selectedModel == model,
                                onClick = { selectedModel = model },
                                label = { Text(model) },
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Updates & Optional Remote Backend", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = githubRepo,
                            onValueChange = { githubRepo = it },
                            label = { Text("GitHub Releases Repo (owner/repo)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = backendUrl,
                            onValueChange = { backendUrl = it },
                            label = { Text("Optional Node.js Backend HTTPS URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = cyberTextFieldColors()
                        )
                        if (backendUrl.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            NeonOutlinedButton(
                                text = "Test Backend /api/health",
                                onClick = { onTestBackend(backendUrl) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        backendHealthText?.let { status ->
                            Spacer(Modifier.height(6.dp))
                            Text(status, style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                        }
                    }
                }

                item {
                    NeonButton(
                        text = "Save Settings",
                        icon = Icons.Default.CheckCircle,
                        onClick = {
                            onSaveSettings(botName, prefix, selectedModel, githubRepo, backendUrl)
                            savedBanner = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_button")
                    )
                    if (savedBanner) {
                        Spacer(Modifier.height(8.dp))
                        Text("Settings saved successfully.", color = StatusSuccess, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
