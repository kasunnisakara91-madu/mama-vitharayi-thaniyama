package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppAnnouncementEntity
import com.example.data.local.AppConfigEntity
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.DownloadItemEntity
import com.example.data.local.UserEntity
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ToolTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    user: UserEntity,
    appConfig: AppConfigEntity,
    announcements: List<AppAnnouncementEntity>,
    updateState: UpdateUiState,
    recentCommands: List<CommandHistoryEntity>,
    recentDownloads: List<DownloadItemEntity>,
    onOpenAi: () -> Unit,
    onOpenCommands: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenImageTools: () -> Unit,
    onOpenQrPdf: () -> Unit,
    onOpenFileTools: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCloudSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toolTiles = buildList {
        add(ToolTile("Cloud Sync", "Firestore notes & commands", Icons.Default.CloudSync, StatusSuccess, "tile_cloud_sync", onOpenCloudSync))
        add(ToolTile("Song Tools", "Search & 30s audio preview", Icons.Default.MusicNote, NeonCyan, "tile_song_tools", onOpenMusic))
        add(ToolTile("Video Tools", "YouTube & URL metadata", Icons.Default.VideoLibrary, CyberBlue, "tile_video_tools", onOpenVideo))
        add(ToolTile("Image & Stickers", "Compress, resize, stickers", Icons.Default.Image, ElectricPurple, "tile_image_tools", onOpenImageTools))
        add(ToolTile("QR & PDF Studio", "Generate, scan QR & PDF", Icons.Default.QrCode2, StatusSuccess, "tile_qr_pdf", onOpenQrPdf))
        add(ToolTile("File Manager", "Browse, share & clean", Icons.Default.FolderOpen, StatusWarning, "tile_file_tools", onOpenFileTools))
        add(ToolTile("Download Manager", "Live file progress & queue", Icons.Default.Download, NeonCyan, "tile_downloads", onOpenDownloads))
        add(ToolTile("Activity History", "Commands & AI logs", Icons.Default.History, CyberBlue, "tile_history", onOpenHistory))
        add(ToolTile("System Updates", "GitHub Releases checker", Icons.Default.SystemUpdate, ElectricPurple, "tile_updates", onOpenUpdates))
        add(ToolTile("Settings", "Models, prefix & backend", Icons.Default.Settings, TextSecondary, "tile_settings", onOpenSettings))
        if (user.role == "ADMIN") {
            add(ToolTile("Admin Console", "Users, stats & config", Icons.Default.AdminPanelSettings, StatusWarning, "tile_admin", onOpenAdmin))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row: Logo, App Name, Version, Profile Avatar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_ninja_emblem),
                        contentDescription = "NINJA X MD Logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = user.customBotName ?: appConfig.botName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CyberBadge(text = "v${BuildConfig.VERSION_NAME}", color = NeonCyan)
                            CyberBadge(text = appConfig.logoTag, color = ElectricPurple)
                        }
                    }
                }
                GlassCard(
                    onClick = onOpenProfile,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("home_profile_chip")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.img_ninja_avatar),
                            contentDescription = "User profile avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(1.dp, NeonCyan, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = user.username,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Hero Welcome Card with Cyber Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, CyberBorder, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_cyber),
                    contentDescription = "Cyber dashboard banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    CyberObsidian.copy(alpha = 0.25f),
                                    CyberObsidian.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Welcome back, ${user.username}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Engine: ${appConfig.defaultGeminiModel} • Prefix: ${user.customPrefix ?: appConfig.commandPrefix} • Role: ${user.role}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassCard(
                            onClick = onOpenAi,
                            borderColor = NeonCyan.copy(alpha = 0.65f),
                            containerColor = NeonCyan.copy(alpha = 0.14f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_ai_shortcut")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("AI Assistant", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                        GlassCard(
                            onClick = onOpenCommands,
                            borderColor = ElectricPurple.copy(alpha = 0.65f),
                            containerColor = ElectricPurple.copy(alpha = 0.18f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_command_shortcut")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Terminal, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Command Hub", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Update Notification Banner if available
        val updateInfo = updateState.result
        if (updateInfo != null && updateInfo.isUpdateAvailable) {
            item {
                GlassCard(
                    onClick = onOpenUpdates,
                    borderColor = StatusWarning.copy(alpha = 0.8f),
                    containerColor = StatusWarning.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_update_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = StatusWarning)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update Available: ${updateInfo.latestVersion}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusWarning
                            )
                            Text(
                                text = if (updateInfo.isForceUpdate) "Required update — tap to inspect & download APK."
                                else "New release ready on ${updateInfo.sourceLabel}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Active Announcements
        if (announcements.isNotEmpty()) {
            item {
                val topAnn = announcements.first()
                GlassCard(
                    borderColor = CyberBlue.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = CyberBlue)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(topAnn.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(topAnn.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Tool Grid Title
        item {
            Text(
                text = "Cyber Modules & Utilities",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        // 2-column grid of tool tiles
        val rows = toolTiles.chunked(2)
        items(rows) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    GlassCard(
                        onClick = tile.onClick,
                        borderColor = tile.accent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.tag)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tile.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(tile.icon, contentDescription = tile.title, tint = tile.accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(tile.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(tile.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Recent Activities
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Activities", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                CyberBadge(text = "${recentCommands.size + recentDownloads.size} logs", color = CyberBlue)
            }
        }

        if (recentCommands.isEmpty() && recentDownloads.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    CyberEmptyState(
                        icon = Icons.Default.PictureAsPdf,
                        title = "No recent activity yet",
                        subtitle = "Run a command like .alive, chat with Gemini AI, or process media files to populate your feed."
                    )
                }
            }
        } else {
            items(recentCommands.take(4), key = { "cmd_${it.id}" }) { cmd ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cmd.commandInput,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        CyberBadge(
                            text = "${cmd.executionTimeMs}ms",
                            color = if (cmd.success) StatusSuccess else StatusWarning
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = cmd.outputText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatShortTime(cmd.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

fun formatShortTime(ts: Long): String {
    return SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(ts))
}
