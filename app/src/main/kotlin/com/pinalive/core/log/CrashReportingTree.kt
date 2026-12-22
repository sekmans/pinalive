package com.pinalive.core.log

import android.util.Log
import timber.log.Timber

/**
 * Release loglama ağacı. WARN+ seviyeleri crash backend'e (CF Worker, P5'te bağlanır)
 * iletmek üzere tutar; şimdilik yalnızca kritik seviyeleri yerel log'a bırakır.
 *
 * PII kuralı: buraya gelen mesajlarda kullanıcı verisi / paket listesi taşınmaz —
 * sadece teknik durum. (plan: güven-hassas app, 3. parti telemetri yok)
 */
class CrashReportingTree : Timber.Tree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean =
        priority >= Log.WARN

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (!isLoggable(tag, priority)) return
        // P5: ACRA/CF Worker endpoint'e gönder. Şimdilik yerel.
        Log.println(priority, tag ?: "pinalive", message)
    }
}
