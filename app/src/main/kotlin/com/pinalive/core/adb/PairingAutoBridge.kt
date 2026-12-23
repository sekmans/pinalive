package com.pinalive.core.adb

/**
 * AccessibilityService (ekran okuma) ile pairing akışı arasındaki köprü.
 * Service kod+port okuyunca [submit] çağrılır; dinleyen pairing akışı otomatik eşleşir.
 *
 * [armed] sadece kullanıcı "otomatik bağlan" başlattığında true — service aksi halde pasiftir
 * (gereksiz ekran okuma yok, gizlilik).
 */
object PairingAutoBridge {

    @Volatile
    var armed: Boolean = false
        private set

    @Volatile
    private var listener: ((port: Int, code: String) -> Unit)? = null

    fun arm(onDetected: (port: Int, code: String) -> Unit) {
        listener = onDetected
        armed = true
    }

    fun disarm() {
        armed = false
        listener = null
    }

    fun submit(port: Int, code: String) {
        val l = listener ?: return
        disarm() // tek sefer
        l(port, code)
    }
}
