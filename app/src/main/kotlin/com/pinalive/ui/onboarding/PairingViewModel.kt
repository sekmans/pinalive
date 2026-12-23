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
 * Embedded-ADB eşleştirme — manuel, güvenli, uyarısız. Kullanıcı kablosuz-debug'da çıkan
 * eşleştirme kodunu + portunu girer; app kendi içinden eşleşir ve bağlanır. Erişilebilirlik
 * izni YOK (Android'in korkutucu uyarısı + Play policy riski olmadan).
 */
class PairingViewModel(
    private val app: PinAliveApp,
    private val adb: EmbeddedAdbManager,
) : ViewModel() {

    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    /**
     * @param pairingPort eşleştirme dialog'undaki port
     * @param code eşleştirme dialog'undaki 6 haneli kod
     * @param connectPort kablosuz-debug ANA ekranındaki "IP adresi ve port"un portu (bağlantı için).
     *   Boşsa mDNS ile otomatik denenir (stok Android'de çalışır; HyperOS'ta port girilmeli).
     */
    fun pairAndConnect(pairingPort: String, code: String, connectPort: String) {
        val pPort = pairingPort.trim().toIntOrNull()
        val trimmedCode = code.trim()
        val cPort = connectPort.trim().toIntOrNull()
        if (pPort == null || trimmedCode.length < 6) {
            _state.value = PairingUiState(PairingStep.PAIRING, "Eşleştirme portunu ve 6 haneli kodu gir.")
            return
        }
        _state.value = PairingUiState(PairingStep.PAIRING, "Eşleştiriliyor…")
        viewModelScope.launch {
            val paired = adb.pairWireless(pPort, trimmedCode)
            if (!paired) {
                _state.value = PairingUiState(PairingStep.ERROR, "Eşleştirme başarısız — kodu ve portu kontrol et.")
                return@launch
            }
            Logger.i(LogTag.SHIZUKU, "pair ok → connect (port=$cPort)")
            _state.value = PairingUiState(PairingStep.CONNECTING, "Bağlanıyor…")
            // HyperOS'ta mDNS keşfi çalışmıyor → bağlantı portu verildiyse onunla bağlan
            val connected = if (cPort != null) {
                adb.connectWireless(cPort)
            } else {
                adb.autoConnectWireless(app, timeoutMs = 20_000)
            }
            _state.value = if (connected) {
                PairingUiState(PairingStep.DONE, "Bağlandı — koruma hazır.")
            } else {
                PairingUiState(PairingStep.ERROR, "Eşleşti ama bağlanılamadı. Bağlantı portunu kontrol et.")
            }
        }
    }

    /** Uygulama tekrar açıldığında zaten bağlı mı diye dener (pairing kalıcı). */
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
