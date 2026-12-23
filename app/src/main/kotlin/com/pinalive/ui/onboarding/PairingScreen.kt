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
 * Manuel eşleştirme ekranı — güvenli, uyarısız (erişilebilirlik izni YOK). Kullanıcı kablosuz
 * hata ayıklamada çıkan kodu + portu girer; app kendi içinden eşleşir ve bağlanır.
 */
@Composable
fun PairingScreen(viewModel: PairingViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current
    val context = LocalContext.current
    var connectPort by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Bağlantıyı kur", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Uygulamalarını korumak için telefonun kablosuz hata ayıklamasına bir kez bağlanırız. " +
                "Root ya da ikinci bir uygulama gerekmez.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "✓ Xiaomi / HyperOS'ta Mi Hesabı veya SIM istemez.",
            color = colors.okHold,
            style = MaterialTheme.typography.bodyMedium,
        )

        when (state.step) {
            PairingStep.DONE -> {
                Text("✓ ${state.message}", color = colors.okHold, fontWeight = FontWeight.W700)
                PinPrimaryButton("Devam et", onDone)
            }
            else -> {
                Step(1, "Kablosuz hata ayıklamayı aç", "Ayarlar → Geliştirici seçenekleri → Kablosuz hata ayıklama.")
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                }) { Text("Ayarları aç") }

                Step(2, "Bağlantı portunu gir", "Kablosuz hata ayıklama ekranının üstündeki \"IP adresi ve port\"taki portu gir (:'den sonraki sayı).")
                OutlinedTextField(
                    value = connectPort, onValueChange = { connectPort = it.filter { c -> c.isDigit() } },
                    label = { Text("Bağlantı portu (üstteki)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )

                Step(3, "Eşleştir ve kodu gir", "\"Eşleştirme koduyla cihaz eşleştir\"e dokun; çıkan kodu ve portu gir.")
                OutlinedTextField(
                    value = port, onValueChange = { port = it.filter { c -> c.isDigit() } },
                    label = { Text("Eşleştirme portu") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = code, onValueChange = { code = it.filter { c -> c.isDigit() } },
                    label = { Text("6 haneli kod") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )

                state.message?.let {
                    val c = if (state.step == PairingStep.ERROR) colors.critDead else colors.textLo
                    Text(it, color = c, style = MaterialTheme.typography.bodyMedium)
                }

                val busy = state.step == PairingStep.PAIRING || state.step == PairingStep.CONNECTING
                PinPrimaryButton(
                    if (busy) "Bağlanıyor…" else "Eşleştir ve bağlan",
                    onClick = { viewModel.pairAndConnect(port, code, connectPort) },
                )
            }
        }
    }
}

@Composable
private fun Step(number: Int, title: String, detail: String) {
    val colors = LocalPinColors.current
    Column(Modifier.fillMaxWidth()) {
        Text("$number · $title", fontWeight = FontWeight.W700, style = MaterialTheme.typography.titleMedium)
        Text(detail, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
    }
}
