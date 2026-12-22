package com.pinalive.core.shizuku

import kotlin.system.exitProcess

/**
 * Ayrıcalıklı UserService — Shizuku tarafından ayrı bir process'te, **uid 2000 (shell)**
 * kimliğiyle başlatılır. Buradaki `exec` ADB shell ile aynı yetkiye sahiptir:
 * `am set-standby-bucket`, `cmd deviceidle`, `appops set` vb. çalıştırabilir.
 *
 * Not: `Shizuku.newProcess` deprecated olduğu için (plan) komutları bu uzun-ömürlü
 * UserService içinden Runtime.exec ile sürüyoruz — her komutta yeni process spawn yok.
 */
class PinAliveUserService : IUserService.Stub {

    // Shizuku no-arg constructor ile örnekler.
    @Suppress("unused")
    constructor()

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            process.waitFor()
            buildString {
                append(stdout)
                if (stderr.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(stderr)
                }
            }.trim()
        } catch (t: Throwable) {
            "$EXEC_ERROR_PREFIX${t.message}"
        }
    }

    companion object {
        const val EXEC_ERROR_PREFIX = "pinalive-exec-error: "
    }
}
