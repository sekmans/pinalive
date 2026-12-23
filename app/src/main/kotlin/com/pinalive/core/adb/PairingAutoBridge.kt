package com.pinalive.core.adb

/**
 * AccessibilityService (ekran okuma) ile pairing akışı arasındaki köprü.
 *
 * İki bilgi ekrandan okunur (HyperOS mDNS keşfi çalışmadığı için connect portu da gerekir):
 *  - Eşleştir dialog'u: pairing portu + 6 haneli kod → [submitPairing]
 *  - Kablosuz-debug ana ekranı: connect portu (kod yok, sadece IP:port) → [submitConnectPort]
 *
 * [armed] yalnızca kullanıcı "Otomatik bağlan" başlattığında true (gereksiz okuma yok).
 */
object PairingAutoBridge {

    @Volatile
    var armed: Boolean = false
        private set

    /** Ana ekrandan okunan connect portu (pairing portundan farklı). */
    @Volatile
    var connectPort: Int? = null
        private set

    @Volatile
    private var onPairing: ((pairingPort: Int, code: String) -> Unit)? = null

    fun arm(onPairingDetected: (pairingPort: Int, code: String) -> Unit) {
        onPairing = onPairingDetected
        connectPort = null
        armed = true
    }

    fun disarm() {
        armed = false
        onPairing = null
    }

    /** Ana ekrandan connect portu okundu (sakla, pairing sonrası kullanılır). */
    fun submitConnectPort(port: Int) {
        if (armed) connectPort = port
    }

    /** Eşleştir dialog'undan kod+port okundu → pairing tetikle. */
    fun submitPairing(pairingPort: Int, code: String) {
        val l = onPairing ?: return
        armed = false
        onPairing = null
        l(pairingPort, code)
    }
}
