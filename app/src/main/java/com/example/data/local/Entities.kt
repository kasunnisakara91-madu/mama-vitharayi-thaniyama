package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val email: String? = null,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "USER", // "USER" or "ADMIN"
    val isBlocked: Boolean = false,
    val allowedCategories: String = "CORE,AI,MUSIC,VIDEO,MEDIA,TOOLS",
    val customBotName: String? = null,
    val customPrefix: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val modeId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["sessionId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val role: String, // "user" or "model"
    val text: String,
    val imageUri: String? = null,
    val modelUsed: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "command_history",
    indices = [Index(value = ["userId"])]
)
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val commandInput: String,
    val commandName: String,
    val category: String,
    val outputText: String,
    val success: Boolean,
    val executionTimeMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "download_history",
    indices = [Index(value = ["userId"])]
)
data class DownloadItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val title: String,
    val sourceUrl: String,
    val localFilePath: String? = null,
    val mimeType: String = "application/octet-stream",
    val category: String = "FILE", // "AUDIO", "VIDEO", "APK", "IMAGE", "PDF", "FILE"
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val progress: Int = 0,
    val status: String = "PENDING", // "PENDING", "DOWNLOADING", "COMPLETED", "FAILED"
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_announcements")
data class AppAnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val severity: String = "INFO", // "INFO", "UPDATE", "ALERT"
    val isActive: Boolean = true,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val botName: String = "NINJA X MD",
    val commandPrefix: String = ".",
    val ownerName: String = "NINJA X MD Core",
    val logoTag: String = "NX-CYBER-01",
    val favoriteEmojis: String = "⚡,🥷,🔮,🚀,🎵,📁",
    val defaultGeminiModel: String = "gemini-4-hydrogen",
    val fallbackGeminiModel: String = "gemini-3.5-flash-lite",
    val aiEnabled: Boolean = true,
    val commandsEnabled: Boolean = true,
    val mediaToolsEnabled: Boolean = true,
    val githubRepo: String = "ninja-x-md/ninja-x-md-android",
    val latestVersion: String = "v1.0.0",
    val minRequiredVersion: String = "v1.0.0",
    val forceUpdate: Boolean = false,
    val releaseNotes: String = "Initial independent NINJA X MD Android release with Gemini AI, Command Center, Media & File Toolkit, and Admin Console.",
    val backendBaseUrl: String = "",
    val emailRecoveryConfigured: Boolean = false
)

@Entity(tableName = "usage_statistics")
data class UsageStatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val featureType: String, // "AI_CHAT", "AI_VISION", "COMMAND", "MUSIC", "VIDEO", "IMAGE_TOOL", "QR_TOOL", "DOWNLOAD"
    val modelOrDetail: String,
    val success: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)
