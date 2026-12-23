package com.pinalive.core.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.pinalive.R
import com.pinalive.ui.MainActivity

/**
 * Bildirim kanalları + üreticiler.
 *  - watchdog: kalıcı FGS bildirimi (düşük öncelik, sessiz — "izliyorum" hissi)
 *  - alert: Shizuku düştü (yüksek öncelik — reboot sonrası tek-dokunuş yeniden-aktive)
 */
object PinNotifications {

    const val CHANNEL_WATCHDOG = "watchdog"
    const val CHANNEL_ALERT = "alert"
    const val FGS_NOTIFICATION_ID = 1001
    const val ALERT_NOTIFICATION_ID = 1002

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_WATCHDOG,
                "Koruma durumu",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "pinalive arka planda uygulamalarını koruyor" },
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERT,
                "Bağlantı uyarısı",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = "Koruma duraklayınca hatırlatma" },
        )
    }

    fun ongoing(context: Context, protectedCount: Int, shizukuAlive: Boolean): Notification {
        val text = if (shizukuAlive) {
            if (protectedCount == 0) "Koruma aktif" else "$protectedCount uygulama korunuyor"
        } else {
            "Koruma duraklatıldı — açmak için dokun"
        }
        return NotificationCompat.Builder(context, CHANNEL_WATCHDOG)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("pinalive")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openApp(context))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun shizukuLost(context: Context): Notification =
        NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Koruma duraklatıldı")
            .setContentText("Telefon yeniden başladı. Açmak için dokun — birkaç saniye sürer.")
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
