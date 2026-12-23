package com.pinalive.core

import com.pinalive.core.command.CommandRunner
import com.pinalive.core.command.ShellExecutor
import com.pinalive.core.engine.KeepAliveEngine
import com.pinalive.domain.gateway.PrivilegedGateway
import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.Flow

/**
 * [PrivilegedGateway]'in executor-agnostik implementasyonu. Aynı CommandRunner+Engine
 * mantığı hem embedded-ADB hem Shizuku ile çalışır — fark sadece [ShellExecutor].
 * Mimari ödülü: mekanizma değişti (Shizuku→embedded) ama domain/UI hiç değişmedi.
 */
class PrivilegedGatewayImpl(
    shell: ShellExecutor,
    override val isAvailable: Flow<Boolean>,
    private val permissionCheck: suspend () -> Boolean,
) : PrivilegedGateway {

    private val runner = CommandRunner(shell)
    private val engine = KeepAliveEngine(runner, shell)

    override suspend fun hasPermission(): Boolean = permissionCheck()
    override suspend fun readStandbyBucket(packageName: String): StandbyBucket =
        runner.getStandbyBucket(packageName)
    override suspend fun isWhitelisted(packageName: String): Boolean =
        runner.isWhitelisted(packageName)
    override suspend fun protect(packageName: String): CommandResult = engine.protect(packageName)
    override suspend fun unprotect(packageName: String): CommandResult = engine.unprotect(packageName)
}
