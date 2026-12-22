package com.pinalive.ui.model

import androidx.compose.ui.graphics.Color
import com.pinalive.domain.model.ProtectionState
import com.pinalive.ui.theme.PinSemanticColors

/**
 * ProtectionState → kullanıcı sunumu (insan dili + şekil + renk).
 * Plan: durum üç yolla kodlanır (renk-körü + dürüstlük). Accent asla state'e dokunmaz.
 */
data class StatusPresentation(
    val label: String,
    val glyph: String,
    val color: Color,
)

fun ProtectionState.present(colors: PinSemanticColors): StatusPresentation = when (this) {
    ProtectionState.PROTECTED -> StatusPresentation("Korunuyor", GLYPH_FILLED, colors.okHold)
    ProtectionState.FIXING -> StatusPresentation("Takılma görüldü, düzeltiliyor", GLYPH_HALF, colors.warnDrift)
    ProtectionState.DEVICE_LIMITED -> StatusPresentation("Cihaz sınırı: kısmen korunuyor", GLYPH_HALF, colors.warnDrift)
    ProtectionState.NOT_PROTECTED -> StatusPresentation("Korunmuyor", GLYPH_HOLLOW, colors.textLo)
    ProtectionState.CONNECTION_LOST -> StatusPresentation("Bağlantı durdu — yeniden başlat", GLYPH_HOLLOW, colors.critDead)
}

/** "4 saattir korunuyor" gibi süre eki (ms → insan). */
fun heldDurationText(heldForMillis: Long?): String? {
    if (heldForMillis == null || heldForMillis <= 0) return null
    val hours = heldForMillis / 3_600_000
    val days = hours / 24
    return when {
        days >= 1 -> "$days gündür korunuyor"
        hours >= 1 -> "$hours saattir korunuyor"
        else -> "yeni korundu"
    }
}

private const val GLYPH_FILLED = "●"
private const val GLYPH_HALF = "◐"
private const val GLYPH_HOLLOW = "○"
