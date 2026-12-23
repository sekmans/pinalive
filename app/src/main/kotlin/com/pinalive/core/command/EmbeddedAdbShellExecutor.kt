package com.pinalive.core.command

import com.pinalive.core.adb.EmbeddedAdbManager

/**
 * [ShellExecutor]'ın embedded-ADB (libadb-android) implementasyonu.
 *
 * Mimari ödülü: CommandRunner/KeepAliveEngine/Gateway hiç değişmeden embedded-ADB'ye geçiyor —
 * tek fark bu ShellExecutor. Shizuku yerine app kendi ADB istemcisiyle çalışır.
 */
class EmbeddedAdbShellExecutor(private val adb: EmbeddedAdbManager) : ShellExecutor {

    override suspend fun run(command: String): ShellOutput {
        if (!adb.connected()) return ShellOutput(text = "", available = false)
        val output = adb.exec(command)
        return if (output == null) {
            ShellOutput(text = "", available = false)
        } else {
            ShellOutput(text = output, available = true)
        }
    }
}
