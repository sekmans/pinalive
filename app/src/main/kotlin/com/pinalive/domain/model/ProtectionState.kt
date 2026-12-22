package com.pinalive.domain.model

/**
 * Korunan bir app'in insan-dili durumu (UI'da üstte baskın gösterilir).
 * Teknik readback ayrıca taşınır (ileri mod, soluk altta) — bkz. [AppStatus].
 *
 * Plan UX kararı: iki katman birlikte. Durum üç yolla kodlanır: şekil + kelime + renk.
 */
enum class ProtectionState {
    /** ACTIVE/EXEMPT, tutuyor → "Korunuyor". Şekil ● , renk ok-hold. */
    PROTECTED,

    /** RARE'a düştü, watchdog düzeltiyor → "Takılma görüldü, düzeltiliyor". Şekil ◐ , warn-drift. */
    FIXING,

    /** ROM daha kötü seviye dayattı → "Cihaz sınırı: kısmen korunuyor". Şekil ◐ , warn-drift. */
    DEVICE_LIMITED,

    /** Korunmuyor → "Korunmuyor". Şekil ○ , text-lo. */
    NOT_PROTECTED,

    /** Shizuku düştü (reboot/wifi) → "Bağlantı durdu — yeniden başlat". Şekil ○ , crit-dead. */
    CONNECTION_LOST,
}

/**
 * Bir korunan app'in tam durumu: insan-dili [state] + teknik readback (ileri mod).
 */
data class AppStatus(
    val packageName: String,
    val label: String,
    val state: ProtectionState,
    val bucket: StandbyBucket,
    val whitelisted: Boolean,
    val heldForMillis: Long?,
) {
    /** İleri-mod teknik satır: "com.whatsapp · ACTIVE·5 · whitelist✓". */
    val technicalReadback: String
        get() = buildString {
            append(packageName)
            append(" · ")
            append(bucket.name).append('·').append(bucket.code)
            append(" · whitelist").append(if (whitelisted) "✓" else "✗")
        }
}
