package com.pinalive.core.system

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.PowerManager

data class InstalledApp(
    val packageName: String,
    val label: String,
    /** Pil optimizasyonundan muaf mı (Doze whitelist). false = kısıtlanmaya açık (risk). */
    val batteryExempt: Boolean,
)

/**
 * Kurulu kullanıcı app'leri + risk durumu. **Shizuku GEREKTİRMEZ** —
 * teşhis "aha anı" için (plan): pil-optimize edilen app'ler kısıtlanmaya açıktır.
 * (Tam bucket değeri Shizuku ister; bu salt-okunur ön-teşhis.)
 */
class AppInventory(private val context: Context) {

    private val pm: PackageManager get() = context.packageManager
    private val power: PowerManager get() = context.getSystemService(PowerManager::class.java)

    @Suppress("DEPRECATION") // int-flags imzası minSdk 26 uyumlu; Flags-imzası API 33+
    fun installedUserApps(): List<InstalledApp> {
        val own = context.packageName
        return pm.getInstalledApplications(0)
            .asSequence()
            .filter { it.isUserApp() && it.packageName != own && it.packageName != "$own.debug" }
            .map { info ->
                InstalledApp(
                    packageName = info.packageName,
                    label = pm.getApplicationLabel(info).toString(),
                    batteryExempt = runCatching {
                        power.isIgnoringBatteryOptimizations(info.packageName)
                    }.getOrDefault(false),
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    /** Risk altında (pil-optimize edilen) app sayısı — teşhis özeti. */
    fun atRiskCount(apps: List<InstalledApp> = installedUserApps()): Int =
        apps.count { !it.batteryExempt }

    private fun ApplicationInfo.isUserApp(): Boolean =
        (flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
            (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
}
