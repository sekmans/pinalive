package com.pinalive.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Instrument Panel tipografisi. Hiyerarşi ağırlık+genişlik kontrastından.
 * Mono = teknik readback (ileri mod); sans = insan dili.
 * Not: özel font (Darker Grotesque) P4 cila adımında @font ile eklenir; şimdilik sistem.
 */
val PinTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.W800, fontSize = 34.sp, letterSpacing = (-0.03).em),
    headlineMedium = TextStyle(fontWeight = FontWeight.W700, fontSize = 24.sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontWeight = FontWeight.W600, fontSize = 16.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.W400, fontSize = 14.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.W600, fontSize = 11.sp, letterSpacing = 0.12.em),
)

/** Teknik readback satırı (ileri mod) — monospace, soluk. */
val MonoReadback = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.W400,
    fontSize = 11.sp,
)
