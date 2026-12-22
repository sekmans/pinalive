package com.pinalive.ui.pro

import android.annotation.SuppressLint
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.BuildConfig
import com.pinalive.PinAliveApp
import com.pinalive.core.license.LicenseClient
import com.pinalive.core.license.LicenseResult
import com.pinalive.core.license.LicenseStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProUiState(
    val verifying: Boolean = false,
    val isPro: Boolean = false,
    val message: String? = null,
)

class ProViewModel(
    private val client: LicenseClient,
    private val store: LicenseStore,
    private val deviceId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ProUiState())
    val state: StateFlow<ProUiState> = _state.asStateFlow()

    fun verify(key: String) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            _state.value = _state.value.copy(message = "Lütfen lisans anahtarını gir.")
            return
        }
        _state.value = _state.value.copy(verifying = true, message = null)
        viewModelScope.launch {
            when (val result = client.verify(trimmed, deviceId)) {
                is LicenseResult.Valid -> {
                    store.setPro(trimmed, result.tier)
                    _state.value = ProUiState(isPro = true, message = "Pro etkin — teşekkürler!")
                }
                is LicenseResult.Invalid -> {
                    _state.value = ProUiState(message = reasonText(result.reason))
                }
                LicenseResult.NetworkError -> {
                    _state.value = ProUiState(message = "Bağlantı sorunu — tekrar dene.")
                }
            }
        }
    }

    private fun reasonText(reason: String): String = when (reason) {
        "not_found" -> "Anahtar bulunamadı."
        "device_mismatch" -> "Bu anahtar başka bir cihaza bağlı."
        "refunded", "disabled" -> "Anahtar artık geçerli değil."
        else -> "Anahtar doğrulanamadı ($reason)."
    }

    companion object {
        @SuppressLint("HardwareIds")
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val deviceId = Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID)
                    ?: "unknown"
                return ProViewModel(
                    client = LicenseClient(BuildConfig.LICENSE_API),
                    store = LicenseStore(app),
                    deviceId = deviceId,
                ) as T
            }
        }
    }
}
