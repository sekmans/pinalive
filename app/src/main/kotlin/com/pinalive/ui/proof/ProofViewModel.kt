package com.pinalive.ui.proof

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.PinAliveApp
import com.pinalive.data.ProtectedAppsRepository
import com.pinalive.data.db.PinAliveDatabase
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.ProtectionProof
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProofViewModel(
    private val gateway: PrivilegedGateway,
    private val repo: ProtectedAppsRepository,
) : ViewModel() {

    private val _proof = MutableStateFlow<ProtectionProof?>(null)
    val proof: StateFlow<ProtectionProof?> = _proof.asStateFlow()

    /** Korumayı kaldır (rollback, blocker #5): whitelist'ten çıkar + bucket'ı sisteme bırak + listeden sil. */
    fun unprotect(packageName: String, onDone: () -> Unit) {
        viewModelScope.launch {
            gateway.unprotect(packageName)
            repo.remove(packageName)
            onDone()
        }
    }

    fun load(packageName: String) {
        viewModelScope.launch {
            val entity = repo.getByPackage(packageName) ?: return@launch
            val after = gateway.readStandbyBucket(packageName)
            val whitelisted = gateway.isWhitelisted(packageName)
            _proof.value = ProtectionProof(
                packageName = packageName,
                label = entity.label,
                beforeBucket = entity.firstBucketCode?.let { StandbyBucket.fromCode(it) } ?: StandbyBucket.UNKNOWN,
                afterBucket = after,
                whitelisted = whitelisted,
                timesReapplied = entity.timesReapplied,
                appliedCommands = listOf(
                    "deviceidle whitelist +$packageName",
                    "am set-standby-bucket $packageName active",
                    "appops RUN_ANY_IN_BACKGROUND allow",
                ),
            )
        }
    }

    companion object {
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = PinAliveDatabase.get(app)
                return ProofViewModel(
                    gateway = app.privilegedGateway,
                    repo = ProtectedAppsRepository(db.protectedAppDao(), db.watchdogLogDao()),
                ) as T
            }
        }
    }
}
