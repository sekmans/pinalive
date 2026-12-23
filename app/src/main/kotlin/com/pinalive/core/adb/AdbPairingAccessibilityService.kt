package com.pinalive.core.adb

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger

/**
 * Eşleştirme kodunu + portunu Ayarlar'ın eşleştirme ekranından OTOMATİK OKUR (SMS-autofill
 * benzeri). Kullanıcı kodu elle yazmaz. SADECE OKUR — hiçbir butona dokunmaz, UI'ı sürmez
 * (güvenlik + Play policy). Yalnızca foss dağıtımında bulunur; Play sürümünde yoktur.
 *
 * Yalnızca armed iken (kullanıcı "Otomatik bağlan" dediğinde) ve yalnızca Ayarlar'ın eşleştirme
 * ekranını okur; başka hiçbir ekrana erişmez/kaydetmez.
 */
class AdbPairingAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!PairingAutoBridge.armed) return
        val root = rootInActiveWindow ?: return
        try {
            val texts = mutableListOf<String>()
            collectTexts(root, texts)
            val port = texts.firstNotNullOfOrNull { PORT_REGEX.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            val code = texts.firstOrNull { CODE_REGEX.matches(it.trim()) }?.trim()
            when {
                // Eşleştir dialog'u: kod + port → pairing'i tetikle
                port != null && code != null -> {
                    Logger.i(LogTag.SHIZUKU, "pairing kodu otomatik okundu (port=$port)")
                    PairingAutoBridge.submitPairing(port, code)
                }
                // Kablosuz-debug ana ekranı: IP:port (kod yok) → connect portunu sakla
                port != null -> PairingAutoBridge.submitConnectPort(port)
            }
        } finally {
            root.recycle()
        }
    }

    override fun onInterrupt() = Unit

    private fun collectTexts(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        node ?: return
        node.text?.let { out += it.toString() }
        node.contentDescription?.let { out += it.toString() }
        for (i in 0 until node.childCount) collectTexts(node.getChild(i), out)
    }

    companion object {
        private val CODE_REGEX = Regex("""\d{6}""")
        private val PORT_REGEX = Regex("""\d+\.\d+\.\d+\.\d+:(\d{3,5})""")
    }
}
