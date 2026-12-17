package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.remote.CloudAiNote
import com.example.data.remote.CloudSyncRepository
import com.example.data.remote.SavedCloudCommand
import com.example.data.remote.UserCloudProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudCollectionState<out T> {
    data object Loading : CloudCollectionState<Nothing>
    data class Data<T>(val items: T) : CloudCollectionState<T>
    data class Error(val message: String, val code: FirebaseFirestoreException.Code? = null) : CloudCollectionState<Nothing>
}

data class CloudActionBanner(
    val message: String,
    val isError: Boolean = false
)

class CloudSyncViewModel(
    private val uid: String,
    private val repository: CloudSyncRepository
) : ViewModel() {

    private val _banner = MutableStateFlow<CloudActionBanner?>(null)
    val banner: StateFlow<CloudActionBanner?> = _banner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val cloudProfile: StateFlow<CloudCollectionState<UserCloudProfile?>> =
        repository.observeCloudProfile(uid)
            .map<UserCloudProfile?, CloudCollectionState<UserCloudProfile?>> { CloudCollectionState.Data(it) }
            .catch { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                val fsEx = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                emit(CloudCollectionState.Error(fsEx?.localizedMessage ?: err.localizedMessage ?: "Failed to load cloud profile.", fsEx?.code))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudCollectionState.Loading)

    val savedCommands: StateFlow<CloudCollectionState<List<SavedCloudCommand>>> =
        repository.observeSavedCommands(uid)
            .map<List<SavedCloudCommand>, CloudCollectionState<List<SavedCloudCommand>>> { CloudCollectionState.Data(it) }
            .catch { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                val fsEx = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                emit(CloudCollectionState.Error(fsEx?.localizedMessage ?: err.localizedMessage ?: "Failed to load saved commands.", fsEx?.code))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudCollectionState.Loading)

    val cloudNotes: StateFlow<CloudCollectionState<List<CloudAiNote>>> =
        repository.observeCloudNotes(uid)
            .map<List<CloudAiNote>, CloudCollectionState<List<CloudAiNote>>> { CloudCollectionState.Data(it) }
            .catch { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                val fsEx = generateSequence(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                emit(CloudCollectionState.Error(fsEx?.localizedMessage ?: err.localizedMessage ?: "Failed to load cloud notes.", fsEx?.code))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudCollectionState.Loading)

    fun syncProfile(
        firebaseUser: FirebaseUser,
        botName: String,
        commandPrefix: String,
        preferredModel: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.upsertCloudProfile(
                displayName = firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "NINJA User",
                email = firebaseUser.email ?: "",
                botName = botName,
                commandPrefix = commandPrefix,
                preferredModel = preferredModel
            )
            _isBusy.value = false
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Cloud profile synced to Firestore.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Profile sync failed.", isError = true) }
            )
        }
    }

    fun addCloudNote(title: String, content: String, modeId: String, modelUsed: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveCloudNote(title, content, modeId, modelUsed)
            _isBusy.value = false
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Saved note to Firestore cloud.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Failed to save cloud note.", isError = true) }
            )
        }
    }

    fun updateCloudNote(noteId: String, title: String, content: String, modeId: String, modelUsed: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCloudNote(noteId, title, content, modeId, modelUsed)
            _isBusy.value = false
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Updated cloud note.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Failed to update cloud note.", isError = true) }
            )
        }
    }

    fun deleteCloudNote(noteId: String) {
        viewModelScope.launch {
            val res = repository.deleteCloudNote(noteId)
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Deleted cloud note.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Delete failed.", isError = true) }
            )
        }
    }

    fun saveCommandBookmark(commandText: String, label: String, category: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveCommandBookmark(commandText, label, category)
            _isBusy.value = false
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Command synced to Firestore.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Failed to save command.", isError = true) }
            )
        }
    }

    fun deleteSavedCommand(commandId: String) {
        viewModelScope.launch {
            val res = repository.deleteSavedCommand(commandId)
            _banner.value = res.fold(
                onSuccess = { CloudActionBanner("Removed cloud command bookmark.") },
                onFailure = { err -> CloudActionBanner(err.localizedMessage ?: "Delete failed.", isError = true) }
            )
        }
    }

    fun clearBanner() {
        _banner.value = null
    }

    class Factory(
        private val uid: String,
        private val repository: CloudSyncRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CloudSyncViewModel(uid, repository) as T
        }
    }
}
