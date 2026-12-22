package com.pinalive.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProtectedAppEntity::class, WatchdogLogEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PinAliveDatabase : RoomDatabase() {
    abstract fun protectedAppDao(): ProtectedAppDao
    abstract fun watchdogLogDao(): WatchdogLogDao

    companion object {
        @Volatile
        private var instance: PinAliveDatabase? = null

        fun get(context: Context): PinAliveDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PinAliveDatabase::class.java,
                    "pinalive.db",
                ).build().also { instance = it }
            }
    }
}
