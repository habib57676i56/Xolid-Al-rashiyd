package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [OfflineLectureEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KhutabDatabase : RoomDatabase() {
    abstract fun offlineDao(): OfflineDao

    companion object {
        @Volatile
        private var INSTANCE: KhutabDatabase? = null

        fun getInstance(context: Context): KhutabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KhutabDatabase::class.java,
                    "khutab_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
