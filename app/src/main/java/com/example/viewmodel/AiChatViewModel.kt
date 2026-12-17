package com.example.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiMode
import com.example.data.ai.AiStreamEvent
import com.example.data.ai.ChatTurn
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.UsageStatEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AiChatUiState(
    val selectedMode: AiMode = AiMode.CHAT,
    val selectedModel: String = "gemini-4-hydrogen",
    val activeSessionId: Long? = null,
    val isLoading: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiChatViewModel(
    private val container: AppContainer,
    private val userId: Long,
    initialDefaultModel: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiChatUiState(selectedModel = initialDefaultModel))
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<List<ChatSessionEntity>> = container.database.chatDao()
        .observeSessions(userId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessageEntity>> = _uiState
        .flatMapLatest { state ->
            val sid = state.activeSessionId
            if (sid == null) flowOf(emptyList()) else container.database.chatDao().observeMessages(sid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var streamJob: Job? = null

    fun selectMode(mode: AiMode) {
        _uiState.value = _uiState.value.copy(selectedMode = mode, errorMessage = null)
    }

    fun selectModel(modelName: String) {
        _uiState.value = _uiState.value.copy(selectedModel = modelName, errorMessage = null)
    }

    fun selectSession(session: ChatSessionEntity) {
        val mode = AiMode.entries.firstOrNull { it.id == session.modeId } ?: AiMode.CHAT
        _uiState.value = _uiState.value.copy(
            activeSessionId = session.id,
            selectedMode = mode,
            errorMessage = null
        )
    }

    fun startNewConversation(mode: AiMode = _uiState.value.selectedMode) {
        streamJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedMode = mode,
            activeSessionId = null,
            isLoading = false,
            streamingText = "",
            errorMessage = null
        )
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            container.database.chatDao().deleteMessagesForSession(sessionId)
            container.database.chatDao().deleteSession(sessionId)
            if (_uiState.value.activeSessionId == sessionId) {
                startNewConversation()
            }
        }
    }

    fun sendMessage(promptRaw: String, imageBitmap: Bitmap? = null, imageUriLabel: String? = null) {
        val prompt = promptRaw.trim()
        if (prompt.isEmpty() && imageBitmap == null) return

        val effectivePrompt = prompt.ifEmpty { "Analyze this image in detail." }
        val currentState = _uiState.value
        val mode = currentState.selectedMode
        val modelName = currentState.selectedModel

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val chatDao = container.database.chatDao()
            val now = System.currentTimeMillis()

            val sessionId = currentState.activeSessionId ?: chatDao.insertSession(
                ChatSessionEntity(
                    userId = userId,
                    title = effectivePrompt.take(40),
                    modeId = mode.id,
                    createdAt = now,
                    updatedAt = now
                )
            )

            val historyTurns = chatDao.getMessages(sessionId).map { ChatTurn(it.role, it.text) }

            chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    text = effectivePrompt,
                    imageUri = imageUriLabel,
                    timestamp = now
                )
            )
            chatDao.updateSessionMeta(sessionId, effectivePrompt.take(40), now)

            _uiState.value = _uiState.value.copy(
                activeSessionId = sessionId,
                isLoading = true,
                streamingText = "",
                errorMessage = null
            )

            container.geminiAiService.streamChat(
                mode = mode,
                selectedModelName = modelName,
                history = historyTurns,
                prompt = effectivePrompt,
                imageBitmap = imageBitmap
            ).collect { event ->
                when (event) {
                    AiStreamEvent.Loading -> {
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    }
                    is AiStreamEvent.Chunk -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            streamingText = event.accumulatedText
                        )
                    }
                    is AiStreamEvent.Completed -> {
                        chatDao.insertMessage(
                            ChatMessageEntity(
                                sessionId = sessionId,
                                role = "model",
                                text = event.fullText,
                                modelUsed = event.modelUsed,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                        container.database.usageStatDao().insert(
                            UsageStatEntity(
                                userId = userId,
                                featureType = if (imageBitmap != null) "AI_VISION" else "AI_CHAT",
                                modelOrDetail = event.modelUsed,
                                success = true
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            streamingText = "",
                            errorMessage = null
                        )
                    }
                    is AiStreamEvent.Error -> {
                        container.database.usageStatDao().insert(
                            UsageStatEntity(
                                userId = userId,
                                featureType = if (imageBitmap != null) "AI_VISION" else "AI_CHAT",
                                modelOrDetail = modelName,
                                success = false
                            )
                        )
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            streamingText = "",
                            errorMessage = event.message
                        )
                    }
                }
            }
        }
    }

    fun regenerateLastResponse() {
        val currentMessages = messages.value
        val lastUserMsg = currentMessages.lastOrNull { it.role == "user" } ?: return
        val lastModelMsg = currentMessages.lastOrNull { it.role == "model" }
        viewModelScope.launch {
            if (lastModelMsg != null && lastModelMsg.timestamp >= lastUserMsg.timestamp) {
                container.database.chatDao().deleteMessage(lastModelMsg.id)
            }
            val sid = _uiState.value.activeSessionId ?: return@launch
            val remainingHistory = container.database.chatDao().getMessages(sid)
                .dropLast(1)
                .map { ChatTurn(it.role, it.text) }

            val mode = _uiState.value.selectedMode
            val modelName = _uiState.value.selectedModel
            _uiState.value = _uiState.value.copy(isLoading = true, streamingText = "", errorMessage = null)

            container.geminiAiService.streamChat(
                mode = mode,
                selectedModelName = modelName,
                history = remainingHistory,
                prompt = lastUserMsg.text
            ).collect { event ->
                when (event) {
                    AiStreamEvent.Loading -> _uiState.value = _uiState.value.copy(isLoading = true)
                    is AiStreamEvent.Chunk -> _uiState.value = _uiState.value.copy(isLoading = false, streamingText = event.accumulatedText)
                    is AiStreamEvent.Completed -> {
                        container.database.chatDao().insertMessage(
                            ChatMessageEntity(
                                sessionId = sid,
                                role = "model",
                                text = event.fullText,
                                modelUsed = event.modelUsed
                            )
                        )
                        _uiState.value = _uiState.value.copy(isLoading = false, streamingText = "")
                    }
                    is AiStreamEvent.Error -> {
                        _uiState.value = _uiState.value.copy(isLoading = false, streamingText = "", errorMessage = event.message)
                    }
                }
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val userId: Long,
        private val initialDefaultModel: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiChatViewModel(container, userId, initialDefaultModel) as T
        }
    }
}
