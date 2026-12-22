package com.pinalive.core.shizuku

import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sahte ayrıcalıklı gateway — gerçek Shizuku olmadan domain/UI test ve preview için.
 * Bellekte bir bucket haritası tutar; protect() değerleri EXEMPTED'e çeker.
 *
 * ROM-override davranışını simüle edebilir: [overridePackages] içindeki paketler
 * istenen EXEMPTED yerine WORKING_SET'e "düşürülür" → dürüstlük teşhiri test edilir.
 */
class FakePrivilegedGateway(
    available: Boolean = true,
    private val permission: Boolean = true,
    private val overridePackages: Set<String> = emptySet(),
) : PrivilegedGateway {

    private val availableFlow = MutableStateFlow(available)
    private val buckets = mutableMapOf<String, StandbyBucket>()
    private val whitelist = mutableSetOf<String>()

    override val isAvailable: Flow<Boolean> = availableFlow.asStateFlow()

    fun setAvailable(value: Boolean) {
        availableFlow.value = value
    }

    override suspend fun hasPermission(): Boolean = permission

    override suspend fun readStandbyBucket(packageName: String): StandbyBucket =
        buckets[packageName] ?: StandbyBucket.RARE

    override suspend fun isWhitelisted(packageName: String): Boolean =
        packageName in whitelist

    override suspend fun protect(packageName: String): CommandResult {
        if (!availableFlow.value) return CommandResult.Failed("shizuku-unavailable")
        whitelist += packageName
        return if (packageName in overridePackages) {
            buckets[packageName] = StandbyBucket.WORKING_SET
            CommandResult.RomOverrode(requested = "ACTIVE·10", actual = "WORKING_SET·20")
                .also { Logger.cmd("protect $packageName", "WORKING_SET·20", "RomOverrode") }
        } else {
            buckets[packageName] = StandbyBucket.EXEMPTED
            CommandResult.Applied(readback = "EXEMPTED·5")
                .also { Logger.cmd("protect $packageName", "EXEMPTED·5", "Applied") }
        }
    }

    override suspend fun unprotect(packageName: String): CommandResult {
        whitelist -= packageName
        buckets[packageName] = StandbyBucket.RARE
        Logger.cmd("unprotect $packageName", "RARE·40", "Applied")
        return CommandResult.Applied(readback = "RARE·40")
    }

    /** Test yardımcısı: watchdog drift senaryosu — bir app'i elle RARE'a düşür. */
    fun simulateDrift(packageName: String) {
        buckets[packageName] = StandbyBucket.RARE
        Logger.d(LogTag.WATCHDOG, "drift simüle: $packageName → RARE")
    }
}
