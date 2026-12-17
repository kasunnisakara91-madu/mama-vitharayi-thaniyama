package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        CommandHistoryEntity::class,
        DownloadItemEntity::class,
        AppAnnouncementEntity::class,
        AppConfigEntity::class,
        UsageStatEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NinjaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun commandHistoryDao(): CommandHistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun usageStatDao(): UsageStatDao

    companion object {
        @Volatile
        private var INSTANCE: NinjaDatabase? = null

        fun getInstance(context: Context): NinjaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NinjaDatabase::class.java,
                    "ninja_x_md.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
