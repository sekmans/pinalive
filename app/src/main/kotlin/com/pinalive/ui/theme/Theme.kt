package com.pinalive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Instrument Panel'in semantik renkleri (Material şemasında yeri olmayanlar). */
data class PinSemanticColors(
    val okHold: androidx.compose.ui.graphics.Color,
    val warnDrift: androidx.compose.ui.graphics.Color,
    val critDead: androidx.compose.ui.graphics.Color,
    val hairline: androidx.compose.ui.graphics.Color,
    val textLo: androidx.compose.ui.graphics.Color,
)

val LocalPinColors = staticCompositionLocalOf<PinSemanticColors> {
    error("PinSemanticColors not provided")
}

private val DarkScheme = darkColorScheme(
    primary = PinColors.brandSignalDark,
    onPrimary = PinColors.inkDark,
    background = PinColors.inkDark,
    onBackground = PinColors.textHiDark,
    surface = PinColors.panelDark,
    onSurface = PinColors.textHiDark,
    error = PinColors.critDeadDark,
)

private val LightScheme = lightColorScheme(
    primary = PinColors.brandSignalLight,
    onPrimary = PinColors.inkLight,
    background = PinColors.inkLight,
    onBackground = PinColors.textHiLight,
    surface = PinColors.panelLight,
    onSurface = PinColors.textHiLight,
    error = PinColors.critDeadLight,
)

/**
 * pinalive HER ZAMAN koyu temada çalışır — "Instrument Panel" ürün kimliği (seçilen tasarım).
 * Sistemin açık/koyu moduna bakılmaz; ekranlar daima koyu (artifact ile birebir).
 */
@Composable
fun PinAliveTheme(
    content: @Composable () -> Unit,
) {
    val semantic = PinSemanticColors(
        okHold = PinColors.okHoldDark,
        warnDrift = PinColors.warnDriftDark,
        critDead = PinColors.critDeadDark,
        hairline = PinColors.hairlineDark,
        textLo = PinColors.textLoDark,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPinColors provides semantic) {
        MaterialTheme(colorScheme = DarkScheme, typography = PinTypography, content = content)
    }
}
