package com.pinalive.core.watchdog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pinalive.PinAliveApp
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.core.notify.PinNotifications

/**
 * BOOT_COMPLETED + MY_PACKAGE_REPLACED → watchdog'u yeniden ayağa kaldır.
 *
 * Kritik (plan): non-root Shizuku reboot'ta ÖLÜR. Burada hemen re-apply denenmez;
 * Shizuku yoksa kullanıcıya yeniden-aktive bildirimi atılır (sessiz başarısızlık YOK).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> handle(context)
        }
    }

    private fun handle(context: Context) {
        Logger.i(LogTag.WATCHDOG, "boot/replace alındı — watchdog başlatılıyor")
        val app = context.applicationContext as PinAliveApp

        if (app.shizukuManager.hasPermission()) {
            // Shizuku root-başlatılmış ya da hayatta → watchdog devam
            WatchdogService.start(context)
            WatchdogWorker.enqueue(context)
        } else {
            // Non-root reboot: Shizuku öldü → kullanıcıyı uyar (tek-dokunuş geri aç)
            PinNotifications.ensureChannels(context)
            context.getSystemService(android.app.NotificationManager::class.java)
                .notify(PinNotifications.ALERT_NOTIFICATION_ID, PinNotifications.shizukuLost(context))
            // Yine de WorkManager kuyruğa — Shizuku dönünce sweep çalışır (gate'li)
            WatchdogWorker.enqueue(context)
        }
    }
}
