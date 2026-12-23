package com.pinalive.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.PinAliveApp
import com.pinalive.data.ProtectedAppsRepository
import com.pinalive.data.db.PinAliveDatabase
import com.pinalive.domain.ProtectionEvaluator
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.ProtectionState
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AppUiRow(
    val packageName: String,
    val label: String,
    val state: ProtectionState,
    val bucket: StandbyBucket,
    val whitelisted: Boolean,
    val heldForMillis: Long?,
)

data class DashboardUiState(
    val shizukuAlive: Boolean = false,
    val apps: List<AppUiRow> = emptyList(),
    val log: List<String> = emptyList(),
    val showTechnical: Boolean = false, // varsayılan sade; teknik detay isteğe bağlı
    val loading: Boolean = true,
) {
    val protectedCount get() = apps.count { it.state == ProtectionState.PROTECTED }
    val fixingCount get() = apps.count { it.state == ProtectionState.FIXING || it.state == ProtectionState.DEVICE_LIMITED }
}

class DashboardViewModel(
    private val gateway: PrivilegedGateway,
    private val repo: ProtectedAppsRepository,
    private val shizukuAvailable: StateFlow<Boolean>,
    private val now: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { shizukuAvailable.collect { refresh() } }
    }

    fun toggleTechnical() {
        _state.value = _state.value.copy(showTechnical = !_state.value.showTechnical)
    }

    fun refresh() {
        viewModelScope.launch {
            val alive = shizukuAvailable.value
            val apps = repo.protectedApps().map { entity ->
                val bucket = if (alive) gateway.readStandbyBucket(entity.packageName) else StandbyBucket.UNKNOWN
                val whitelisted = if (alive) gateway.isWhitelisted(entity.packageName) else false
                AppUiRow(
                    packageName = entity.packageName,
                    label = entity.label,
                    state = ProtectionEvaluator.evaluate(alive, bucket, whitelisted),
                    bucket = bucket,
                    whitelisted = whitelisted,
                    heldForMillis = entity.lastHealthyAt?.let { now() - it },
                )
            }
            val log = repo.observeLog(20).first().map { it.message }
            _state.value = _state.value.copy(
                shizukuAlive = alive,
                apps = apps,
                log = log,
                loading = false,
            )
        }
    }

    companion object {
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = PinAliveDatabase.get(app)
                val repo = ProtectedAppsRepository(db.protectedAppDao(), db.watchdogLogDao())
                return DashboardViewModel(
                    gateway = app.privilegedGateway,
                    repo = repo,
                    shizukuAvailable = app.embeddedAdb.isAvailable,
                    now = System::currentTimeMillis,
                ) as T
            }
        }
    }
}
