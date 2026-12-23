package com.pinalive.core.watchdog

import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.CommandResult

/**
 * Watchdog'un çekirdek mantığı (saf, test edilebilir). Worker bunu ince sarar.
 *
 * Her denetimde korunan app'lerin bucket'ı okunur; drift etmişse (RARE'a düşmüş)
 * yeniden pinlenir. Shizuku yoksa (reboot/wifi) hiçbir komut DENENMEZ — sessiz no-op +
 * günlük (plan: Shizuku-dead gate).
 */
class WatchdogSweeper(
    private val gateway: PrivilegedGateway,
    private val store: SweepStore,
    private val now: () -> Long,
) {
    suspend fun sweep(): SweepResult {
        if (!gateway.hasPermission()) {
            // Bağlantı durumu zaten üst bildirim + ana ekranda gösteriliyor; günlüğe spam yazma
            Logger.w(LogTag.WATCHDOG, "sweep atlandı: bağlantı yok")
            return SweepResult.ShizukuUnavailable
        }

        val apps = store.protectedPackages()
        var fixed = 0
        var overrides = 0

        for (pkg in apps) {
            val bucket = gateway.readStandbyBucket(pkg)
            if (bucket.isHealthy) {
                store.markHealthy(pkg, now())
                continue
            }
            // Drift: RARE'a düşmüş → yeniden pinle
            Logger.i(LogTag.WATCHDOG, "drift: $pkg → ${bucket.name}, yeniden pinleniyor")
            when (val result = gateway.protect(pkg)) {
                is CommandResult.Applied -> {
                    fixed++
                    store.markHealthy(pkg, now())
                    store.logDriftFixed(pkg, now())
                }
                is CommandResult.RomOverrode -> {
                    overrides++
                    store.logRomOverride(pkg, result.actual, now())
                }
                is CommandResult.Failed -> {
                    Logger.w(LogTag.WATCHDOG, "re-pin başarısız: $pkg (${result.reason})")
                }
            }
        }

        // Günlüğe yalnızca ANLAMLI olay: bir şey düzeltildiyse (0 düzeltme = gürültü, yazma).
        // Drift düzeltmeleri zaten tek tek logDriftFixed ile kaydedildi.
        Logger.i(LogTag.WATCHDOG, "sweep bitti: ${apps.size} kontrol, $fixed düzeltildi, $overrides cihaz-sınırı")
        return SweepResult.Done(checked = apps.size, fixed = fixed, overrides = overrides)
    }
}

sealed interface SweepResult {
    data class Done(val checked: Int, val fixed: Int, val overrides: Int) : SweepResult
    data object ShizukuUnavailable : SweepResult
}

/** Watchdog'un ihtiyaç duyduğu dar veri portu (ProtectedAppsRepository implement eder). */
interface SweepStore {
    suspend fun protectedPackages(): List<String>
    suspend fun markHealthy(packageName: String, now: Long)
    suspend fun logSweep(fixedCount: Int, now: Long)
    suspend fun logDriftFixed(packageName: String, now: Long)
    suspend fun logRomOverride(packageName: String, actual: String, now: Long)
    suspend fun logShizukuLost(now: Long)
}
