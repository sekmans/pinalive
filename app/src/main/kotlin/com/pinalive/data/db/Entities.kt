package com.pinalive.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Kullanıcının korumaya aldığı app. */
@Entity(tableName = "protected_app")
data class ProtectedAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val addedAt: Long,
    /** Son başarılı re-apply (readback healthy) zamanı — "N saattir korunuyor" için. */
    val lastHealthyAt: Long? = null,
    /** Koruma öncesi gözlenen bucket kodu (kanıt "önce/sonra" için). */
    val firstBucketCode: Int? = null,
    /** Watchdog bu app'i drift'ten kaç kez geri aldı (kanıt). */
    val timesReapplied: Int = 0,
)

/** Watchdog günlük kaydı — "ne zaman kontrol, ne bozulmuş, ne düzeltilmiş" (plan). */
@Entity(tableName = "watchdog_log")
data class WatchdogLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: String,
    val message: String,
)

/** Günlük olay tipleri (serbest string yerine sabit). */
object WatchdogEventType {
    const val SWEEP = "sweep"
    const val DRIFT_FIXED = "drift_fixed"
    const val ROM_OVERRIDE = "rom_override"
    const val SHIZUKU_LOST = "shizuku_lost"
    const val SHIZUKU_RESTORED = "shizuku_restored"
    const val REBOOT = "reboot"
}
