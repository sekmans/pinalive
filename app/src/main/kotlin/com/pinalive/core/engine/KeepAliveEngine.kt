package com.pinalive.core.engine

import com.pinalive.core.command.CommandRunner
import com.pinalive.core.command.ShellExecutor
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket

/**
 * Korumayı uygulayan motor. Komut seti **idempotent** — watchdog defalarca çağırabilir.
 *
 * Plan persist-vs-drift gerçeği:
 *  - deviceidle whitelist + appops → PERSİST eder
 *  - standby bucket → DRIFT eder, bu yüzden her re-apply'da yeniden pinlenir (asıl sonuç bu)
 *  - MIUI op (10008 autostart) → runtime-probe, readback tutmazsa sessizce geçilir (hardcode yok)
 *  - phantom-process limiti → Phenotype sync kapatılarak global uygulanır (blocker #4)
 */
class KeepAliveEngine(
    private val runner: CommandRunner,
    private val shell: ShellExecutor,
) {

    /**
     * Bir app'i koru (veya korumayı tazele). Döndürülen [CommandResult] bucket sonucudur
     * (asıl kullanıcı-görünür durum); whitelist/appops yan etkileri loglanır.
     */
    suspend fun protect(packageName: String): CommandResult {
        Logger.i(LogTag.ENGINE, "protect başladı: $packageName")

        // 1) Doze whitelist (persist eden en dayanıklı kaldıraç)
        runner.runRaw("dumpsys deviceidle whitelist +$packageName")

        // 2) Arka plan appops (persist)
        runner.runRaw("cmd appops set $packageName RUN_ANY_IN_BACKGROUND allow")
        runner.runRaw("cmd appops set $packageName RUN_IN_BACKGROUND allow")
        runner.runRaw("cmd appops set $packageName AUTO_REVOKE_PERMISSIONS_IF_UNUSED ignore")

        // 3) Durdurulmuşsa aç
        runner.runRaw("cmd package unstop --user 0 $packageName")

        // 4) HyperOS phantom-process killer (global, Phenotype sync kapatılarak kalıcı)
        applyPhantomProcessGuard()

        // 5) MIUI autostart op (readback-probe, doğrulanamazsa geç)
        probeMiuiOp(packageName, MIUI_OP_AUTOSTART)

        // 6) Standby bucket active (DRIFT eder → asıl sonuç, verified)
        val bucketResult = runner.applyBucketVerified(packageName, StandbyBucket.ACTIVE)

        val whitelisted = runner.isWhitelisted(packageName)
        Logger.i(LogTag.ENGINE, "protect bitti: $packageName · whitelist=$whitelisted · sonuç=$bucketResult")
        return bucketResult
    }

    /** Korumayı kaldır / orijinal duruma döndür (plan blocker #5: rollback). */
    suspend fun unprotect(packageName: String): CommandResult {
        Logger.i(LogTag.ENGINE, "unprotect: $packageName")
        runner.runRaw("dumpsys deviceidle whitelist -$packageName")
        runner.runRaw("cmd appops set $packageName RUN_ANY_IN_BACKGROUND default")
        runner.runRaw("cmd appops set $packageName RUN_IN_BACKGROUND default")
        // Bucket'ı sisteme bırak (rare) — artık pinlenmez
        return runner.applyBucketVerified(packageName, StandbyBucket.RARE)
            .let { if (it is CommandResult.RomOverrode) CommandResult.Applied(it.actual) else it }
    }

    /** `cmd device_config` ile phantom-process limitini kaldır; Phenotype geri-sync'i engelle. */
    private suspend fun applyPhantomProcessGuard() {
        // Önce sync'i kapat — yoksa GMS Phenotype değeri geri alır (blocker #4)
        runner.runRaw("cmd device_config set_sync_disabled_for_tests persistent")
        runner.runRaw("cmd device_config put activity_manager max_phantom_processes 2147483647")
        runner.runRaw("settings put global settings_enable_monitor_phantom_procs false")
    }

    /**
     * MIUI sayısal op'u uygula ve readback ile doğrula. Op tablosu reverse-engineered +
     * sürümle kayar (plan): tutmazsa sessizce geç, kör gönderme.
     */
    private suspend fun probeMiuiOp(packageName: String, op: String) {
        runner.runRaw("appops set $packageName $op allow")
        val check = shell.run("cmd appops get $packageName $op")
        if (check.available && check.text.contains("allow", ignoreCase = true)) {
            Logger.d(LogTag.ENGINE, "MIUI op $op tuttu: $packageName")
        } else {
            Logger.d(LogTag.ENGINE, "MIUI op $op desteklenmiyor/tutmadı: $packageName (geçildi)")
        }
    }

    companion object {
        /** MIUI autostart — tek primary-source-doğrulanmış op (plan: 10020/10021 doğrulanamadı). */
        const val MIUI_OP_AUTOSTART = "10008"
    }
}
