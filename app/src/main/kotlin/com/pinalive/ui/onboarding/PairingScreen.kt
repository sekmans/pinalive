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
import androidx.compose.material3.TextButton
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
 * Eşleştirme ekranı — OTOMATİK. Kullanıcı kod yazmaz. Erişilebilirlik izni (bir kez) +
 * kablosuz hata ayıklama → kod ekrandan otomatik okunur. Manuel giriş yalnızca fallback.
 */
@Composable
fun PairingScreen(viewModel: PairingViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current
    val context = LocalContext.current
    var showManual by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Bağlantıyı kur", style = MaterialTheme.typography.headlineMedium)
        Text(
            "pinalive uygulamalarını korumak için bir kez telefonun kablosuz hata ayıklamasına " +
                "bağlanır. Root ya da ikinci uygulama gerekmez; kodu elle yazmazsın.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "✓ Xiaomi / HyperOS'ta Mi Hesabı veya SIM istemez.",
            color = colors.okHold,
            style = MaterialTheme.typography.bodyMedium,
        )

        when (state.step) {
            PairingStep.NEED_ACCESSIBILITY -> {
                Text(
                    "Kodu senin yerine okuyabilmemiz için bir kez \"Erişilebilirlik\" izni ver. " +
                        "pinalive yalnızca eşleştirme kodunu okur, başka hiçbir ekranı değil.",
                    color = colors.warnDrift,
                    style = MaterialTheme.typography.bodyMedium,
                )
                PinPrimaryButton(
                    "Erişilebilirlik iznini aç",
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                )
            }
            PairingStep.WAITING_FOR_CODE -> {
                InfoLines(colors)
                Text(state.message ?: "", color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                }) { Text("Geliştirici ayarlarını aç") }
            }
            PairingStep.DONE -> {
                Text("✓ ${state.message}", color = colors.okHold, fontWeight = FontWeight.W700)
                PinPrimaryButton("Devam et", onDone)
            }
            else -> {
                state.message?.let {
                    val c = if (state.step == PairingStep.ERROR) colors.critDead else colors.textLo
                    Text(it, color = c, style = MaterialTheme.typography.bodyMedium)
                }
                val busy = state.step == PairingStep.PAIRING || state.step == PairingStep.CONNECTING
                PinPrimaryButton(
                    if (busy) "Bağlanıyor…" else "Otomatik bağlan",
                    onClick = { viewModel.startAuto() },
                )
            }
        }

        // Fallback: otomatik çalışmazsa elle giriş
        TextButton(onClick = { showManual = !showManual }) {
            Text(if (showManual) "Elle girişi gizle" else "Elle girmek istiyorum")
        }
        if (showManual) ManualEntry(viewModel)
    }
}

@Composable
private fun InfoLines(colors: com.pinalive.ui.theme.PinSemanticColors) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("1 · Kablosuz hata ayıklamayı aç", fontWeight = FontWeight.W700, style = MaterialTheme.typography.titleMedium)
        Text("2 · \"Eşleştirme koduyla cihaz eşleştir\"e dokun — kodu otomatik alırız", color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ManualEntry(viewModel: PairingViewModel) {
    var port by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = port, onValueChange = { port = it.filter { c -> c.isDigit() } },
            label = { Text("Eşleştirme portu") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = code, onValueChange = { code = it.filter { c -> c.isDigit() } },
            label = { Text("6 haneli kod") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(onClick = {
            port.toIntOrNull()?.let { viewModel.pairAndConnect(it, code) }
        }) { Text("Eşleştir") }
    }
}
