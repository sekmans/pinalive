package com.pinalive.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.PinAliveApp
import com.pinalive.core.adb.EmbeddedAdbManager
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PairingStep { INTRO, PAIRING, CONNECTING, DONE, ERROR }

data class PairingUiState(
    val step: PairingStep = PairingStep.INTRO,
    val message: String? = null,
)

/**
 * Embedded-ADB eşleştirme akışı. Kullanıcı kablosuz-debug'ı açar, eşleştirme ekranından
 * kod + port okur → app pairWireless + autoConnect yapar. Ayrı Shizuku app'i YOK.
 */
class PairingViewModel(
    private val app: PinAliveApp,
    private val adb: EmbeddedAdbManager,
) : ViewModel() {

    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    fun pairAndConnect(pairingPort: String, pairingCode: String) {
        val port = pairingPort.trim().toIntOrNull()
        val code = pairingCode.trim()
        if (port == null || code.length < 6) {
            _state.value = PairingUiState(PairingStep.PAIRING, "Port ve 6 haneli eşleştirme kodunu gir.")
            return
        }
        _state.value = PairingUiState(PairingStep.PAIRING, "Eşleştiriliyor…")
        viewModelScope.launch {
            val paired = adb.pairWireless(port, code)
            if (!paired) {
                _state.value = PairingUiState(PairingStep.ERROR, "Eşleştirme başarısız — kod/port'u kontrol et.")
                return@launch
            }
            Logger.i(LogTag.SHIZUKU, "pair ok, autoConnect deneniyor")
            _state.value = PairingUiState(PairingStep.CONNECTING, "Bağlanıyor…")
            // mDNS ile bağlantı portunu keşfedip bağlan (eşleştirme portundan farklı)
            val connected = adb.autoConnectWireless(app, timeoutMs = 15_000)
            _state.value = if (connected) {
                PairingUiState(PairingStep.DONE, "Bağlandı — koruma hazır.")
            } else {
                PairingUiState(PairingStep.ERROR, "Eşleşti ama bağlanılamadı. Kablosuz hata ayıklama açık mı?")
            }
        }
    }

    /** Uygulama yeniden açıldığında zaten bağlı mı diye dene (pairing kalıcı). */
    fun tryReconnect() {
        if (adb.connected()) {
            _state.value = PairingUiState(PairingStep.DONE)
            return
        }
        viewModelScope.launch {
            if (adb.autoConnectWireless(app, timeoutMs = 8_000)) {
                _state.value = PairingUiState(PairingStep.DONE)
            }
        }
    }

    companion object {
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PairingViewModel(app, app.embeddedAdb) as T
        }
    }
}
