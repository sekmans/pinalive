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
import kotlinx.coroutines.delay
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

/** "Uygula/Koru" sırasında çalışıyor-hissi + başarı (Apple-tarzı geri bildirim). */
data class ApplyProgress(
    val active: Boolean = false,
    val total: Int = 0,
    val done: Int = 0,
    val currentLabel: String = "",
    val finished: Boolean = false,
    val successCount: Int = 0,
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

    private val _progress = MutableStateFlow(ApplyProgress())
    val progress: StateFlow<ApplyProgress> = _progress.asStateFlow()

    fun dismissProgress() { _progress.value = ApplyProgress() }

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
                shizukuAlive = app.embeddedAdb.connected(),
                loading = false,
            )
        }
    }

    /**
     * Korumaya al. Shizuku yoksa [onNeedsShizuku]; ücretsiz sınır dolduysa [onNeedsPro].
     */
    fun protect(target: InstalledApp, onNeedsShizuku: () -> Unit, onNeedsPro: () -> Unit = {}) {
        if (!app.embeddedAdb.connected()) {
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
            runWithProgress(listOf(target))
        }
    }

    /** Hazır profili uygula: profildeki KURULU paketleri korumaya al (limit kontrollü). */
    fun applyProfile(
        profile: com.pinalive.domain.Profile,
        onNeedsShizuku: () -> Unit,
        onNeedsPro: () -> Unit = {},
    ) {
        if (!app.embeddedAdb.connected()) {
            onNeedsShizuku()
            return
        }
        viewModelScope.launch {
            val installed = _state.value.apps.associateBy { it.packageName }
            val alreadyProtected = _state.value.protectedPackages
            val targets = profile.packages.mapNotNull { installed[it] }
                .filter { it.packageName !in alreadyProtected }
            if (targets.isEmpty()) return@launch

            val pro = licenseStore.isPro.first()
            if (!pro && alreadyProtected.size + targets.size > LicenseStore.FREE_APP_LIMIT) {
                onNeedsPro()
                return@launch
            }
            runWithProgress(targets)
        }
    }

    /** Korumayı uygular + çalışıyor-hissi/başarı geri bildirimi (Apple-tarzı). */
    private suspend fun runWithProgress(targets: List<InstalledApp>) {
        _progress.value = ApplyProgress(active = true, total = targets.size)
        var protectedSet = _state.value.protectedPackages
        var success = 0
        try {
            for (target in targets) {
                // Bağlantı ortada koparsa takılma — kalanları geç, kullanıcıyı bekletme
                if (!app.embeddedAdb.connected()) break
                _progress.value = _progress.value.copy(currentLabel = target.label)
                runCatching {
                    val before = gateway.readStandbyBucket(target.packageName)
                    repo.add(target.packageName, target.label, now(), firstBucketCode = before.code)
                    val result = gateway.protect(target.packageName)
                    repo.markHealthy(target.packageName, now())
                    protectedSet = protectedSet + target.packageName
                    if (result.isSuccess) success++
                }
                _progress.value = _progress.value.copy(done = _progress.value.done + 1)
                delay(MIN_STEP_MS) // her adım görünür olsun ("çalışıyor" hissi)
            }
            WatchdogService.start(app)
            _state.value = _state.value.copy(protectedPackages = protectedSet)
        } finally {
            // Ne olursa olsun progress tamamlanır — kullanıcı asla "uygulanıyor"da takılmaz
            _progress.value = _progress.value.copy(finished = true, successCount = success)
        }
    }

    companion object {
        private const val MIN_STEP_MS = 450L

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
