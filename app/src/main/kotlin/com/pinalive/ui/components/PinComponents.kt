package com.pinalive.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pinalive.ui.model.StatusPresentation
import com.pinalive.ui.theme.LocalPinColors
import com.pinalive.ui.theme.MonoReadback

/** Durum noktası (●◐○) — şekil + renk birlikte (renk-körü güvenliği). */
@Composable
fun StatusGlyph(presentation: StatusPresentation) {
    Text(
        text = presentation.glyph,
        color = presentation.color,
        style = MaterialTheme.typography.titleMedium,
    )
}

/** Uppercase mikro-etiket (tek uppercase stili — HELD / DRIFTING). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val colors = LocalPinColors.current
    Column(modifier.fillMaxWidth()) {
        Text(text, color = colors.textLo, style = MaterialTheme.typography.labelSmall)
        HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(top = 5.dp))
    }
}

/**
 * İki-katmanlı app satırı (plan UX kararı). Üstte insan dili baskın,
 * altında teknik readback soluk/küçük. [technical] null ise sadece insan dili.
 */
@Composable
fun AppStatusRow(
    label: String,
    statusLine: String,
    presentation: StatusPresentation,
    technical: String?,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = LocalPinColors.current
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        StatusGlyph(presentation)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(statusLine, color = presentation.color, style = MaterialTheme.typography.bodyMedium)
            if (technical != null) {
                Text(technical, color = colors.textLo, style = MonoReadback)
            }
        }
        trailing?.invoke()
    }
}

/** Birincil aksiyon — sharp köşe (2dp), fosfor yeşil fill, kalın etiket. */
@Composable
fun PinPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(2.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text, fontWeight = FontWeight.W800)
    }
}

/** Shizuku durum rail'i (üst): canlı nabız/kesik bağlantı. */
@Composable
fun ShizukuRail(alive: Boolean, detail: String, modifier: Modifier = Modifier) {
    val colors = LocalPinColors.current
    val dotColor = if (alive) MaterialTheme.colorScheme.primary else colors.critDead
    val text = if (alive) "BAĞLI · koruma açık" else "BAĞLANTI DURDU — dokun, yeniden başlat"
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(8.dp)) { drawCircle(dotColor) }
        Text(text, color = dotColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
        Text(detail, color = colors.textLo, style = MonoReadback)
    }
}
