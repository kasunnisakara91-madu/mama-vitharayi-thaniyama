package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

@Serializable
data class FirestoreProviderInfo(
    val providerId: String,
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: String? = null
)

@Serializable
data class FirestoreAuthInfo(
    val userId: String? = null,
    val email: String? = null,
    val emailVerified: Boolean? = null,
    val isAnonymous: Boolean? = null,
    val tenantId: String? = null,
    val providerInfo: List<FirestoreProviderInfo> = emptyList()
)

@Serializable
data class FirestoreErrorInfo(
    val error: String,
    val operationType: String,
    val path: String? = null,
    val authInfo: FirestoreAuthInfo
)

object FirestoreErrorHandler {
    private val json = Json { encodeDefaults = true }

    fun logAndFormatError(
        error: Throwable,
        operationType: OperationType,
        path: String?,
        auth: FirebaseAuth
    ): String {
        val user = auth.currentUser
        val errInfo = FirestoreErrorInfo(
            error = error.message ?: error.toString(),
            operationType = operationType.value,
            path = path,
            authInfo = FirestoreAuthInfo(
                userId = user?.uid,
                email = user?.email,
                emailVerified = user?.isEmailVerified,
                isAnonymous = user?.isAnonymous,
                tenantId = user?.tenantId,
                providerInfo = user?.providerData?.map { profile ->
                    FirestoreProviderInfo(
                        providerId = profile.providerId,
                        displayName = profile.displayName,
                        email = profile.email,
                        photoUrl = profile.photoUrl?.toString()
                    )
                } ?: emptyList()
            )
        )
        val jsonPayload = runCatching { json.encodeToString(errInfo) }
            .getOrDefault("{\"error\":\"${errInfo.error}\",\"operationType\":\"${errInfo.operationType}\"}")
        Log.e("FirestoreError", jsonPayload, error)
        return errInfo.error
    }
}
