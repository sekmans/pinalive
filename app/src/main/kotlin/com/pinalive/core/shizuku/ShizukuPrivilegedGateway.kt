package com.pinalive.core.shizuku

import com.pinalive.core.command.CommandRunner
import com.pinalive.core.command.ShizukuShellExecutor
import com.pinalive.core.engine.KeepAliveEngine
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.Flow

/**
 * [PrivilegedGateway]'in gerçek Shizuku implementasyonu — ShizukuManager + CommandRunner + Engine
 * bileşenlerini birleştirir. domain yalnızca interface'i görür.
 */
class ShizukuPrivilegedGateway(
    private val shizuku: ShizukuManager,
) : PrivilegedGateway {

    private val shell = ShizukuShellExecutor(shizuku)
    private val runner = CommandRunner(shell)
    private val engine = KeepAliveEngine(runner, shell)

    override val isAvailable: Flow<Boolean> = shizuku.isAvailable

    override suspend fun hasPermission(): Boolean = shizuku.hasPermission()

    override suspend fun readStandbyBucket(packageName: String): StandbyBucket =
        runner.getStandbyBucket(packageName)

    override suspend fun isWhitelisted(packageName: String): Boolean =
        runner.isWhitelisted(packageName)

    override suspend fun protect(packageName: String): CommandResult =
        engine.protect(packageName)

    override suspend fun unprotect(packageName: String): CommandResult =
        engine.unprotect(packageName)
}
