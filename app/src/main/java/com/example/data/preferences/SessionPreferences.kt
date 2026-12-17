package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "ninja_session_prefs")

data class SessionState(
    val userId: Long? = null,
    val rememberMe: Boolean = true,
    val sessionToken: String? = null,
    val failedLoginCount: Int = 0,
    val lockedUntilMs: Long = 0L
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = longPreferencesKey("user_id")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val FAILED_LOGIN_COUNT = longPreferencesKey("failed_login_count")
        val LOCKED_UNTIL_MS = longPreferencesKey("locked_until_ms")
    }

    val sessionFlow: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        SessionState(
            userId = prefs[Keys.USER_ID],
            rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
            sessionToken = prefs[Keys.SESSION_TOKEN],
            failedLoginCount = (prefs[Keys.FAILED_LOGIN_COUNT] ?: 0L).toInt(),
            lockedUntilMs = prefs[Keys.LOCKED_UNTIL_MS] ?: 0L
        )
    }

    suspend fun getCurrentSession(): SessionState = sessionFlow.first()

    suspend fun saveSession(userId: Long, rememberMe: Boolean, token: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.REMEMBER_ME] = rememberMe
            prefs[Keys.SESSION_TOKEN] = token
            prefs[Keys.FAILED_LOGIN_COUNT] = 0L
            prefs[Keys.LOCKED_UNTIL_MS] = 0L
        }
    }

    suspend fun recordFailedLoginAttempt(count: Int, lockedUntilMs: Long) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.FAILED_LOGIN_COUNT] = count.toLong()
            prefs[Keys.LOCKED_UNTIL_MS] = lockedUntilMs
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.SESSION_TOKEN)
        }
    }
}
