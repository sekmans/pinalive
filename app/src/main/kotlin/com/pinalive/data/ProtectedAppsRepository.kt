package com.pinalive.data

import com.pinalive.core.watchdog.SweepStore
import com.pinalive.data.db.ProtectedAppDao
import com.pinalive.data.db.ProtectedAppEntity
import com.pinalive.data.db.WatchdogEventType
import com.pinalive.data.db.WatchdogLogDao
import com.pinalive.data.db.WatchdogLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Korunan app'ler + watchdog günlüğü için veri erişimi. [SweepStore]'u implement eder.
 * Zaman damgaları dışarıdan verilir (test edilebilirlik + plan: Date.now kaçın).
 */
class ProtectedAppsRepository(
    private val protectedAppDao: ProtectedAppDao,
    private val logDao: WatchdogLogDao,
) : SweepStore {

    fun observeProtected(): Flow<List<ProtectedAppEntity>> = protectedAppDao.observeAll()

    fun observeLog(limit: Int = 100): Flow<List<WatchdogLogEntity>> = logDao.observeRecent(limit)

    suspend fun protectedApps(): List<ProtectedAppEntity> = protectedAppDao.getAll()

    override suspend fun protectedPackages(): List<String> =
        protectedAppDao.getAll().map { it.packageName }

    suspend fun add(packageName: String, label: String, now: Long, firstBucketCode: Int? = null) {
        protectedAppDao.upsert(
            ProtectedAppEntity(packageName, label, addedAt = now, firstBucketCode = firstBucketCode),
        )
    }

    suspend fun getByPackage(packageName: String): ProtectedAppEntity? =
        protectedAppDao.getByPackage(packageName)

    suspend fun remove(packageName: String) = protectedAppDao.delete(packageName)

    override suspend fun markHealthy(packageName: String, now: Long) =
        protectedAppDao.markHealthy(packageName, now)

    suspend fun count(): Int = protectedAppDao.count()

    suspend fun log(type: String, message: String, now: Long) {
        // Aynı olay art arda tekrar yazılmasın (gürültü önleme)
        val recent = logDao.observeRecent(1).first().firstOrNull()
        if (recent?.type == type && recent.message == message) return
        logDao.insert(WatchdogLogEntity(timestamp = now, type = type, message = message))
        logDao.trim()
    }

    // ---- SweepStore günlük kısayolları ----

    override suspend fun logSweep(fixedCount: Int, now: Long) =
        log(WatchdogEventType.SWEEP, "denetim: $fixedCount app düzeltildi", now)

    override suspend fun logDriftFixed(packageName: String, now: Long) {
        protectedAppDao.incrementReapplied(packageName) // kanıt sayacı
        log(WatchdogEventType.DRIFT_FIXED, "$packageName takılmıştı, düzeltildi", now)
    }

    override suspend fun logRomOverride(packageName: String, actual: String, now: Long) =
        log(WatchdogEventType.ROM_OVERRIDE, "$packageName cihaz sınırı: $actual", now)

    override suspend fun logShizukuLost(now: Long) =
        log(WatchdogEventType.SHIZUKU_LOST, "bağlantı durdu (reboot/wifi) — yeniden başlat", now)
}
