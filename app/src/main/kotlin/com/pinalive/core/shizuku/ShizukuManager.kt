package com.pinalive.core.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

/**
 * Shizuku bağlantısını yönetir: binder yaşam döngüsü, izin, UserService bind.
 *
 * Kritik gerçek (plan): non-root Shizuku **reboot'ta ölür** → [isAvailable] false olur,
 * üst katman kullanıcıyı yeniden-aktive için uyarır. Her komut [isAvailable] gate'inden geçer.
 */
class ShizukuManager(private val appContext: Context) {

    private val _available = MutableStateFlow(false)
    val isAvailable: StateFlow<Boolean> = _available.asStateFlow()

    @Volatile
    private var userService: IUserService? = null

    private val onBinderReceived = Shizuku.OnBinderReceivedListener {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        _available.value = alive
        Logger.i(LogTag.SHIZUKU, "binder alındı · alive=$alive")
    }

    private val onBinderDead = Shizuku.OnBinderDeadListener {
        _available.value = false
        userService = null
        Logger.w(LogTag.SHIZUKU, "binder öldü (reboot/wifi?) — yeniden-aktive gerek")
    }

    /** Application.onCreate'te çağrılır. */
    fun init() {
        Shizuku.addBinderReceivedListenerSticky(onBinderReceived)
        Shizuku.addBinderDeadListener(onBinderDead)
        _available.value = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
    }

    fun hasPermission(): Boolean = runCatching {
        Shizuku.pingBinder() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun shouldShowRationale(): Boolean =
        runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)

    fun requestPermission(requestCode: Int) {
        runCatching { Shizuku.requestPermission(requestCode) }
            .onFailure { Logger.e(LogTag.SHIZUKU, "izin istenemedi", it) }
    }

    /** Ayrıcalıklı komut çalıştır. Shizuku yoksa/izin yoksa null (çağıran gate uygular). */
    suspend fun exec(command: String): String? {
        if (!hasPermission()) {
            Logger.w(LogTag.SHIZUKU, "exec reddedildi: izin/binder yok")
            return null
        }
        val service = ensureService() ?: return null
        return runCatching { service.exec(command) }
            .onFailure { Logger.e(LogTag.SHIZUKU, "exec hatası: $command", it) }
            .getOrNull()
    }

    private suspend fun ensureService(): IUserService? {
        userService?.let { return it }
        return bindUserService()
    }

    private suspend fun bindUserService(): IUserService? =
        suspendCancellableCoroutine { cont ->
            val args = Shizuku.UserServiceArgs(
                ComponentName(appContext.packageName, PinAliveUserService::class.java.name),
            )
                .daemon(false)
                .processNameSuffix("priv")
                .version(SERVICE_VERSION)

            val connection = object : ServiceConnection {
                override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                    val svc = if (binder != null && binder.pingBinder()) {
                        IUserService.Stub.asInterface(binder)
                    } else {
                        null
                    }
                    userService = svc
                    Logger.i(LogTag.SHIZUKU, "UserService bağlandı=${svc != null}")
                    if (cont.isActive) cont.resume(svc)
                }

                override fun onServiceDisconnected(name: ComponentName?) {
                    userService = null
                    Logger.w(LogTag.SHIZUKU, "UserService koptu")
                }
            }

            runCatching { Shizuku.bindUserService(args, connection) }
                .onFailure {
                    Logger.e(LogTag.SHIZUKU, "bindUserService başarısız", it)
                    if (cont.isActive) cont.resume(null)
                }
        }

    companion object {
        const val SERVICE_VERSION = 1
    }
}
