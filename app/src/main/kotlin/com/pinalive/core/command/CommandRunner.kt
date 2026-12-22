package com.pinalive.core.command

import com.pinalive.core.log.Logger
import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket

/**
 * Ayrıcalıklı komut motoru. Plan altın kuralı: **yaz → readback → doğrula → logla.**
 * "Yazdım" asla yeterli değil; etki okunur. ROM istenen değeri ezerse yalan söylenmez.
 */
class CommandRunner(private val shell: ShellExecutor) {

    /** `am get-standby-bucket <pkg>` → StandbyBucket. */
    suspend fun getStandbyBucket(packageName: String): StandbyBucket {
        val out = shell.run("am get-standby-bucket $packageName")
        if (!out.available) return StandbyBucket.UNKNOWN
        return parseStandbyBucket(out.text)
    }

    /** Doze whitelist'te mi (persist eden kaldıraç). */
    suspend fun isWhitelisted(packageName: String): Boolean {
        val out = shell.run("dumpsys deviceidle whitelist")
        if (!out.available) return false
        return parseWhitelistContains(out.text, packageName)
    }

    /**
     * Bir komut çalıştır ve readback ile doğrula.
     * @param apply uygulama komutu
     * @param readbackBucket doğrulama: hedef bucket beklenir
     */
    suspend fun applyBucketVerified(
        packageName: String,
        target: StandbyBucket,
    ): CommandResult {
        val applyCmd = "am set-standby-bucket $packageName ${target.commandName()}"
        val applyOut = shell.run(applyCmd)
        if (!applyOut.available) {
            Logger.cmd(applyCmd, null, "Failed(shizuku-unavailable)")
            return CommandResult.Failed("shizuku-unavailable")
        }
        val actual = getStandbyBucket(packageName)
        val readback = "${actual.name}·${actual.code}"
        val result = when {
            actual == StandbyBucket.UNKNOWN ->
                CommandResult.Failed("readback-unknown")
            actual.isHealthy ->
                CommandResult.Applied(readback)
            // ROM daha kötü (daha yüksek kod) bir seviye dayattı → dürüstçe raporla
            actual.code > target.code ->
                CommandResult.RomOverrode("${target.name}·${target.code}", readback)
            else ->
                CommandResult.Applied(readback)
        }
        Logger.cmd(applyCmd, readback, result.resultLabel())
        return result
    }

    /** Doğrulamasız ham komut (whitelist/appops gibi; ayrı readback ile kontrol edilir). */
    suspend fun runRaw(command: String): Boolean {
        val out = shell.run(command)
        Logger.cmd(command, out.text.takeIf { it.isNotBlank() }, if (out.available) "ran" else "unavailable")
        return out.available
    }

    companion object {
        /** `am get-standby-bucket` çıktısını parse et. Beklenen: tek satır sayı (ör. "40"). */
        fun parseStandbyBucket(raw: String): StandbyBucket {
            val code = raw.trim().lineSequence()
                .map { it.trim() }
                .firstOrNull { it.toIntOrNull() != null }
                ?.toIntOrNull()
                ?: return StandbyBucket.UNKNOWN
            return StandbyBucket.fromCode(code)
        }

        /** `dumpsys deviceidle whitelist` çıktısında paket var mı. */
        fun parseWhitelistContains(raw: String, packageName: String): Boolean =
            raw.lineSequence().any { line ->
                // Satır formatı: "system,com.whatsapp,10283" veya "user,com.whatsapp,10283"
                line.split(',').getOrNull(1)?.trim() == packageName || line.trim().endsWith(packageName)
            }
    }
}

private fun StandbyBucket.commandName(): String = when (this) {
    StandbyBucket.EXEMPTED, StandbyBucket.ACTIVE -> "active"
    StandbyBucket.WORKING_SET -> "working_set"
    StandbyBucket.FREQUENT -> "frequent"
    StandbyBucket.RARE -> "rare"
    StandbyBucket.RESTRICTED -> "restricted"
    else -> "active"
}

private fun CommandResult.resultLabel(): String = when (this) {
    is CommandResult.Applied -> "Applied"
    is CommandResult.RomOverrode -> "RomOverrode"
    is CommandResult.Failed -> "Failed(${reason})"
}
