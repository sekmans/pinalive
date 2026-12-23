package com.pinalive.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinalive.domain.model.ProtectionState
import com.pinalive.ui.components.AppStatusRow
import com.pinalive.ui.components.PinPrimaryButton
import com.pinalive.ui.components.SectionLabel
import com.pinalive.ui.components.ShizukuRail
import com.pinalive.ui.model.heldDurationText
import com.pinalive.ui.model.present
import com.pinalive.ui.theme.LocalPinColors

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onAddApp: () -> Unit,
    onAppClick: (String) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalPinColors.current

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ShizukuRail(
            alive = state.shizukuAlive,
            detail = if (state.showTechnical) "uid 2000" else "",
        )

        Text(
            buildAnnotatedString {
                append("pin")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("alive") }
            },
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            buildSummary(state.shizukuAlive, state.apps.size, state.protectedCount, state.fixingCount),
            color = colors.textLo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )

        TextButton(onClick = viewModel::toggleTechnical) {
            Text(if (state.showTechnical) "İleri bilgileri gizle" else "İleri bilgileri göster")
        }

        val held = state.apps.filter { it.state == ProtectionState.PROTECTED }
        val attention = state.apps.filter { it.state != ProtectionState.PROTECTED }

        LazyColumn(Modifier.weight(1f)) {
            if (held.isNotEmpty()) {
                item { SectionLabel("KORUNUYOR", Modifier.padding(top = 8.dp)) }
                items(held, key = { it.packageName }) { row -> Row(row, state.showTechnical, onAppClick) }
            }
            if (attention.isNotEmpty()) {
                item { SectionLabel("DİKKAT", Modifier.padding(top = 16.dp)) }
                items(attention, key = { it.packageName }) { row -> Row(row, state.showTechnical, onAppClick) }
            }
            if (state.log.isNotEmpty()) {
                item { SectionLabel("GÜNLÜK", Modifier.padding(top = 20.dp)) }
                items(state.log) { line ->
                    Text(
                        line,
                        color = colors.textLo,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }

        PinPrimaryButton("Uygulama koru", onAddApp, Modifier.padding(vertical = 12.dp))
    }
}

@Composable
private fun Row(row: AppUiRow, showTechnical: Boolean, onClick: (String) -> Unit) {
    val colors = LocalPinColors.current
    val presentation = row.state.present(colors)
    val statusLine = when (row.state) {
        ProtectionState.PROTECTED -> heldDurationText(row.heldForMillis) ?: presentation.label
        else -> presentation.label
    }
    val technical = if (showTechnical) {
        "${row.packageName} · ${row.bucket.name}·${row.bucket.code} · whitelist${if (row.whitelisted) "✓" else "✗"}"
    } else {
        null
    }
    AppStatusRow(
        label = row.label,
        statusLine = statusLine,
        presentation = presentation,
        technical = technical,
        modifier = Modifier.clickable { onClick(row.packageName) },
    )
}

private fun buildSummary(alive: Boolean, appCount: Int, protectedCount: Int, fixingCount: Int): String = when {
    !alive && appCount > 0 -> "Bağlantı kapalı — korumayı sürdürmek için yeniden bağlan"
    !alive -> "Henüz bağlı değil — başlamak için bir uygulama koru"
    appCount == 0 -> "Korunan uygulama yok — bir uygulama ekle"
    else -> buildString {
        append("$protectedCount uygulama korunuyor")
        if (fixingCount > 0) append(" · $fixingCount düzeltiliyor")
    }
}
