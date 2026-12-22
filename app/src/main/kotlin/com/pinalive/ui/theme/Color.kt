package com.pinalive.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * "Instrument Panel" paleti (plan: dark = birincil tema).
 * Disiplin: marka yeşili (brandSignal) ≠ sağlık yeşili (okHold).
 * Accent SADECE canlı nabız + pin aksiyonu; state asla accent kullanmaz.
 */
object PinColors {
    // Dark (birincil)
    val inkDark = Color(0xFF0E1512)
    val panelDark = Color(0xFF17201C)
    val hairlineDark = Color(0xFF2A352F)
    val textHiDark = Color(0xFFE8EFE9)
    val textLoDark = Color(0xFF7E8C84)
    val brandSignalDark = Color(0xFF38E08A)
    val okHoldDark = Color(0xFF4FB477)
    val warnDriftDark = Color(0xFFE0A32E)
    val critDeadDark = Color(0xFFE5484D)

    // Light (cool paper — cream DEĞİL)
    val inkLight = Color(0xFFF4F6F4)
    val panelLight = Color(0xFFFFFFFF)
    val hairlineLight = Color(0xFFD3DAD5)
    val textHiLight = Color(0xFF121A16)
    val textLoLight = Color(0xFF5A665F)
    val brandSignalLight = Color(0xFF13864E)
    val okHoldLight = Color(0xFF1E7A4C)
    val warnDriftLight = Color(0xFF9A6B00)
    val critDeadLight = Color(0xFFC2282D)
}
