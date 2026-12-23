package com.pinalive.ui.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinalive.core.system.InstalledApp
import com.pinalive.ui.theme.LocalPinColors

@Composable
fun AppPickerScreen(
    viewModel: AppPickerViewModel,
    onNeedsShizuku: () -> Unit,
    onNeedsPro: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current

    // Çalışıyor-hissi + başarı: "Uygula/Koru" sırasında tam-ekran geri bildirim
    if (progress.active) {
        ApplyProgressOverlay(progress, onDismiss = { viewModel.dismissProgress() })
        return
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Uygulama koru", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${state.atRiskCount} uygulama arka planda durdurulabilir durumda",
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        if (!state.shizukuAlive) {
            Text(
                "Korumaya başlamak için bir kez bağlanman gerekiyor. Bir uygulama seç — bağlantı kurulumu açılır.",
                color = colors.warnDrift,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        LazyColumn(Modifier.weight(1f)) {
            item {
                Text(
                    "HAZIR PROFİLLER",
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            items(com.pinalive.domain.Profiles.all, key = { it.id }) { profile ->
                ProfileRow(profile) {
                    viewModel.applyProfile(profile, onNeedsShizuku, onNeedsPro)
                }
            }
            item {
                Text(
                    "TÜM UYGULAMALAR",
                    color = colors.textLo,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
                )
            }
            items(state.apps, key = { it.packageName }) { app ->
                AppPickerRow(
                    app = app,
                    isProtected = app.packageName in state.protectedPackages,
                    onProtect = { viewModel.protect(app, onNeedsShizuku, onNeedsPro) },
                )
            }
        }
    }
}

@Composable
private fun ProfileRow(profile: com.pinalive.domain.Profile, onApply: () -> Unit) {
    val colors = LocalPinColors.current
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(profile.title, style = MaterialTheme.typography.titleMedium)
            Text(profile.description, color = colors.textLo, style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedButton(onClick = onApply) { Text("Uygula") }
    }
}

@Composable
private fun AppPickerRow(app: InstalledApp, isProtected: Boolean, onProtect: () -> Unit) {
    val colors = LocalPinColors.current
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(app.label, style = MaterialTheme.typography.titleMedium)
            Text(
                if (app.batteryExempt) "Zaten güvende" else "Arka planda durdurulabilir",
                color = if (app.batteryExempt) colors.okHold else colors.warnDrift,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (isProtected) {
            Text("✓ korunuyor", color = colors.okHold, style = MaterialTheme.typography.bodyMedium)
        } else {
            OutlinedButton(onClick = onProtect) { Text("Koru") }
        }
    }
}
