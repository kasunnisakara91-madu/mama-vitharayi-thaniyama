package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppConfigEntity
import com.example.data.local.UserEntity
import com.example.data.remote.CloudAiNote
import com.example.data.remote.SavedCloudCommand
import com.example.ui.auth.GoogleCloudAuthHelper
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AppContainer
import com.example.viewmodel.CloudCollectionState
import com.example.viewmodel.CloudSyncViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun CloudSyncScreen(
    container: AppContainer,
    localUser: UserEntity,
    appConfig: AppConfigEntity,
    onRunCommandInTerminal: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseUser by container.cloudSyncRepository
        .authStateFlow()
        .collectAsStateWithLifecycle(initialValue = container.firebaseAuth.currentUser)

    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (container.firebaseAuth.currentUser == null) {
            GoogleCloudAuthHelper.attemptAutoSignIn(context, container.firebaseAuth)
        }
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            CyberTopBar(title = "Firebase Cloud Sync", onBack = onBack)

            val activeUser = firebaseUser
            if (activeUser == null) {
                CloudSignInGate(
                    isLoading = authBusy,
                    errorMessage = authError,
                    onSignInClick = {
                        scope.launch {
                            authBusy = true
                            authError = null
                            val res = GoogleCloudAuthHelper.signInWithGoogle(context, container.firebaseAuth)
                            authBusy = false
                            res.onFailure { err ->
                                authError = err.localizedMessage ?: "Google Sign-In failed."
                            }
                        }
                    }
                )
            } else {
                key(activeUser.uid) {
                    val cloudViewModel: CloudSyncViewModel = viewModel(
                        key = "cloud_vm_${activeUser.uid}",
                        factory = CloudSyncViewModel.Factory(activeUser.uid, container.cloudSyncRepository)
                    )
                    CloudSyncDashboard(
                        firebaseUser = activeUser,
                        localUser = localUser,
                        appConfig = appConfig,
                        viewModel = cloudViewModel,
                        onRunCommandInTerminal = onRunCommandInTerminal,
                        onSignOut = {
                            scope.launch {
                                GoogleCloudAuthHelper.signOut(context, container.firebaseAuth)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudSignInGate(
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(
                borderColor = NeonCyan.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = "Cloud Sync",
                        tint = NeonCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("NINJA X MD Cloud Sync", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        CyberBadge(text = "FIRESTORE + GOOGLE SIGN-IN", color = ElectricPurple)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Connect your Google account to securely back up and sync Gemini AI notes, bookmarked bot commands, and assistant settings in Cloud Firestore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                GoogleSignInButton(
                    onClick = onSignInClick,
                    isLoading = isLoading
                )
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusError
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudSyncDashboard(
    firebaseUser: FirebaseUser,
    localUser: UserEntity,
    appConfig: AppConfigEntity,
    viewModel: CloudSyncViewModel,
    onRunCommandInTerminal: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.cloudProfile.collectAsStateWithLifecycle()
    val notesState by viewModel.cloudNotes.collectAsStateWithLifecycle()
    val commandsState by viewModel.savedCommands.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<CloudAiNote?>(null) }
    var showCmdDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profileState) {
        if (profileState is CloudCollectionState.Data && (profileState as CloudCollectionState.Data).items == null) {
            viewModel.syncProfile(
                firebaseUser = firebaseUser,
                botName = localUser.customBotName ?: appConfig.botName,
                commandPrefix = localUser.customPrefix ?: appConfig.commandPrefix,
                preferredModel = appConfig.defaultGeminiModel
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Account header card
        GlassCard(
            borderColor = NeonCyan.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CloudDone, contentDescription = "Connected", tint = StatusSuccess)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = firebaseUser.displayName ?: "Google Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = firebaseUser.email ?: firebaseUser.uid,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("cloud_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out of Google Cloud", tint = StatusError)
                }
            }

            if (profileState is CloudCollectionState.Data) {
                val prof = (profileState as CloudCollectionState.Data).items
                if (prof != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Synced Bot: ${prof.botName} • Prefix: ${prof.commandPrefix} • Model: ${prof.preferredModel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            NeonOutlinedButton(
                text = if (isBusy) "Syncing..." else "Sync Local Settings to Cloud",
                icon = Icons.Default.Sync,
                enabled = !isBusy,
                onClick = {
                    viewModel.syncProfile(
                        firebaseUser = firebaseUser,
                        botName = localUser.customBotName ?: appConfig.botName,
                        commandPrefix = localUser.customPrefix ?: appConfig.commandPrefix,
                        preferredModel = appConfig.defaultGeminiModel
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloud_sync_profile_button")
            )
        }

        banner?.let { info ->
            GlassCard(
                borderColor = if (info.isError) StatusError else StatusSuccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = info.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (info.isError) StatusError else StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::clearBanner) {
                        Text("Dismiss", color = TextSecondary)
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cloud Notes") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Saved Commands") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    NeonButton(
                        text = "New Cloud Note",
                        icon = Icons.Default.Add,
                        onClick = {
                            editingNote = null
                            showNoteDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_add_note_button")
                    )
                }
                when (val state = notesState) {
                    CloudCollectionState.Loading -> {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                CircularProgressIndicator(color = NeonCyan)
                            }
                        }
                    }
                    is CloudCollectionState.Error -> {
                        item {
                            GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                                Text(state.message, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is CloudCollectionState.Data -> {
                        if (state.items.isEmpty()) {
                            item {
                                CyberEmptyState(
                                    icon = Icons.Default.CloudSync,
                                    title = "No cloud notes yet",
                                    subtitle = "Create a note here or tap Save to Cloud on any Gemini AI response."
                                )
                            }
                        } else {
                            items(state.items, key = { it.id }) { note ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(note.content))
                                            }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy note", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                editingNote = note
                                                showNoteDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit note", tint = ElectricPurple, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { viewModel.deleteCloudNote(note.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = StatusError, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CyberBadge(text = note.modeId, color = ElectricPurple)
                                        CyberBadge(text = note.modelUsed, color = NeonCyan)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    NeonButton(
                        text = "Bookmark Command to Cloud",
                        icon = Icons.Default.Add,
                        onClick = { showCmdDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_add_command_button")
                    )
                }
                when (val state = commandsState) {
                    CloudCollectionState.Loading -> {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                CircularProgressIndicator(color = NeonCyan)
                            }
                        }
                    }
                    is CloudCollectionState.Error -> {
                        item {
                            GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                                Text(state.message, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is CloudCollectionState.Data -> {
                        if (state.items.isEmpty()) {
                            item {
                                CyberEmptyState(
                                    icon = Icons.Default.Terminal,
                                    title = "No saved commands yet",
                                    subtitle = "Bookmark frequent NINJA X MD commands for quick execution across devices."
                                )
                            }
                        } else {
                            items(state.items, key = { it.id }) { cmd ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cmd.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                text = cmd.commandText,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = NeonCyan
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            CyberBadge(text = cmd.category, color = ElectricPurple)
                                        }
                                        Row {
                                            IconButton(onClick = { onRunCommandInTerminal(cmd.commandText) }) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = "Run command", tint = StatusSuccess)
                                            }
                                            IconButton(onClick = { viewModel.deleteSavedCommand(cmd.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete saved command", tint = StatusError)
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
    }

    if (showNoteDialog) {
        CloudNoteEditorDialog(
            initialNote = editingNote,
            defaultModel = appConfig.defaultGeminiModel,
            onDismiss = { showNoteDialog = false },
            onSave = { title, content ->
                val target = editingNote
                if (target == null) {
                    viewModel.addCloudNote(title, content, "NOTE", appConfig.defaultGeminiModel)
                } else {
                    viewModel.updateCloudNote(target.id, title, content, target.modeId, target.modelUsed)
                }
                showNoteDialog = false
            }
        )
    }

    if (showCmdDialog) {
        CloudCommandEditorDialog(
            defaultPrefix = localUser.customPrefix ?: appConfig.commandPrefix,
            onDismiss = { showCmdDialog = false },
            onSave = { label, commandText, category ->
                viewModel.saveCommandBookmark(commandText, label, category)
                showCmdDialog = false
            }
        )
    }
}

@Composable
private fun CloudNoteEditorDialog(
    initialNote: CloudAiNote?,
    defaultModel: String,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String) -> Unit
) {
    var title by remember { mutableStateOf(initialNote?.title ?: "") }
    var content by remember { mutableStateOf(initialNote?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDeepNavy,
        title = {
            Text(
                text = if (initialNote == null) "New Cloud Note" else "Edit Cloud Note",
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    colors = cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Content ($defaultModel)") },
                    minLines = 3,
                    maxLines = 6,
                    colors = cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = content.isNotBlank(),
                onClick = { onSave(title.ifBlank { "NINJA Note" }, content) }
            ) {
                Text("Save", color = NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun CloudCommandEditorDialog(
    defaultPrefix: String,
    onDismiss: () -> Unit,
    onSave: (label: String, commandText: String, category: String) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var commandText by remember { mutableStateOf("${defaultPrefix}menu") }
    var category by remember { mutableStateOf("GENERAL") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberDeepNavy,
        title = { Text("Save Command to Cloud", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (e.g. Sinhala News Helper)") },
                    singleLine = true,
                    colors = cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    label = { Text("Command") },
                    singleLine = true,
                    colors = cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    colors = cyberTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = commandText.isNotBlank(),
                onClick = {
                    onSave(
                        label.ifBlank { commandText },
                        commandText,
                        category.ifBlank { "GENERAL" }
                    )
                }
            ) {
                Text("Save", color = NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
