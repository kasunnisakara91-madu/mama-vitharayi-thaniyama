package com.example.viewmodel

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.commands.CommandExecutionResult
import com.example.data.local.AppAnnouncementEntity
import com.example.data.local.AppConfigEntity
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.DownloadItemEntity
import com.example.data.local.UsageStatEntity
import com.example.data.local.UserEntity
import com.example.data.remote.ItunesTrack
import com.example.data.remote.LinkProbeResult
import com.example.data.remote.NetworkModule
import com.example.data.remote.YouTubeOEmbedResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CommandUiState(
    val isRunning: Boolean = false,
    val lastResult: CommandExecutionResult? = null
)

data class MusicSearchUiState(
    val isSearching: Boolean = false,
    val tracks: List<ItunesTrack> = emptyList(),
    val playingTrackId: Long? = null,
    val error: String? = null
)

data class VideoToolsUiState(
    val isLoading: Boolean = false,
    val ytInfo: YouTubeOEmbedResponse? = null,
    val linkProbe: LinkProbeResult? = null,
    val error: String? = null
)

class ToolsAndCommandsViewModel(
    private val container: AppContainer,
    private val user: UserEntity
) : ViewModel() {

    private val _commandState = MutableStateFlow(CommandUiState())
    val commandState: StateFlow<CommandUiState> = _commandState.asStateFlow()

    private val _musicState = MutableStateFlow(MusicSearchUiState())
    val musicState: StateFlow<MusicSearchUiState> = _musicState.asStateFlow()

    private val _videoState = MutableStateFlow(VideoToolsUiState())
    val videoState: StateFlow<VideoToolsUiState> = _videoState.asStateFlow()

    val commandHistory: StateFlow<List<CommandHistoryEntity>> = container.database.commandHistoryDao()
        .observeHistory(user.id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItemEntity>> = container.downloadAndUpdateRepository
        .observeDownloads(user.id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin Flows
    val allUsers: StateFlow<List<UserEntity>> = container.authRepository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAnnouncements: StateFlow<List<AppAnnouncementEntity>> = container.database.announcementDao()
        .observeAllAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStats: StateFlow<List<UsageStatEntity>> = container.database.usageStatDao()
        .observeRecentStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var mediaPlayer: MediaPlayer? = null

    fun executeCommand(rawInput: String, prefix: String) {
        if (rawInput.isBlank()) return
        viewModelScope.launch {
            _commandState.value = _commandState.value.copy(isRunning = true)
            val result = container.commandExecutor.execute(rawInput, user, prefix)
            _commandState.value = CommandUiState(isRunning = false, lastResult = result)
        }
    }

    fun clearCommandHistory() {
        viewModelScope.launch {
            container.database.commandHistoryDao().clearForUser(user.id)
        }
    }

    fun searchMusic(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _musicState.value = _musicState.value.copy(isSearching = true, error = null)
            try {
                val res = NetworkModule.itunesApi.searchMusic(term = query.trim(), limit = 15)
                container.database.usageStatDao().insert(
                    UsageStatEntity(userId = user.id, featureType = "MUSIC", modelOrDetail = query.trim(), success = true)
                )
                _musicState.value = _musicState.value.copy(
                    isSearching = false,
                    tracks = res.results,
                    error = if (res.results.isEmpty()) "No songs matched \"$query\"." else null
                )
            } catch (e: Exception) {
                _musicState.value = _musicState.value.copy(
                    isSearching = false,
                    error = "Music search failed: ${e.localizedMessage ?: "Network unavailable"}"
                )
            }
        }
    }

    fun toggleAudioPreview(track: ItunesTrack) {
        val previewUrl = track.previewUrl ?: return
        if (_musicState.value.playingTrackId == track.trackId) {
            stopAudioPreview()
            return
        }
        stopAudioPreview()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(previewUrl)
                setOnPreparedListener {
                    it.start()
                    _musicState.value = _musicState.value.copy(playingTrackId = track.trackId)
                }
                setOnCompletionListener {
                    _musicState.value = _musicState.value.copy(playingTrackId = null)
                }
                setOnErrorListener { _, _, _ ->
                    _musicState.value = _musicState.value.copy(
                        playingTrackId = null,
                        error = "Unable to stream audio preview."
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure { err ->
            _musicState.value = _musicState.value.copy(
                playingTrackId = null,
                error = err.localizedMessage ?: "Audio preview error."
            )
        }
    }

    fun stopAudioPreview() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _musicState.value = _musicState.value.copy(playingTrackId = null)
    }

    fun inspectYouTubeVideo(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _videoState.value = VideoToolsUiState(isLoading = true)
            try {
                val info = NetworkModule.youTubeOEmbedApi.getVideoInfo(url.trim())
                container.database.usageStatDao().insert(
                    UsageStatEntity(userId = user.id, featureType = "VIDEO", modelOrDetail = "YouTube oEmbed", success = true)
                )
                _videoState.value = VideoToolsUiState(isLoading = false, ytInfo = info)
            } catch (e: Exception) {
                _videoState.value = VideoToolsUiState(
                    isLoading = false,
                    error = "YouTube lookup failed: ${e.localizedMessage ?: "Invalid URL or network error"}"
                )
            }
        }
    }

    fun probeMediaUrl(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _videoState.value = VideoToolsUiState(isLoading = true)
            val res = NetworkModule.probeUrlMetadata(url.trim())
            res.fold(
                onSuccess = { probe ->
                    _videoState.value = VideoToolsUiState(isLoading = false, linkProbe = probe)
                },
                onFailure = { err ->
                    _videoState.value = VideoToolsUiState(
                        isLoading = false,
                        error = "URL inspection failed: ${err.localizedMessage ?: "Network error"}"
                    )
                }
            )
        }
    }

    fun startDownload(title: String, url: String, fileName: String, category: String, mimeType: String) {
        viewModelScope.launch {
            container.downloadAndUpdateRepository.downloadFile(
                userId = user.id,
                title = title,
                sourceUrl = url,
                fileName = fileName,
                category = category,
                mimeType = mimeType
            )
        }
    }

    fun deleteDownload(item: DownloadItemEntity) {
        viewModelScope.launch {
            container.downloadAndUpdateRepository.deleteDownload(item)
        }
    }

    fun recordToolStat(featureType: String, detail: String) {
        viewModelScope.launch {
            container.database.usageStatDao().insert(
                UsageStatEntity(userId = user.id, featureType = featureType, modelOrDetail = detail, success = true)
            )
        }
    }

    // ADMIN ACTIONS (role-checked)
    private fun requireAdmin(): Boolean = user.role == "ADMIN"

    fun toggleUserBlocked(target: UserEntity) {
        if (!requireAdmin() || target.id == user.id) return
        viewModelScope.launch {
            container.authRepository.setUserBlocked(target.id, !target.isBlocked)
        }
    }

    fun toggleUserRole(target: UserEntity) {
        if (!requireAdmin() || target.id == user.id) return
        viewModelScope.launch {
            val nextRole = if (target.role == "ADMIN") "USER" else "ADMIN"
            container.authRepository.setUserRole(target.id, nextRole)
        }
    }

    fun updateUserAllowedCategories(target: UserEntity, categories: String) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            container.authRepository.setUserCategories(target.id, categories)
        }
    }

    fun createAnnouncement(title: String, message: String, severity: String) {
        if (!requireAdmin() || title.isBlank() || message.isBlank()) return
        viewModelScope.launch {
            container.database.announcementDao().insert(
                AppAnnouncementEntity(
                    title = title.trim(),
                    message = message.trim(),
                    severity = severity,
                    isActive = true,
                    createdBy = user.username
                )
            )
        }
    }

    fun toggleAnnouncement(item: AppAnnouncementEntity) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            container.database.announcementDao().setActive(item.id, !item.isActive)
        }
    }

    fun deleteAnnouncement(id: Long) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            container.database.announcementDao().delete(id)
        }
    }

    fun updateAdminAppConfig(newConfig: AppConfigEntity) {
        if (!requireAdmin()) return
        viewModelScope.launch {
            container.database.appConfigDao().upsertConfig(newConfig)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAudioPreview()
    }

    class Factory(
        private val container: AppContainer,
        private val user: UserEntity
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ToolsAndCommandsViewModel(container, user) as T
        }
    }
}
