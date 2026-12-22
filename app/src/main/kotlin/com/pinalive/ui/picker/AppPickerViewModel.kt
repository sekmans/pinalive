package com.pinalive.ui.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.PinAliveApp
import com.pinalive.core.license.LicenseStore
import com.pinalive.core.system.AppInventory
import com.pinalive.core.system.InstalledApp
import com.pinalive.core.watchdog.WatchdogService
import kotlinx.coroutines.flow.first
import com.pinalive.data.ProtectedAppsRepository
import com.pinalive.data.db.PinAliveDatabase
import com.pinalive.domain.gateway.PrivilegedGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppPickerUiState(
    val apps: List<InstalledApp> = emptyList(),
    val protectedPackages: Set<String> = emptySet(),
    val atRiskCount: Int = 0,
    val shizukuAlive: Boolean = false,
    val loading: Boolean = true,
)

class AppPickerViewModel(
    private val app: PinAliveApp,
    private val inventory: AppInventory,
    private val gateway: PrivilegedGateway,
    private val repo: ProtectedAppsRepository,
    private val licenseStore: LicenseStore,
    private val now: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(AppPickerUiState())
    val state: StateFlow<AppPickerUiState> = _state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) { inventory.installedUserApps() }
            val protectedPkgs = repo.protectedApps().map { it.packageName }.toSet()
            _state.value = AppPickerUiState(
                apps = apps,
                protectedPackages = protectedPkgs,
                atRiskCount = inventory.atRiskCount(apps),
                shizukuAlive = app.shizukuManager.isAvailable.value,
                loading = false,
            )
        }
    }

    /**
     * Korumaya al. Shizuku yoksa [onNeedsShizuku]; ücretsiz sınır dolduysa [onNeedsPro].
     */
    fun protect(target: InstalledApp, onNeedsShizuku: () -> Unit, onNeedsPro: () -> Unit = {}) {
        if (!app.shizukuManager.hasPermission()) {
            onNeedsShizuku()
            return
        }
        viewModelScope.launch {
            val pro = licenseStore.isPro.first()
            val alreadyProtected = target.packageName in _state.value.protectedPackages
            if (!pro && !alreadyProtected && _state.value.protectedPackages.size >= LicenseStore.FREE_APP_LIMIT) {
                onNeedsPro()
                return@launch
            }
            // Kanıt için koruma ÖNCESİ bucket'ı oku (önce/sonra farkı)
            val beforeBucket = gateway.readStandbyBucket(target.packageName)
            repo.add(target.packageName, target.label, now(), firstBucketCode = beforeBucket.code)
            gateway.protect(target.packageName)
            repo.markHealthy(target.packageName, now())
            WatchdogService.start(app)
            _state.value = _state.value.copy(
                protectedPackages = _state.value.protectedPackages + target.packageName,
            )
        }
    }

    /** Hazır profili uygula: profildeki KURULU paketleri korumaya al (limit kontrollü). */
    fun applyProfile(
        profile: com.pinalive.domain.Profile,
        onNeedsShizuku: () -> Unit,
        onNeedsPro: () -> Unit = {},
    ) {
        if (!app.shizukuManager.hasPermission()) {
            onNeedsShizuku()
            return
        }
        viewModelScope.launch {
            val installed = _state.value.apps.associateBy { it.packageName }
            val targets = profile.packages.mapNotNull { installed[it] }
            if (targets.isEmpty()) return@launch

            val pro = licenseStore.isPro.first()
            var protectedSet = _state.value.protectedPackages
            for (target in targets) {
                if (target.packageName in protectedSet) continue
                if (!pro && protectedSet.size >= LicenseStore.FREE_APP_LIMIT) {
                    onNeedsPro()
                    break
                }
                val before = gateway.readStandbyBucket(target.packageName)
                repo.add(target.packageName, target.label, now(), firstBucketCode = before.code)
                gateway.protect(target.packageName)
                repo.markHealthy(target.packageName, now())
                protectedSet = protectedSet + target.packageName
            }
            WatchdogService.start(app)
            _state.value = _state.value.copy(protectedPackages = protectedSet)
        }
    }

    companion object {
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = PinAliveDatabase.get(app)
                return AppPickerViewModel(
                    app = app,
                    inventory = AppInventory(app),
                    gateway = app.privilegedGateway,
                    repo = ProtectedAppsRepository(db.protectedAppDao(), db.watchdogLogDao()),
                    licenseStore = com.pinalive.core.license.LicenseStore(app),
                    now = System::currentTimeMillis,
                ) as T
            }
        }
    }
}
