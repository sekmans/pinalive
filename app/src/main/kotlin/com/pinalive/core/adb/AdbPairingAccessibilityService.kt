package com.pinalive.core.adb

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger

/**
 * Eşleştirme kodu + portu Ayarlar'ın "Cihaz ile eşleştir" dialog'undan OTOMATİK okur
 * (SMS-kodu-autofill'in ekran versiyonu). Kullanıcı bir kez erişilebilirlik izni verir;
 * sonra kod/port'u elle yazmaz. Okunan değerler [PairingAutoBridge] ile pairing'i tetikler.
 *
 * Not: Yalnızca Ayarlar'daki eşleştirme ekranını dinler; başka hiçbir ekranı okumaz/kaydetmez.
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
            if (port != null && code != null) {
                Logger.i(LogTag.SHIZUKU, "pairing kodu otomatik okundu (port=$port)")
                PairingAutoBridge.submit(port, code)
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
        for (i in 0 until node.childCount) {
            collectTexts(node.getChild(i), out)
        }
    }

    companion object {
        // 6 haneli eşleştirme kodu (tam eşleşme — port/IP ile karışmaz)
        private val CODE_REGEX = Regex("""\d{6}""")
        // IP:port → port (4-5 hane)
        private val PORT_REGEX = Regex("""\d+\.\d+\.\d+\.\d+:(\d{3,5})""")
    }
}
