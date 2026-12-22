package com.pinalive.core.watchdog

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.pinalive.PinAliveApp
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.core.notify.PinNotifications
import com.pinalive.data.ProtectedAppsRepository
import com.pinalive.data.db.PinAliveDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Birincil watchdog (plan katman 1): kalıcı foreground service, periyodik tick ile re-apply.
 * Ayrıca Shizuku durumunu izler; düşerse bildirim günceller.
 *
 * "Keeper'ı kim canlı tutar" ironisi: service başlarken app KENDİNİ de korur (self-protect).
 */
class WatchdogService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground(shizukuAlive = true, count = 0)
        startLoops()
        return START_STICKY
    }

    private fun startAsForeground(shizukuAlive: Boolean, count: Int) {
        PinNotifications.ensureChannels(this)
        val notification = PinNotifications.ongoing(this, count, shizukuAlive)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, PinNotifications.FGS_NOTIFICATION_ID, notification, type)
    }

    private fun startLoops() {
        val app = applicationContext as PinAliveApp
        val db = PinAliveDatabase.get(applicationContext)
        val repo = ProtectedAppsRepository(db.protectedAppDao(), db.watchdogLogDao())
        val sweeper = WatchdogSweeper(app.privilegedGateway, repo, System::currentTimeMillis)

        // Shizuku durumunu izle → bildirimi güncelle
        scope.launch {
            app.shizukuManager.isAvailable.collectLatest { alive ->
                val count = runCatching { repo.count() }.getOrDefault(0)
                startAsForeground(alive, count)
                if (!alive) {
                    PinNotifications.ensureChannels(this@WatchdogService)
                    getSystemService(android.app.NotificationManager::class.java)
                        .notify(PinNotifications.ALERT_NOTIFICATION_ID, PinNotifications.shizukuLost(this@WatchdogService))
                }
            }
        }

        // Periyodik tick (FGS içi; WorkManager'dan daha sık)
        scope.launch {
            // Önce kendini koru (self-keep-alive)
            runCatching { app.privilegedGateway.protect(applicationContext.packageName) }
            while (isActive) {
                runCatching { sweeper.sweep() }
                    .onFailure { Logger.e(LogTag.WATCHDOG, "tick hatası", it) }
                delay(TICK_INTERVAL_MS)
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TICK_INTERVAL_MS = 10 * 60 * 1000L // 10 dk

        fun start(context: Context) {
            val intent = Intent(context, WatchdogService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WatchdogService::class.java))
        }
    }
}
