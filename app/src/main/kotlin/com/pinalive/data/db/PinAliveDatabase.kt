package com.pinalive.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProtectedAppEntity::class, WatchdogLogEntity::class],
    version = 2,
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
                )
                    // Dev aşaması: şema değişince sıfırla (kullanıcı verisi kritik değil, yeniden korunur)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build().also { instance = it }
            }
    }
}
