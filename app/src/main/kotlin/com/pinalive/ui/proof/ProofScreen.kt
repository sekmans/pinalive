package com.pinalive.ui.proof

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pinalive.domain.model.ProtectionProof
import com.pinalive.ui.theme.LocalPinColors
import com.pinalive.ui.theme.MonoReadback

/**
 * Kanıt ekranı: önce/sonra bucket + ne yapıldı + dürüst çerçeve.
 * İmza hamle: durum farkı `RARE 40 → ACTIVE 5` net gösterilir.
 */
@Composable
fun ProofScreen(proof: ProtectionProof, onUnprotect: () -> Unit = {}) {
    val colors = LocalPinColors.current
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(proof.label, style = MaterialTheme.typography.headlineMedium)

        // Önce → Sonra (imza)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BucketBadge("ÖNCE", "${proof.beforeBucket.name}·${proof.beforeBucket.code}", colors.textLo)
            Text("→", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.W800)
            BucketBadge(
                "ŞİMDİ",
                "${proof.afterBucket.name}·${proof.afterBucket.code}",
                if (proof.isHealthy) colors.okHold else colors.warnDrift,
            )
        }

        if (proof.timesReapplied > 0) {
            Text(
                "Telefon ${proof.timesReapplied} kez kısıtlamaya çalıştı, pinalive geri aldı.",
                color = colors.textLo,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Text("NE YAPILDI", color = colors.textLo, style = MaterialTheme.typography.labelSmall)
        proof.appliedCommands.forEach { cmd ->
            Text(cmd, color = colors.textLo, style = MonoReadback)
        }

        // Dürüst çerçeve (blocker #1)
        Text(
            "Bu, telefonun arka plan kısıtlamasının kaldırıldığını gösterir. Bir bildirimin " +
                "tam zamanında gelmesi uygulamanın kendi sunucusuna da bağlıdır — pinalive " +
                "sistem engelini kaldırır, teslimi garanti etmez.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )

        androidx.compose.material3.TextButton(onClick = onUnprotect) {
            Text("Korumayı kaldır", color = colors.critDead)
        }
    }
}

@Composable
private fun BucketBadge(caption: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(caption, color = LocalPinColors.current.textLo, style = MaterialTheme.typography.labelSmall)
        Text(value, color = color, style = MonoReadback.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize))
    }
}
