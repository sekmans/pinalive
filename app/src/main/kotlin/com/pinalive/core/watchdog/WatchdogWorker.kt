package com.pinalive.core.watchdog

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pinalive.PinAliveApp
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.data.ProtectedAppsRepository
import com.pinalive.data.db.PinAliveDatabase
import java.util.concurrent.TimeUnit

/**
 * Yedek watchdog (plan katman 2): WorkManager periyodik, min 15 dk, best-effort.
 * Birincil katman FGS tick; bu OS-onaylı yedek. Shizuku yoksa sessiz no-op (Sweeper gate'ler).
 */
class WatchdogWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as PinAliveApp
        val db = PinAliveDatabase.get(applicationContext)
        val repo = ProtectedAppsRepository(db.protectedAppDao(), db.watchdogLogDao())
        val sweeper = WatchdogSweeper(
            gateway = app.privilegedGateway,
            store = repo,
            now = System::currentTimeMillis,
        )
        return when (val result = sweeper.sweep()) {
            is SweepResult.Done -> {
                Logger.d(LogTag.WATCHDOG, "worker ok: $result")
                Result.success()
            }
            SweepResult.ShizukuUnavailable -> {
                // Başarısızlık değil — Shizuku kullanıcı aksiyonu bekliyor; tekrar denenir
                Result.success()
            }
        }
    }

    companion object {
        private const val WORK_NAME = "pinalive-watchdog"
        private const val INTERVAL_MINUTES = 15L

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchdogWorker>(
                INTERVAL_MINUTES, TimeUnit.MINUTES,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
