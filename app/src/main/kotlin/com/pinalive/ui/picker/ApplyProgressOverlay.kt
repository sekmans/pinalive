package com.pinalive.ui.picker

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pinalive.ui.components.PinPrimaryButton
import com.pinalive.ui.theme.LocalPinColors

/**
 * "Uygula/Koru" sırasında tam-ekran geri bildirim. Çalışırken nabız animasyonu + hangi
 * uygulamanın korunduğu; bittiğinde net başarı: "Artık arka planda durdurulmayacak."
 */
@Composable
fun ApplyProgressOverlay(progress: ApplyProgress, onDismiss: () -> Unit) {
    if (!progress.active) return
    val colors = LocalPinColors.current

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (!progress.finished) {
                PulseDot()
                Text("Koruma uygulanıyor", style = MaterialTheme.typography.headlineMedium)
                Text(
                    progress.currentLabel,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (progress.total > 1) {
                    Text(
                        "${progress.done} / ${progress.total}",
                        color = colors.textLo,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                Text("✓", color = colors.okHold, style = MaterialTheme.typography.headlineLarge)
                Text("Hazır", style = MaterialTheme.typography.headlineMedium)
                Text(
                    successLine(progress.successCount),
                    color = colors.textLo,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
                PinPrimaryButton("Tamam", onDismiss, Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun PulseDot() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scale",
    )
    val color = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(56.dp).scale(scale)) { drawCircle(color) }
}

private fun successLine(count: Int): String = when (count) {
    0 -> "Koruma uygulandı."
    1 -> "1 uygulama korunuyor.\nArtık arka planda durdurulmayacak."
    else -> "$count uygulama korunuyor.\nArtık arka planda durdurulmayacak."
}
