package com.pinalive

import android.app.Application
import android.content.Context
import android.os.Build
import com.pinalive.core.log.CrashReportingTree
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.core.PrivilegedGatewayImpl
import com.pinalive.core.adb.EmbeddedAdbManager
import com.pinalive.core.command.EmbeddedAdbShellExecutor
import com.pinalive.core.shizuku.ShizukuManager
import com.pinalive.domain.gateway.PrivilegedGateway
import kotlinx.coroutines.flow.Flow
import org.lsposed.hiddenapibypass.HiddenApiBypass
import timber.log.Timber

/**
 * Uygulama girişi. Loglama gün-1 kurulur (plan şartı):
 *  - debug build → logcat (DebugTree)
 *  - release build → crash backend'e forward (CrashReportingTree; PII yok)
 *
 * Basit servis-locator (P1): tam DI (Hilt) P4'te değerlendirilir.
 */
class PinAliveApp : Application() {

    lateinit var shizukuManager: ShizukuManager
        private set

    /** Embedded ADB (birincil mekanizma — ikinci app indirtme yok, MIUI Mi-hesabı bariyeri yok). */
    val embeddedAdb: EmbeddedAdbManager by lazy { EmbeddedAdbManager.get(this) }

    /** Ayrıcalıklı kanal — şu an embedded-ADB. UI bunu kullanır (Shizuku/embedded soyutlanır). */
    val privilegedGateway: PrivilegedGateway by lazy {
        PrivilegedGatewayImpl(
            shell = EmbeddedAdbShellExecutor(embeddedAdb),
            isAvailable = embeddedAdb.isAvailable,
            permissionCheck = { embeddedAdb.connected() },
        )
    }

    /** Ayrıcalıklı kanalın canlı olup olmadığı (UI göstergeleri için). */
    val privilegedAvailable: Flow<Boolean> get() = embeddedAdb.isAvailable

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // libadb-android same-device pairing Conscrypt.exportKeyingMaterial (hidden) ister (Android 9+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("L")
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashReportingTree())
        }
        Logger.i(LogTag.APP, "pinalive başladı · kanal=${BuildConfig.LICENSE_CHANNEL} · v${BuildConfig.VERSION_NAME}")

        shizukuManager = ShizukuManager(this).also { it.init() }
    }
}
