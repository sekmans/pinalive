package com.pinalive.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProtectedAppDao {

    @Query("SELECT * FROM protected_app ORDER BY label COLLATE NOCASE")
    fun observeAll(): Flow<List<ProtectedAppEntity>>

    @Query("SELECT * FROM protected_app")
    suspend fun getAll(): List<ProtectedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: ProtectedAppEntity)

    @Query("SELECT * FROM protected_app WHERE packageName = :pkg")
    suspend fun getByPackage(pkg: String): ProtectedAppEntity?

    @Query("UPDATE protected_app SET lastHealthyAt = :ts WHERE packageName = :pkg")
    suspend fun markHealthy(pkg: String, ts: Long)

    @Query("UPDATE protected_app SET timesReapplied = timesReapplied + 1 WHERE packageName = :pkg")
    suspend fun incrementReapplied(pkg: String)

    @Query("DELETE FROM protected_app WHERE packageName = :pkg")
    suspend fun delete(pkg: String)

    @Query("SELECT COUNT(*) FROM protected_app")
    suspend fun count(): Int
}

@Dao
interface WatchdogLogDao {

    @Query("SELECT * FROM watchdog_log ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<WatchdogLogEntity>>

    @Insert
    suspend fun insert(entry: WatchdogLogEntity)

    /** Günlüğü sınırla (en eski kayıtları sil) — sınırsız büyümesin. */
    @Query("DELETE FROM watchdog_log WHERE id NOT IN (SELECT id FROM watchdog_log ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun trim(keep: Int = 500)
}
