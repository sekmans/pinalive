package com.pinalive.ui.pro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinalive.core.license.LicenseStore
import com.pinalive.ui.components.PinPrimaryButton
import com.pinalive.ui.theme.LocalPinColors

/**
 * Pro ekranı: ücretsiz sınır (2 app) dolunca. Anahtar gir → CF Worker doğrula.
 * Satın alma Gumroad/Lemon Squeezy (foss) linkiyle; Play build'de Play Billing (P5 sonraki).
 */
@Composable
fun ProScreen(viewModel: ProViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current
    var key by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("pinalive Pro", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Ücretsiz sürümde ${LicenseStore.FREE_APP_LIMIT} uygulama korunur. " +
                "Pro ile sınırsız uygulama + otomatik watchdog + hazır profiller. Reklamsız.",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
        )

        Text("Lisans anahtarın", style = MaterialTheme.typography.labelSmall, color = colors.textLo)
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !state.verifying,
        )

        state.message?.let {
            Text(it, color = if (state.isPro) colors.okHold else colors.warnDrift, style = MaterialTheme.typography.bodyMedium)
        }

        if (state.isPro) {
            PinPrimaryButton("Devam et", onDone)
        } else {
            PinPrimaryButton(
                if (state.verifying) "Doğrulanıyor…" else "Anahtarı doğrula",
                { viewModel.verify(key) },
            )
            Text(
                "Anahtarın yok mu? pinalive.app üzerinden Pro edinebilirsin.",
                color = colors.textLo,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
