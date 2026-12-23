package com.pinalive.core.adb

import android.content.Context
import android.os.Build
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.AdbStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.PrivateKey
import java.security.cert.Certificate

/**
 * Embedded ADB (libadb-android) — ayrı Shizuku app'ine gerek kalmadan, app kendi içindeki
 * ADB istemcisiyle telefonun KENDİ kablosuz-debug daemon'ına (localhost) bağlanıp shell çalıştırır.
 *
 * Kazanım (araştırma): ikinci app indirtme yok + MIUI'de wireless-debug Mi-hesabı istemiyor.
 * Sınır: ilk pairing kullanıcı adımı kaçınılmaz (OS güvenliği).
 */
class EmbeddedAdbManager private constructor(
    private val keyStore: AdbKeyStore,
) : AbsAdbConnectionManager() {

    private val _available = MutableStateFlow(false)

    /** Ayrıcalıklı kanal (embedded ADB bağlantısı) canlı mı. */
    val isAvailable: StateFlow<Boolean> = _available.asStateFlow()

    init {
        api = Build.VERSION.SDK_INT
    }

    override fun getPrivateKey(): PrivateKey = keyStore.privateKey
    override fun getCertificate(): Certificate = keyStore.certificate
    override fun getDeviceName(): String = "pinalive"

    /** Bağlı mı (base'in izlediği durum). */
    fun connected(): Boolean = runCatching { isConnected }.getOrDefault(false)

    private fun refreshAvailability() {
        _available.value = connected()
    }

    /** Kablosuz-debug eşleştirme (bir kez). [port] ve [code] eşleştirme ekranından. */
    suspend fun pairWireless(port: Int, code: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { pair(port, code) }
            .onFailure { Logger.e(LogTag.SHIZUKU, "adb pair hatası", it) }
            .getOrDefault(false)
    }

    /** Daemon'a bağlan. [port] = kablosuz-debug bağlantı portu (eşleştirme portundan farklı). */
    suspend fun connectWireless(port: Int): Boolean = withContext(Dispatchers.IO) {
        runCatching { connect(port) }
            .onFailure { Logger.e(LogTag.SHIZUKU, "adb connect hatası", it) }
            .getOrDefault(false)
            .also { refreshAvailability() }
    }

    /** mDNS ile portu otomatik keşfedip bağlan (Android 11+). */
    suspend fun autoConnectWireless(context: Context, timeoutMs: Long = 10_000): Boolean =
        withContext(Dispatchers.IO) {
            runCatching { autoConnect(context, timeoutMs) }
                .onFailure { Logger.w(LogTag.SHIZUKU, "autoConnect başarısız: ${it.message}") }
                .getOrDefault(false)
                .also { refreshAvailability() }
        }

    /**
     * Bir shell komutu çalıştır, birleşik çıktıyı döndür.
     * Not: libadb AdbStream komut bitince "Stream closed" IOException atar — bu EOF demektir,
     * o ana kadar okunan çıktı geçerlidir (hata değil).
     */
    suspend fun exec(command: String): String? = withContext(Dispatchers.IO) {
        if (!connected()) return@withContext null
        // Bağlantı sessizce koparsa read() sonsuza bloke olabilir → her komuta katı zaman sınırı.
        withTimeoutOrNull(EXEC_TIMEOUT_MS) {
            runCatching {
                val stream: AdbStream = openStream("shell:$command")
                val out = StringBuilder()
                val input = stream.openInputStream()
                val buffer = ByteArray(BUFFER_SIZE)
                try {
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.append(String(buffer, 0, n))
                    }
                } catch (_: java.io.IOException) {
                    // "Stream closed" = komut tamamlandı; okunan çıktı geçerli
                }
                runCatching { stream.close() }
                out.toString().trim()
            }.onFailure { Logger.e(LogTag.COMMAND, "adb exec hatası: $command", it) }
                .getOrNull()
        }
    }

    fun closeConnection() {
        runCatching { close() }
        refreshAvailability()
    }

    companion object {
        private const val BUFFER_SIZE = 4096
        private const val EXEC_TIMEOUT_MS = 6_000L // komut başına katı sınır (takılmayı önler)

        @Volatile
        private var instance: EmbeddedAdbManager? = null

        fun get(context: Context): EmbeddedAdbManager =
            instance ?: synchronized(this) {
                instance ?: EmbeddedAdbManager(AdbKeyStore(context.filesDir)).also { instance = it }
            }
    }
}
