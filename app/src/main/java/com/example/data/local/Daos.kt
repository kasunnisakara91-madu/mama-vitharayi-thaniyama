package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findByUsernameOrEmail(identifier: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("UPDATE users SET isBlocked = :blocked WHERE id = :userId")
    suspend fun setBlocked(userId: Long, blocked: Boolean)

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun setRole(userId: Long, role: String)

    @Query("UPDATE users SET allowedCategories = :categories WHERE id = :userId")
    suspend fun setAllowedCategories(userId: Long, categories: String)

    @Query("UPDATE users SET lastLoginAt = :timestamp WHERE id = :userId")
    suspend fun updateLastLogin(userId: Long, timestamp: Long)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeSessions(userId: Long): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getMessages(sessionId: Long): List<ChatMessageEntity>

    @Insert
    suspend fun insertSession(session: ChatSessionEntity): Long

    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE id = :sessionId")
    suspend fun updateSessionMeta(sessionId: Long, title: String, updatedAt: Long)

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: Long)

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)
}

@Dao
interface CommandHistoryDao {
    @Query("SELECT * FROM command_history WHERE userId = :userId ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(userId: Long): Flow<List<CommandHistoryEntity>>

    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT 100")
    fun observeAllHistory(): Flow<List<CommandHistoryEntity>>

    @Insert
    suspend fun insert(entry: CommandHistoryEntity): Long

    @Query("DELETE FROM command_history WHERE userId = :userId")
    suspend fun clearForUser(userId: Long)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download_history WHERE userId = :userId ORDER BY timestamp DESC")
    fun observeDownloads(userId: Long): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM download_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadItemEntity?

    @Insert
    suspend fun insert(item: DownloadItemEntity): Long

    @Query("UPDATE download_history SET status = :status, progress = :progress, downloadedBytes = :downloaded, totalBytes = :total, localFilePath = :path, errorMessage = :error WHERE id = :id")
    suspend fun updateProgress(
        id: Long,
        status: String,
        progress: Int,
        downloaded: Long,
        total: Long,
        path: String?,
        error: String?
    )

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM app_announcements WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActiveAnnouncements(): Flow<List<AppAnnouncementEntity>>

    @Query("SELECT * FROM app_announcements ORDER BY createdAt DESC")
    fun observeAllAnnouncements(): Flow<List<AppAnnouncementEntity>>

    @Insert
    suspend fun insert(announcement: AppAnnouncementEntity): Long

    @Query("UPDATE app_announcements SET isActive = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM app_announcements WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)
}

@Dao
interface UsageStatDao {
    @Query("SELECT * FROM usage_statistics ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentStats(): Flow<List<UsageStatEntity>>

    @Query("SELECT COUNT(*) FROM usage_statistics")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM usage_statistics WHERE featureType IN ('AI_CHAT', 'AI_VISION')")
    fun observeAiCallCount(): Flow<Int>

    @Insert
    suspend fun insert(stat: UsageStatEntity): Long
}
