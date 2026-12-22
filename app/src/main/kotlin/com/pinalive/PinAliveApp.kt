package com.pinalive

import android.app.Application
import com.pinalive.core.log.CrashReportingTree
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.core.shizuku.ShizukuManager
import com.pinalive.core.shizuku.ShizukuPrivilegedGateway
import com.pinalive.domain.gateway.PrivilegedGateway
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

    val privilegedGateway: PrivilegedGateway by lazy { ShizukuPrivilegedGateway(shizukuManager) }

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
