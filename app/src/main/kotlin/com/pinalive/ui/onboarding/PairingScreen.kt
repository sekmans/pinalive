package com.pinalive.ui.onboarding

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinalive.ui.components.PinPrimaryButton
import com.pinalive.ui.theme.LocalPinColors

/**
 * Embedded-ADB eşleştirme ekranı. Ayrı app indirtme YOK. Kullanıcı bir kez kablosuz-debug açar,
 * eşleştirme kodu + port'u girer → app kendi içinden eşleşir. MIUI'de Mi-hesabı gerekmez (araştırma).
 */
@Composable
fun PairingScreen(viewModel: PairingViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current
    val context = LocalContext.current
    var port by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Bağlantıyı kur", style = MaterialTheme.typography.headlineMedium)
        Text(
            "pinalive, uygulamalarını korumak için bir kez telefonun kablosuz hata ayıklamasına bağlanır. " +
                "Root ya da ikinci bir uygulama GEREKMEZ.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )
        // MIUI güven notu (önceki Mi-hesabı korkusunun tersi)
        Text(
            "✓ Xiaomi / HyperOS'ta kablosuz hata ayıklama Mi Hesabı veya SIM istemez.",
            color = colors.okHold,
            style = MaterialTheme.typography.bodyMedium,
        )

        Step(1, "Kablosuz hata ayıklamayı aç", "Ayarlar → Geliştirici seçenekleri → Kablosuz hata ayıklama.")
        OutlinedButton(onClick = {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            }
        }) { Text("Geliştirici ayarlarını aç") }

        Step(2, "Eşleştirme koduyla eşleştir", "Kablosuz hata ayıklama ekranında \"Eşleştirme koduyla cihaz eşleştir\"e dokun; port ve 6 haneli kodu aşağıya gir.")

        OutlinedTextField(
            value = port, onValueChange = { port = it.filter { c -> c.isDigit() } },
            label = { Text("Eşleştirme portu (ör. 37521)") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = code, onValueChange = { code = it.filter { c -> c.isDigit() } },
            label = { Text("6 haneli eşleştirme kodu") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )

        state.message?.let {
            Text(
                it,
                color = when (state.step) {
                    PairingStep.DONE -> colors.okHold
                    PairingStep.ERROR -> colors.critDead
                    else -> colors.textLo
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (state.step == PairingStep.DONE) {
            PinPrimaryButton("Devam et", onDone)
        } else {
            val busy = state.step == PairingStep.PAIRING || state.step == PairingStep.CONNECTING
            PinPrimaryButton(
                if (busy) "Bağlanıyor…" else "Eşleştir ve bağlan",
                { viewModel.pairAndConnect(port, code) },
            )
        }
    }
}

@Composable
private fun Step(number: Int, title: String, detail: String) {
    val colors = LocalPinColors.current
    Column(Modifier.fillMaxWidth()) {
        Text(
            "$number · $title",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W700,
        )
        Text(detail, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
    }
}
