package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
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

@Composable
fun MusicSearchScreen(
    viewModel: ToolsAndCommandsViewModel,
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val state by viewModel.musicState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var downloadQueuedNotice by remember { mutableStateOf<String?>(null) }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Song Tools", subtitle = "iTunes Music Search & Preview", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search song, artist, or album") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_search_input"),
                            colors = cyberTextFieldColors()
                        )
                        Spacer(Modifier.height(10.dp))
                        NeonButton(
                            text = if (state.isSearching) "Searching..." else "Search Music",
                            enabled = !state.isSearching && query.isNotBlank(),
                            onClick = { viewModel.searchMusic(query) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_search_button")
                        )
                        downloadQueuedNotice?.let { msg ->
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(msg, style = MaterialTheme.typography.bodyMedium, color = StatusSuccess, modifier = Modifier.weight(1f))
                                NeonOutlinedButton(text = "View Queue", onClick = onOpenDownloads)
                            }
                        }
                    }
                }

                if (state.isSearching) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(color = NeonCyan)
                        }
                    }
                } else if (!state.error.isNullOrBlank()) {
                    item {
                        GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                            Text(state.error!!, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else if (state.tracks.isEmpty()) {
                    item {
                        CyberEmptyState(
                            icon = Icons.Default.MusicNote,
                            title = "Search for any track",
                            subtitle = "Powered by real iTunes Music Search API with artwork, artist metadata, 30-second AAC audio playback, and Download Manager support."
                        )
                    }
                } else {
                    items(state.tracks, key = { it.trackId }) { track ->
                        val isPlaying = state.playingTrackId == track.trackId
                        val durationSec = ((track.trackTimeMillis ?: 0L) / 1000L)
                        val durationFormatted = if (durationSec > 0) "${durationSec / 60}:${"%02d".format(durationSec % 60)}" else "--:--"

                        GlassCard(
                            borderColor = if (isPlaying) NeonCyan else CyberBlue.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = track.artworkUrl100,
                                    contentDescription = "${track.trackName} artwork",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.trackName ?: "Unknown Track",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artistName ?: "Unknown Artist",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeonCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.collectionName ?: "Single"} • $durationFormatted",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!track.previewUrl.isNullOrBlank()) {
                                    IconButton(onClick = { viewModel.toggleAudioPreview(track) }) {
                                        Icon(
                                            if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Stop preview" else "Play 30s preview",
                                            tint = NeonCyan
                                        )
                                    }
                                    IconButton(onClick = {
                                        viewModel.startDownload(
                                            title = "${track.trackName ?: "Track"} - ${track.artistName ?: "Artist"} (Preview)",
                                            url = track.previewUrl,
                                            fileName = "${track.trackName ?: "track"}_${track.trackId}.m4a",
                                            category = "AUDIO",
                                            mimeType = "audio/mp4"
                                        )
                                        downloadQueuedNotice = "Downloading '${track.trackName}' preview..."
                                    }) {
                                        Icon(Icons.Default.Download, contentDescription = "Download audio preview", tint = ElectricPurple)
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
fun VideoToolsScreen(
    viewModel: ToolsAndCommandsViewModel,
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val state by viewModel.videoState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var ytUrlInput by remember { mutableStateOf("") }
    var mediaUrlInput by remember { mutableStateOf("") }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Video & Link Tools", subtitle = "Metadata & Safe Media Probe", onBack = onBack)
            TabRow(selectedTabIndex = selectedTab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("YouTube Inspector") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("TikTok / FB / MediaFire") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("YouTube Video Info (oEmbed)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = ytUrlInput,
                                onValueChange = { ytUrlInput = it },
                                label = { Text("Paste YouTube URL") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("youtube_url_input"),
                                colors = cyberTextFieldColors()
                            )
                            Spacer(Modifier.height(10.dp))
                            NeonButton(
                                text = if (state.isLoading) "Fetching Info..." else "Inspect YouTube Video",
                                enabled = !state.isLoading && ytUrlInput.isNotBlank(),
                                onClick = { viewModel.inspectYouTubeVideo(ytUrlInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("youtube_inspect_button")
                            )
                        }
                    }

                    state.ytInfo?.let { yt ->
                        item {
                            GlassCard(borderColor = NeonCyan.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                                yt.thumbnailUrl?.let { thumb ->
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = "YouTube thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                                Text(yt.title ?: "Untitled Video", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text("Channel: ${yt.authorName ?: "Unknown"}", style = MaterialTheme.typography.bodyMedium, color = NeonCyan)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "To comply with YouTube & Google Play policy, copyrighted stream ripping is disabled. You can inspect metadata, save thumbnail, or open in YouTube.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    yt.thumbnailUrl?.let { thumb ->
                                        NeonButton(
                                            text = "Save Thumbnail",
                                            icon = Icons.Default.Download,
                                            onClick = {
                                                viewModel.startDownload(
                                                    title = "${yt.title ?: "YouTube"} Thumbnail",
                                                    url = thumb,
                                                    fileName = "yt_thumb_${System.currentTimeMillis()}.jpg",
                                                    category = "IMAGE",
                                                    mimeType = "image/jpeg"
                                                )
                                                onOpenDownloads()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    NeonOutlinedButton(
                                        text = "Open Video",
                                        icon = Icons.Default.OpenInNew,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ytUrlInput.trim())))
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Social & File Link Inspector", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Probes TikTok, Facebook, MediaFire, or direct media URLs for HTTP headers, content type, size, and OpenGraph metadata.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = mediaUrlInput,
                                onValueChange = { mediaUrlInput = it },
                                label = { Text("Paste TikTok / Facebook / MediaFire / Direct URL") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("media_probe_input"),
                                colors = cyberTextFieldColors()
                            )
                            Spacer(Modifier.height(10.dp))
                            NeonButton(
                                text = if (state.isLoading) "Probing URL..." else "Inspect URL",
                                enabled = !state.isLoading && mediaUrlInput.isNotBlank(),
                                onClick = { viewModel.probeMediaUrl(mediaUrlInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("media_probe_button")
                            )
                        }
                    }

                    state.linkProbe?.let { probe ->
                        item {
                            GlassCard(borderColor = CyberBlue.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CyberBadge(text = "HTTP ${probe.statusCode}", color = if (probe.statusCode in 200..299) StatusSuccess else StatusWarning)
                                    CyberBadge(
                                        text = if (probe.isDirectDownloadable) "DIRECT FILE" else "WEB PAGE",
                                        color = if (probe.isDirectDownloadable) NeonCyan else ElectricPurple
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(probe.title ?: probe.url, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text("Content-Type: ${probe.contentType}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                if (probe.contentLength > 0) {
                                    Text("Size: ${probe.contentLength / 1024} KB", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (!probe.description.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(probe.description, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                                }
                                Spacer(Modifier.height(10.dp))
                                if (probe.isDirectDownloadable) {
                                    NeonButton(
                                        text = "Download to Manager",
                                        icon = Icons.Default.Download,
                                        onClick = {
                                            viewModel.startDownload(
                                                title = probe.title ?: "Media Download",
                                                url = probe.url,
                                                fileName = "media_${System.currentTimeMillis()}",
                                                category = "FILE",
                                                mimeType = probe.contentType
                                            )
                                            onOpenDownloads()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "Social platforms restrict unauthenticated direct video extraction in standalone apps. Use Open in Browser to view or share officially.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusWarning
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    NeonOutlinedButton(
                                        text = "Open in Browser",
                                        icon = Icons.Default.OpenInNew,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(probe.url)))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                if (!state.error.isNullOrBlank()) {
                    item {
                        GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                            Text(state.error!!, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (state.ytInfo == null && state.linkProbe == null && state.error == null && !state.isLoading) {
                    item {
                        CyberEmptyState(
                            icon = Icons.Default.VideoLibrary,
                            title = "Video & Link Inspector Ready",
                            subtitle = "Paste a YouTube, TikTok, Facebook, MediaFire, or direct media URL above to inspect real metadata."
                        )
                    }
                }
            }
        }
    }
}
