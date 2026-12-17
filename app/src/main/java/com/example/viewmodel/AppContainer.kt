package com.example.viewmodel

import android.content.Context
import com.example.R
import com.example.commands.CommandExecutor
import com.example.data.ai.GeminiAiService
import com.example.data.local.NinjaDatabase
import com.example.data.preferences.SessionPreferences
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.AuthRepository
import com.example.tools.DownloadAndUpdateRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: NinjaDatabase by lazy { NinjaDatabase.getInstance(appContext) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(appContext) }

    val firebaseAuth: FirebaseAuth by lazy { Firebase.auth }
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    val cloudSyncRepository: CloudSyncRepository by lazy {
        CloudSyncRepository(
            firestore = firestore,
            auth = firebaseAuth
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            userDao = database.userDao(),
            appConfigDao = database.appConfigDao(),
            announcementDao = database.announcementDao(),
            sessionPrefs = sessionPreferences
        )
    }

    val geminiAiService: GeminiAiService by lazy { GeminiAiService() }

    val commandExecutor: CommandExecutor by lazy {
        CommandExecutor(
            geminiService = geminiAiService,
            appConfigDao = database.appConfigDao(),
            commandHistoryDao = database.commandHistoryDao(),
            usageStatDao = database.usageStatDao()
        )
    }

    val downloadAndUpdateRepository: DownloadAndUpdateRepository by lazy {
        DownloadAndUpdateRepository(
            context = appContext,
            downloadDao = database.downloadDao(),
            usageStatDao = database.usageStatDao()
        )
    }
}
