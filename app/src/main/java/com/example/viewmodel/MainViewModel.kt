package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppAnnouncementEntity
import com.example.data.local.AppConfigEntity
import com.example.data.local.UserEntity
import com.example.data.remote.NetworkModule
import com.example.data.repository.AuthResult
import com.example.tools.UpdateCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AuthSessionUiState {
    data object Splash : AuthSessionUiState
    data class Unauthenticated(val hasUsers: Boolean, val hasAdmin: Boolean) : AuthSessionUiState
    data class Authenticated(val user: UserEntity) : AuthSessionUiState
}

data class AuthFormState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val result: UpdateCheckResult? = null,
    val error: String? = null
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val _sessionState = MutableStateFlow<AuthSessionUiState>(AuthSessionUiState.Splash)
    val sessionState: StateFlow<AuthSessionUiState> = _sessionState.asStateFlow()

    private val _authFormState = MutableStateFlow(AuthFormState())
    val authFormState: StateFlow<AuthFormState> = _authFormState.asStateFlow()

    private val _updateUiState = MutableStateFlow(UpdateUiState())
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _backendHealthText = MutableStateFlow<String?>(null)
    val backendHealthText: StateFlow<String?> = _backendHealthText.asStateFlow()

    val appConfig: StateFlow<AppConfigEntity> = container.database.appConfigDao()
        .observeConfig()
        .map { it ?: AppConfigEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfigEntity())

    val activeAnnouncements: StateFlow<List<AppAnnouncementEntity>> = container.database.announcementDao()
        .observeActiveAnnouncements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            container.authRepository.ensureDefaultsInitialized()
            delay(850)
            val restored = container.authRepository.restoreSession()
            if (restored != null) {
                _sessionState.value = AuthSessionUiState.Authenticated(restored)
                checkForUpdates()
            } else {
                val hasUsers = container.authRepository.hasAnyUsers()
                val hasAdmin = container.authRepository.hasAnyAdmin()
                _sessionState.value = AuthSessionUiState.Unauthenticated(hasUsers, hasAdmin)
            }
        }
    }

    fun clearAuthFeedback() {
        _authFormState.value = AuthFormState()
    }

    fun login(identifier: String, password: String, rememberMe: Boolean, requireAdmin: Boolean = false) {
        viewModelScope.launch {
            _authFormState.value = AuthFormState(isLoading = true)
            when (val res = container.authRepository.login(identifier, password, rememberMe, requireAdmin)) {
                is AuthResult.Success -> {
                    _authFormState.value = AuthFormState()
                    _sessionState.value = AuthSessionUiState.Authenticated(res.user)
                    checkForUpdates()
                }
                is AuthResult.Error -> {
                    _authFormState.value = AuthFormState(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun register(
        username: String,
        email: String,
        password: String,
        confirmPassword: String,
        registerAsAdmin: Boolean
    ) {
        viewModelScope.launch {
            _authFormState.value = AuthFormState(isLoading = true)
            when (val res = container.authRepository.register(username, email, password, confirmPassword, registerAsAdmin)) {
                is AuthResult.Success -> {
                    _authFormState.value = AuthFormState()
                    _sessionState.value = AuthSessionUiState.Authenticated(res.user)
                    checkForUpdates()
                }
                is AuthResult.Error -> {
                    _authFormState.value = AuthFormState(isLoading = false, error = res.message)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            container.authRepository.logout()
            val hasUsers = container.authRepository.hasAnyUsers()
            val hasAdmin = container.authRepository.hasAnyAdmin()
            _authFormState.value = AuthFormState()
            _sessionState.value = AuthSessionUiState.Unauthenticated(hasUsers, hasAdmin)
        }
    }

    fun refreshCurrentUser() {
        viewModelScope.launch {
            val current = (_sessionState.value as? AuthSessionUiState.Authenticated)?.user ?: return@launch
            val refreshed = container.authRepository.refreshUser(current.id)
            if (refreshed == null || refreshed.isBlocked) {
                logout()
            } else {
                _sessionState.value = AuthSessionUiState.Authenticated(refreshed)
            }
        }
    }

    fun checkForUpdates(customRepoOverride: String? = null) {
        viewModelScope.launch {
            _updateUiState.value = _updateUiState.value.copy(isChecking = true, error = null)
            val cfg = appConfig.value
            val repo = customRepoOverride?.trim()?.takeIf { it.isNotBlank() } ?: cfg.githubRepo
            val res = container.downloadAndUpdateRepository.checkGitHubUpdates(
                repoSlug = repo,
                currentVersion = "v${BuildConfig.VERSION_NAME}",
                configuredLatestVersion = cfg.latestVersion,
                configuredMinVersion = cfg.minRequiredVersion,
                configuredReleaseNotes = cfg.releaseNotes,
                forceUpdateFlag = cfg.forceUpdate
            )
            res.fold(
                onSuccess = { info ->
                    _updateUiState.value = UpdateUiState(isChecking = false, result = info, error = null)
                },
                onFailure = { err ->
                    _updateUiState.value = UpdateUiState(
                        isChecking = false,
                        result = _updateUiState.value.result,
                        error = err.localizedMessage ?: "Failed to check for updates."
                    )
                }
            )
        }
    }

    fun updateUserSettings(
        botName: String,
        prefix: String,
        defaultModel: String,
        githubRepo: String,
        backendUrl: String
    ) {
        viewModelScope.launch {
            val cfg = appConfig.value
            container.database.appConfigDao().upsertConfig(
                cfg.copy(
                    botName = botName.trim().ifBlank { cfg.botName },
                    commandPrefix = prefix.trim().take(2).ifBlank { "." },
                    defaultGeminiModel = defaultModel,
                    githubRepo = githubRepo.trim().ifBlank { cfg.githubRepo },
                    backendBaseUrl = backendUrl.trim()
                )
            )
        }
    }

    fun testCustomBackend(url: String) {
        viewModelScope.launch {
            _backendHealthText.value = "Testing connection..."
            val res = NetworkModule.checkCustomBackendHealth(url)
            _backendHealthText.value = res.fold(
                onSuccess = { (code, body) -> "HTTP $code: ${body.ifBlank { "OK" }}" },
                onFailure = { err -> "Connection failed: ${err.localizedMessage ?: "Error"}" }
            )
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
