package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.AiMode
import com.example.data.ai.GeminiAiService
import com.example.data.local.ChatMessageEntity
import com.example.tools.ImageAndFileTools
import com.example.ui.components.CyberBadge
import com.example.ui.components.FormattedMarkdownText
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AiChatViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    viewModel: AiChatViewModel,
    aiEnabled: Boolean,
    onSaveToCloud: ((title: String, content: String, modeId: String, modelUsed: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputPrompt by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachedUri = uri
            scope.launch {
                attachedBitmap = ImageAndFileTools.loadBitmapFromUri(context, uri, maxDim = 1536)
            }
        }
    }

    LaunchedEffect(messages.size, uiState.streamingText) {
        if (messages.isNotEmpty() || uiState.streamingText.isNotEmpty()) {
            listState.animateScrollToItem((messages.size + if (uiState.streamingText.isNotEmpty()) 1 else 0).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberDeepNavy.copy(alpha = 0.85f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { showModeSheet = true }
            ) {
                Image(
                    painter = painterResource(R.drawable.img_ai_core),
                    contentDescription = "Gemini AI Core",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, NeonCyan, CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = uiState.selectedMode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CyberBadge(text = uiState.selectedModel, color = NeonCyan)
                        Text("Tap to switch mode", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
            Row {
                IconButton(
                    onClick = { showModeSheet = true },
                    modifier = Modifier.testTag("ai_modes_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Select AI Mode", tint = NeonCyan)
                }
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier.testTag("ai_history_button")
                ) {
                    Icon(Icons.Default.History, contentDescription = "Chat History", tint = ElectricPurple)
                }
                IconButton(
                    onClick = { viewModel.startNewConversation() },
                    modifier = Modifier.testTag("ai_new_chat_button")
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = "New Conversation", tint = TextPrimary)
                }
            }
        }

        // Model switcher row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GeminiAiService.SUPPORTED_MODELS.forEach { model ->
                FilterChip(
                    selected = uiState.selectedModel == model,
                    onClick = { viewModel.selectModel(model) },
                    label = { Text(model, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan
                    )
                )
            }
        }

        // Chat transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && !uiState.isLoading && uiState.streamingText.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.img_ai_core),
                                contentDescription = "AI Core",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(uiState.selectedMode.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(uiState.selectedMode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Quick Prompts:", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Spacer(Modifier.height(6.dp))
                        val samples = when (uiState.selectedMode) {
                            AiMode.SINHALA -> listOf(
                                "ශ්‍රී ලංකාවේ තාක්ෂණික දියුණුව ගැන කෙටි විස්තරයක් ලියන්න.",
                                "Kotlin සහ React Native අතර වෙනස සිංහලෙන් පැහැදිලි කරන්න."
                            )
                            AiMode.CODE_GEN, AiMode.NODE_JS, AiMode.REACT_NATIVE -> listOf(
                                "Write an Express JWT auth middleware with rate limiting.",
                                "Build a responsive cyber card component."
                            )
                            else -> listOf(
                                "Explain how NINJA X MD commands work.",
                                "Summarize the benefits of PBKDF2 password hashing."
                            )
                        }
                        samples.forEach { sample ->
                            TextButton(
                                onClick = { inputPrompt = sample },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(sample, color = ElectricPurple, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    isLastModelMessage = msg.role == "model" && msg.id == messages.lastOrNull { it.role == "model" }?.id,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.text))
                        copiedNotice = true
                    },
                    onRegenerate = { viewModel.regenerateLastResponse() },
                    onSaveToCloud = if (msg.role == "model" && onSaveToCloud != null) {
                        {
                            onSaveToCloud(
                                uiState.selectedMode.title,
                                msg.text,
                                uiState.selectedMode.name,
                                msg.modelUsed ?: uiState.selectedModel
                            )
                        }
                    } else null
                )
            }

            if (uiState.streamingText.isNotEmpty()) {
                item(key = "streaming_bubble") {
                    GlassCard(
                        borderColor = NeonCyan.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gemini Streaming...", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        Spacer(Modifier.height(8.dp))
                        FormattedMarkdownText(markdown = uiState.streamingText)
                    }
                }
            } else if (uiState.isLoading) {
                item(key = "loading_bubble") {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Thinking with ${uiState.selectedModel}...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item(key = "error_bubble") {
                    GlassCard(
                        borderColor = StatusError,
                        containerColor = StatusError.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Gemini Error", style = MaterialTheme.typography.titleMedium, color = StatusError)
                        Spacer(Modifier.height(4.dp))
                        Text(uiState.errorMessage!!, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }

        if (copiedNotice) {
            Text(
                text = "Response copied to clipboard",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
            LaunchedEffect(copiedNotice) {
                kotlinx.coroutines.delay(1500)
                copiedNotice = false
            }
        }

        // Attached image preview
        attachedBitmap?.let { bmp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Attached image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, NeonCyan, RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(10.dp))
                Text("Image attached for Gemini Vision", style = MaterialTheme.typography.bodyMedium, color = NeonCyan, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedBitmap = null; attachedUri = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove attachment", tint = TextSecondary)
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberDeepNavy)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.selectedMode.supportsVision) {
                IconButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("ai_attach_image_button")
                ) {
                    Icon(Icons.Default.AttachFile, contentDescription = "Attach image", tint = ElectricPurple)
                }
            }
            OutlinedTextField(
                value = inputPrompt,
                onValueChange = { inputPrompt = it },
                placeholder = {
                    Text(
                        if (!aiEnabled) "AI disabled by admin"
                        else "Ask ${uiState.selectedMode.title}..."
                    )
                },
                enabled = aiEnabled,
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
                colors = cyberTextFieldColors()
            )
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val text = inputPrompt
                    val bmp = attachedBitmap
                    val uriStr = attachedUri?.toString()
                    inputPrompt = ""
                    attachedBitmap = null
                    attachedUri = null
                    viewModel.sendMessage(text, bmp, uriStr)
                },
                enabled = aiEnabled && !uiState.isLoading && (inputPrompt.isNotBlank() || attachedBitmap != null),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(NeonCyan)
                    .testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = CyberObsidian)
            }
        }
    }

    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            containerColor = CyberSurface
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Select Gemini AI Assistant (21 Modes)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                }
                items(AiMode.entries) { mode ->
                    val selected = mode == uiState.selectedMode
                    GlassCard(
                        onClick = {
                            viewModel.selectMode(mode)
                            showModeSheet = false
                        },
                        borderColor = if (selected) NeonCyan else CyberBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(mode.title, style = MaterialTheme.typography.titleMedium, color = if (selected) NeonCyan else TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CyberBadge(text = mode.category, color = ElectricPurple)
                                if (mode.supportsVision) {
                                    CyberBadge(text = "VISION", color = NeonCyan)
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = CyberSurface
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Conversations", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        TextButton(onClick = {
                            viewModel.startNewConversation()
                            showHistorySheet = false
                        }) {
                            Text("+ New Chat", color = NeonCyan)
                        }
                    }
                }
                if (sessions.isEmpty()) {
                    item {
                        Text("No saved conversations yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                } else {
                    items(sessions, key = { it.id }) { session ->
                        GlassCard(
                            onClick = {
                                viewModel.selectSession(session)
                                showHistorySheet = false
                            },
                            borderColor = if (session.id == uiState.activeSessionId) NeonCyan else CyberBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(session.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatShortTime(session.updatedAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                IconButton(onClick = { viewModel.deleteSession(session.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete conversation", tint = StatusError)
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
private fun ChatBubble(
    message: ChatMessageEntity,
    isLastModelMessage: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onSaveToCloud: (() -> Unit)? = null
) {
    val isUser = message.role == "user"
    GlassCard(
        borderColor = if (isUser) ElectricPurple.copy(alpha = 0.6f) else CyberBorder,
        containerColor = if (isUser) ElectricPurple.copy(alpha = 0.14f) else CyberSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberBadge(
                text = if (isUser) "YOU" else (message.modelUsed ?: "GEMINI"),
                color = if (isUser) ElectricPurple else NeonCyan
            )
            if (!isUser) {
                Row {
                    if (onSaveToCloud != null) {
                        IconButton(onClick = onSaveToCloud, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.CloudUpload, contentDescription = "Save response to cloud", tint = ElectricPurple, modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy response", tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }
                    if (isLastModelMessage) {
                        IconButton(onClick = onRegenerate, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Refresh, contentDescription = "Regenerate response", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (isUser) {
            Text(message.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        } else {
            FormattedMarkdownText(markdown = message.text)
        }
    }
}
