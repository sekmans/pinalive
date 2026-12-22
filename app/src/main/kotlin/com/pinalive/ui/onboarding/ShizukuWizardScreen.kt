package com.pinalive.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pinalive.ui.components.PinPrimaryButton
import com.pinalive.ui.theme.LocalPinColors

/**
 * Shizuku kurulum sihirbazı. En büyük aktivasyon kaybı noktası (araştırma) → en çok cila.
 * Mi-hesabı + SIM + mobil veri bariyeri açıkça ele alınır (blocker #3).
 */
@Composable
fun ShizukuWizardScreen(
    shizukuAlive: Boolean,
    onRequestPermission: () -> Unit,
    onDone: () -> Unit,
) {
    val colors = LocalPinColors.current
    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Shizuku bağlantısı", style = MaterialTheme.typography.headlineMedium)
        Text(
            "pinalive, uygulamalarını korumak için bir kez Shizuku'ya bağlanır. Root gerekmez. " +
                "Yaklaşık 2 dakika sürer; her yeniden başlatmadan sonra tek dokunuşla geri açılır.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )

        Step(1, "Shizuku'yu kur", "Play Store veya GitHub'dan Shizuku uygulamasını yükle.")
        Step(
            2,
            "Kablosuz hata ayıklamayı aç",
            "Ayarlar → Geliştirici seçenekleri → Kablosuz hata ayıklama.",
        )
        MiuiWarning(colors.warnDrift)
        Step(3, "Eşle ve başlat", "Shizuku'da eşleştirme kodunu gir, servisi başlat (uid 2000).")
        Step(4, "pinalive'e izin ver", "Aşağıdaki butona dokun; Shizuku izin penceresinde onayla.")

        if (shizukuAlive) {
            Text("✓ Shizuku bağlı", color = colors.okHold, fontWeight = FontWeight.W700)
            PinPrimaryButton("Devam et", onDone)
        } else {
            PinPrimaryButton("Shizuku'ya izin ver", onRequestPermission)
        }
    }
}

@Composable
private fun Step(number: Int, title: String, detail: String) {
    val colors = LocalPinColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Text(
            "$number",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.W800,
            style = MaterialTheme.typography.titleMedium,
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun MiuiWarning(color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.fillMaxWidth().padding(start = 24.dp)) {
        Text(
            "⚠ Xiaomi / HyperOS'ta: Kablosuz hata ayıklamayı ilk açarken telefon " +
                "Mi Hesabı + takılı SIM + mobil veri isteyebilir. Bu normaldir, bir kez gerekir.",
            color = color,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
