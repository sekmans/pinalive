package com.pinalive.core.log

import timber.log.Timber

/**
 * Merkezi loglama cephesi (plan: loglama gün-1, deneme-yanılma debug yok).
 *
 * Kural: her ayrıcalıklı komut yaz → readback → sonuç üçlüsüyle loglanır.
 * Üst katmanlar Timber'ı doğrudan çağırmaz; buradan geçer ki etiket/biçim tutarlı olsun.
 */
object Logger {

    fun d(tag: LogTag, message: String) = Timber.tag(tag.value).d(message)

    fun i(tag: LogTag, message: String) = Timber.tag(tag.value).i(message)

    fun w(tag: LogTag, message: String, t: Throwable? = null) =
        Timber.tag(tag.value).w(t, message)

    fun e(tag: LogTag, message: String, t: Throwable? = null) =
        Timber.tag(tag.value).e(t, message)

    /**
     * Ayrıcalıklı komut izi — tek satırda yaz/readback/sonuç.
     * Örn: cmd("am set-standby-bucket com.whatsapp active", "ACTIVE·5", "Applied")
     */
    fun cmd(command: String, readback: String?, result: String) =
        Timber.tag(LogTag.COMMAND.value)
            .i("[cmd] %s → [readback] %s → [result] %s", command, readback ?: "-", result)
}

/** Sabit log etiketleri — serbest string yerine tipli. */
enum class LogTag(val value: String) {
    APP("PinAlive"),
    SHIZUKU("Shizuku"),
    COMMAND("Command"),
    ENGINE("KeepAlive"),
    WATCHDOG("Watchdog"),
    UI("UI"),
}
