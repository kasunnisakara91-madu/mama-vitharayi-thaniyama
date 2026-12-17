package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.ai.GeminiAiService
import com.example.data.local.AppConfigEntity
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
import com.example.viewmodel.UpdateUiState

@Composable
fun AdminDashboardScreen(
    currentUser: UserEntity,
    appConfig: AppConfigEntity,
    viewModel: ToolsAndCommandsViewModel,
    onBack: () -> Unit
) {
    if (currentUser.role != "ADMIN") {
        CyberBackground {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                CyberTopBar(title = "Access Denied", onBack = onBack)
                CyberEmptyState(
                    icon = Icons.Default.Security,
                    title = "Administrator Privileges Required",
                    subtitle = "Your account role (${currentUser.role}) is not authorized to access the Admin Dashboard."
                )
            }
        }
        return
    }

    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val announcements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
    val stats by viewModel.recentStats.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }

    // Announcement inputs
    var annTitle by remember { mutableStateOf("") }
    var annMessage by remember { mutableStateOf("") }
    var annSeverity by remember { mutableStateOf("INFO") }

    // Config inputs
    var latestVer by remember(appConfig.latestVersion) { mutableStateOf(appConfig.latestVersion) }
    var minVer by remember(appConfig.minRequiredVersion) { mutableStateOf(appConfig.minRequiredVersion) }
    var releaseNotes by remember(appConfig.releaseNotes) { mutableStateOf(appConfig.releaseNotes) }
    var forceUpdate by remember(appConfig.forceUpdate) { mutableStateOf(appConfig.forceUpdate) }
    var aiEnabled by remember(appConfig.aiEnabled) { mutableStateOf(appConfig.aiEnabled) }
    var commandsEnabled by remember(appConfig.commandsEnabled) { mutableStateOf(appConfig.commandsEnabled) }
    var mediaEnabled by remember(appConfig.mediaToolsEnabled) { mutableStateOf(appConfig.mediaToolsEnabled) }
    var defaultModel by remember(appConfig.defaultGeminiModel) { mutableStateOf(appConfig.defaultGeminiModel) }
    var configSaved by remember { mutableStateOf(false) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Admin Dashboard", subtitle = "Operator: ${currentUser.username}", onBack = onBack)

            TabRow(selectedTabIndex = selectedTab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Overview") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Users (${users.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Alerts") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Config") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = StatusWarning)
                                    Spacer(Modifier.width(10.dp))
                                    Text("System Health & Usage", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    AdminStatBox("Registered Users", users.size.toString(), NeonCyan)
                                    AdminStatBox("Blocked", users.count { it.isBlocked }.toString(), StatusError)
                                    AdminStatBox("Total Events", stats.size.toString(), ElectricPurple)
                                }
                                Spacer(Modifier.height(12.dp))
                                val aiCalls = stats.count { it.featureType.startsWith("AI_") }
                                val aiSuccess = stats.count { it.featureType.startsWith("AI_") && it.success }
                                Text("Gemini AI Calls: $aiCalls ($aiSuccess succeeded)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("Active Model: ${appConfig.defaultGeminiModel}", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                                Text("Firebase App Check: Configured", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                                Text("Optional Backend URL: ${appConfig.backendBaseUrl.ifBlank { "Standalone Mode (Not Linked)" }}", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                        }
                    }
                    1 -> {
                        items(users, key = { it.id }) { target ->
                            val isSelf = target.id == currentUser.id
                            GlassCard(
                                borderColor = if (target.isBlocked) StatusError else CyberBlue.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(target.username + if (isSelf) " (You)" else "", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(target.email ?: "No email", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CyberBadge(text = target.role, color = if (target.role == "ADMIN") StatusWarning else NeonCyan)
                                        if (target.isBlocked) {
                                            CyberBadge(text = "BLOCKED", color = StatusError)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Permissions: ${target.allowedCategories}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                if (!isSelf) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        NeonOutlinedButton(
                                            text = if (target.isBlocked) "Unblock" else "Block",
                                            icon = Icons.Default.Block,
                                            accentColor = if (target.isBlocked) StatusSuccess else StatusError,
                                            onClick = { viewModel.toggleUserBlocked(target) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        NeonOutlinedButton(
                                            text = if (target.role == "ADMIN") "Set USER" else "Set ADMIN",
                                            onClick = { viewModel.toggleUserRole(target) },
                                            accentColor = ElectricPurple,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Publish Announcement", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = annTitle,
                                    onValueChange = { annTitle = it },
                                    label = { Text("Announcement Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberTextFieldColors()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = annMessage,
                                    onValueChange = { annMessage = it },
                                    label = { Text("Message") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberTextFieldColors()
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("INFO", "UPDATE", "ALERT").forEach { sev ->
                                        FilterChip(
                                            selected = annSeverity == sev,
                                            onClick = { annSeverity = sev },
                                            label = { Text(sev) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                NeonButton(
                                    text = "Publish Announcement",
                                    icon = Icons.Default.Campaign,
                                    enabled = annTitle.isNotBlank() && annMessage.isNotBlank(),
                                    onClick = {
                                        viewModel.createAnnouncement(annTitle, annMessage, annSeverity)
                                        annTitle = ""
                                        annMessage = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        items(announcements, key = { it.id }) { ann ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(ann.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Switch(checked = ann.isActive, onCheckedChange = { viewModel.toggleAnnouncement(ann) })
                                    IconButton(onClick = { viewModel.deleteAnnouncement(ann.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete announcement", tint = StatusError)
                                    }
                                }
                                Text(ann.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("${ann.severity} • by ${ann.createdBy}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                    3 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Feature Toggles & Gemini Config", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                ToggleRow("Enable Gemini AI Features", aiEnabled) { aiEnabled = it }
                                ToggleRow("Enable Command Center", commandsEnabled) { commandsEnabled = it }
                                ToggleRow("Enable Media Tools", mediaEnabled) { mediaEnabled = it }

                                Spacer(Modifier.height(8.dp))
                                Text("Default Gemini Model", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                                GeminiAiService.SUPPORTED_MODELS.forEach { m ->
                                    FilterChip(selected = defaultModel == m, onClick = { defaultModel = m }, label = { Text(m) })
                                }

                                Spacer(Modifier.height(10.dp))
                                Text("Version & Update Policy", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = latestVer,
                                    onValueChange = { latestVer = it },
                                    label = { Text("Latest Version (e.g. v1.1.0)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberTextFieldColors()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = minVer,
                                    onValueChange = { minVer = it },
                                    label = { Text("Minimum Required Version") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberTextFieldColors()
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = releaseNotes,
                                    onValueChange = { releaseNotes = it },
                                    label = { Text("Release Notes") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cyberTextFieldColors()
                                )
                                ToggleRow("Force Required Update", forceUpdate) { forceUpdate = it }

                                Spacer(Modifier.height(12.dp))
                                NeonButton(
                                    text = "Save Admin Config",
                                    icon = Icons.Default.CheckCircle,
                                    onClick = {
                                        viewModel.updateAdminAppConfig(
                                            appConfig.copy(
                                                aiEnabled = aiEnabled,
                                                commandsEnabled = commandsEnabled,
                                                mediaToolsEnabled = mediaEnabled,
                                                defaultGeminiModel = defaultModel,
                                                latestVersion = latestVer.trim(),
                                                minRequiredVersion = minVer.trim(),
                                                releaseNotes = releaseNotes.trim(),
                                                forceUpdate = forceUpdate
                                            )
                                        )
                                        configSaved = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (configSaved) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Admin configuration updated.", color = StatusSuccess, style = MaterialTheme.typography.bodyMedium)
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
private fun AdminStatBox(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun UpdateScreen(
    appConfig: AppConfigEntity,
    updateState: UpdateUiState,
    toolsViewModel: ToolsAndCommandsViewModel,
    onCheckUpdates: (String?) -> Unit,
    onOpenDownloads: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var repoInput by remember(appConfig.githubRepo) { mutableStateOf(appConfig.githubRepo) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Update Checker", subtitle = "GitHub Releases OTA Info", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = NeonCyan)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Installed Version: v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Build Code: ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("GitHub Releases Repository (owner/repo)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_repo_input"),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonButton(
                            text = if (updateState.isChecking) "Checking GitHub..." else "Check for Updates",
                            icon = Icons.Default.Refresh,
                            enabled = !updateState.isChecking,
                            onClick = { onCheckUpdates(repoInput) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_check_button")
                        )
                    }
                }

                if (updateState.isChecking) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(color = NeonCyan)
                        }
                    }
                }

                updateState.error?.let { err ->
                    item {
                        GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                            Text("Update Check Error", style = MaterialTheme.typography.titleMedium, color = StatusError)
                            Text(err, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }

                updateState.result?.let { info ->
                    item {
                        GlassCard(
                            borderColor = if (info.isUpdateAvailable) StatusWarning else StatusSuccess,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(info.releaseTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                CyberBadge(
                                    text = if (info.isUpdateAvailable) {
                                        if (info.isForceUpdate) "REQUIRED UPDATE" else "UPDATE READY"
                                    } else "UP TO DATE",
                                    color = if (info.isUpdateAvailable) StatusWarning else StatusSuccess
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Current: ${info.currentVersion}  →  Latest: ${info.latestVersion}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Text("Source: ${info.sourceLabel}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(Modifier.height(10.dp))
                            Text("Release Notes", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(info.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                            Spacer(Modifier.height(12.dp))
                            info.apkAsset?.let { asset ->
                                NeonButton(
                                    text = "Download ${asset.name} (${ImageAndFileTools.formatFileSize(asset.size)})",
                                    icon = Icons.Default.Download,
                                    onClick = {
                                        toolsViewModel.startDownload(
                                            title = "NINJA X MD ${info.latestVersion}",
                                            url = asset.browserDownloadUrl,
                                            fileName = asset.name,
                                            category = "APK",
                                            mimeType = "application/vnd.android.package-archive"
                                        )
                                        onOpenDownloads()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                            }

                            NeonOutlinedButton(
                                text = "Open GitHub Release Page",
                                icon = Icons.Default.OpenInNew,
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseHtmlUrl)))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Safe Android APK Installation Guidance", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "1. NINJA X MD never silently installs packages or bypasses Android security.\n" +
                                "2. After downloading an APK from your verified GitHub Release, open it from the Download Manager or your device Files app.\n" +
                                "3. Android will prompt you to confirm the update and allow 'Install unknown apps' if needed, preserving your existing local Room account & chat data when signed with the same key.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
