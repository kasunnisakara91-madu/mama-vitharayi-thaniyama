package com.example.data.remote

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CloudSyncRepository(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        trySend(auth.currentUser)
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In is required for Cloud Sync.")

    fun observeCloudProfile(uid: String): Flow<UserCloudProfile?> = callbackFlow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            close(IllegalStateException("Not authenticated for profile observation."))
            return@callbackFlow
        }
        val docRef = firestore.collection("users").document(uid)
        val registration = docRef.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.logAndFormatError(error, OperationType.GET, "users/$uid", auth)
                close(error)
                return@addSnapshotListener
            }
            val profile = snapshot?.takeIf { it.exists() }?.toObject(UserCloudProfile::class.java, est)
            trySend(profile)
        }
        awaitClose { registration.remove() }
    }

    fun observeSavedCommands(uid: String): Flow<List<SavedCloudCommand>> = callbackFlow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            close(IllegalStateException("Not authenticated for saved commands observation."))
            return@callbackFlow
        }
        val query = firestore.collection("users").document(uid)
            .collection("saved_commands")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(100)
        val registration = query.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.logAndFormatError(error, OperationType.LIST, "users/$uid/saved_commands", auth)
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(SavedCloudCommand::class.java, est)
            } ?: emptyList()
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    fun observeCloudNotes(uid: String): Flow<List<CloudAiNote>> = callbackFlow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            close(IllegalStateException("Not authenticated for cloud notes observation."))
            return@callbackFlow
        }
        val query = firestore.collection("users").document(uid)
            .collection("cloud_notes")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(100)
        val registration = query.addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.logAndFormatError(error, OperationType.LIST, "users/$uid/cloud_notes", auth)
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(CloudAiNote::class.java, est)
            } ?: emptyList()
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    suspend fun upsertCloudProfile(
        displayName: String,
        email: String,
        botName: String,
        commandPrefix: String,
        preferredModel: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        val cleanName = displayName.trim().ifBlank { "NINJA User" }.take(100)
        val cleanEmail = email.trim().take(200)
        val cleanBot = botName.trim().ifBlank { "NINJA X MD" }.take(60)
        val cleanPrefix = commandPrefix.trim().ifBlank { "." }.take(4)
        val cleanModel = preferredModel.trim().ifBlank { "gemini-3.8-flash" }.take(80)

        return try {
            val docRef = firestore.collection("users").document(uid)
            val existing = docRef.get().awaitTask()
            if (existing.exists()) {
                val updates = hashMapOf<String, Any>(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "botName" to cleanBot,
                    "commandPrefix" to cleanPrefix,
                    "preferredModel" to cleanModel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).awaitTask()
            } else {
                val payload = hashMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "botName" to cleanBot,
                    "commandPrefix" to cleanPrefix,
                    "preferredModel" to cleanModel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitTask()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.WRITE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun saveCommandBookmark(
        commandText: String,
        label: String,
        category: String
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanCommand = commandText.trim().take(500)
        val cleanLabel = label.trim().ifBlank { cleanCommand }.take(120)
        val cleanCategory = category.trim().ifBlank { "GENERAL" }.take(40)
        if (cleanCommand.isEmpty()) {
            return Result.failure(IllegalArgumentException("Command text cannot be empty."))
        }
        val docRef = firestore.collection("users").document(uid).collection("saved_commands").document()
        val path = "users/$uid/saved_commands/${docRef.id}"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "commandText" to cleanCommand,
                "label" to cleanLabel,
                "category" to cleanCategory,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitTask()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedCommand(commandId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (commandId.isBlank()) {
            return Result.failure(IllegalArgumentException("Command ID is required."))
        }
        val path = "users/$uid/saved_commands/$commandId"
        return try {
            firestore.collection("users").document(uid)
                .collection("saved_commands").document(commandId)
                .delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun saveCloudNote(
        title: String,
        content: String,
        modeId: String,
        modelUsed: String
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanTitle = title.trim().ifBlank { "NINJA AI Note" }.take(160)
        val cleanContent = content.trim().take(20000)
        val cleanMode = modeId.trim().ifBlank { "CHAT" }.take(60)
        val cleanModel = modelUsed.trim().ifBlank { "gemini-3.8-flash" }.take(80)
        if (cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Note content cannot be empty."))
        }
        val docRef = firestore.collection("users").document(uid).collection("cloud_notes").document()
        val path = "users/$uid/cloud_notes/${docRef.id}"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "modeId" to cleanMode,
                "modelUsed" to cleanModel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitTask()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.CREATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun updateCloudNote(
        noteId: String,
        title: String,
        content: String,
        modeId: String,
        modelUsed: String
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (noteId.isBlank()) {
            return Result.failure(IllegalArgumentException("Note ID is required."))
        }
        val cleanTitle = title.trim().ifBlank { "NINJA AI Note" }.take(160)
        val cleanContent = content.trim().take(20000)
        val cleanMode = modeId.trim().ifBlank { "CHAT" }.take(60)
        val cleanModel = modelUsed.trim().ifBlank { "gemini-3.8-flash" }.take(80)
        if (cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("Note content cannot be empty."))
        }
        val path = "users/$uid/cloud_notes/$noteId"
        return try {
            val updates = hashMapOf<String, Any>(
                "title" to cleanTitle,
                "content" to cleanContent,
                "modeId" to cleanMode,
                "modelUsed" to cleanModel,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(uid)
                .collection("cloud_notes").document(noteId)
                .update(updates).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudNote(noteId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (noteId.isBlank()) {
            return Result.failure(IllegalArgumentException("Note ID is required."))
        }
        val path = "users/$uid/cloud_notes/$noteId"
        return try {
            firestore.collection("users").document(uid)
                .collection("cloud_notes").document(noteId)
                .delete().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndFormatError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }
}

internal suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isCanceled) {
            cont.cancel()
        } else {
            val ex = task.exception
            if (ex != null) {
                cont.resumeWithException(ex)
            } else {
                cont.resume(task.result)
            }
        }
    }
}
