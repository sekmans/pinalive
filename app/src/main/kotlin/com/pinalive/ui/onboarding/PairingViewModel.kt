package com.pinalive.ui.onboarding

import android.provider.Settings
import android.text.TextUtils
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.pinalive.PinAliveApp
import com.pinalive.core.adb.AdbPairingAccessibilityService
import com.pinalive.core.adb.EmbeddedAdbManager
import com.pinalive.core.adb.PairingAutoBridge
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PairingStep { INTRO, NEED_ACCESSIBILITY, WAITING_FOR_CODE, PAIRING, CONNECTING, DONE, ERROR }

data class PairingUiState(
    val step: PairingStep = PairingStep.INTRO,
    val message: String? = null,
)

/**
 * Embedded-ADB eşleştirme — OTOMATİK. Kullanıcı kod yazmaz: erişilebilirlik izni verince
 * (bir kez), "Eşleştirme koduyla eşleştir" dialog'u açılınca kod+port ekrandan otomatik
 * okunur (SMS-autofill benzeri) → app kendiliğinden eşleşir + bağlanır.
 */
class PairingViewModel(
    private val app: PinAliveApp,
    private val adb: EmbeddedAdbManager,
) : ViewModel() {

    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    /** "Otomatik bağlan" — erişilebilirlik yoksa izin iste; varsa dinlemeye geç. */
    fun startAuto() {
        if (!isAccessibilityEnabled()) {
            _state.value = PairingUiState(PairingStep.NEED_ACCESSIBILITY)
            return
        }
        PairingAutoBridge.arm { port, code -> pairAndConnect(port, code) }
        _state.value = PairingUiState(
            PairingStep.WAITING_FOR_CODE,
            "Kablosuz hata ayıklamayı aç → \"Eşleştirme koduyla cihaz eşleştir\"e dokun. Kodu biz otomatik alacağız.",
        )
    }

    /** AccessibilityService okuyunca otomatik çağrılır (veya manuel fallback). */
    fun pairAndConnect(port: Int, code: String) {
        _state.value = PairingUiState(PairingStep.PAIRING, "Eşleştiriliyor…")
        viewModelScope.launch {
            val paired = adb.pairWireless(port, code)
            if (!paired) {
                _state.value = PairingUiState(PairingStep.ERROR, "Eşleştirme başarısız — tekrar dene.")
                return@launch
            }
            Logger.i(LogTag.SHIZUKU, "pair ok → autoConnect")
            _state.value = PairingUiState(PairingStep.CONNECTING, "Bağlanıyor…")
            val connected = adb.autoConnectWireless(app, timeoutMs = 15_000)
            _state.value = if (connected) {
                PairingUiState(PairingStep.DONE, "Bağlandı — koruma hazır.")
            } else {
                PairingUiState(PairingStep.ERROR, "Eşleşti ama bağlanılamadı. Kablosuz hata ayıklama açık mı?")
            }
        }
    }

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

    fun accessibilitySettingsIntent() = Settings.ACTION_ACCESSIBILITY_SETTINGS

    private fun isAccessibilityEnabled(): Boolean {
        val expected = "${app.packageName}/${AdbPairingAccessibilityService::class.java.name}"
        val enabled = Settings.Secure.getString(
            app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }

    override fun onCleared() {
        PairingAutoBridge.disarm()
        super.onCleared()
    }

    companion object {
        fun factory(app: PinAliveApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PairingViewModel(app, app.embeddedAdb) as T
        }
    }
}
