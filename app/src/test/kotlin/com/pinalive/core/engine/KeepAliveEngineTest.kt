package com.pinalive.core.engine

import com.pinalive.core.command.CommandRunner
import com.pinalive.core.command.FakeShellExecutor
import com.pinalive.domain.model.CommandResult
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeepAliveEngineTest {

    private fun engineWithBucket(readbackBucket: String): Pair<KeepAliveEngine, FakeShellExecutor> {
        val shell = FakeShellExecutor { cmd ->
            when {
                cmd.startsWith("am get-standby-bucket") -> readbackBucket
                cmd.startsWith("cmd appops get") -> "allow"
                cmd.contains("deviceidle whitelist") &&
                    !cmd.contains("+") && !cmd.contains("-") -> "user,com.whatsapp,10283"
                else -> ""
            }
        }
        return KeepAliveEngine(CommandRunner(shell), shell) to shell
    }

    @Test
    fun `protect tum koruma komutlarini calistirir`() = runTest {
        val (engine, shell) = engineWithBucket("10")
        val result = engine.protect("com.whatsapp")

        assertInstanceOf(CommandResult.Applied::class.java, result)
        // Plan komut seti uygulandı mı
        assertTrue(shell.executed.any { it.contains("deviceidle whitelist +com.whatsapp") })
        assertTrue(shell.executed.any { it.contains("RUN_ANY_IN_BACKGROUND allow") })
        assertTrue(shell.executed.any { it.contains("set-standby-bucket com.whatsapp active") })
        assertTrue(shell.executed.any { it.contains("package unstop") })
        assertTrue(shell.executed.any { it.contains("max_phantom_processes") })
        // Phenotype koruması bucket değerinden ÖNCE sync'i kapatmalı (blocker #4)
        assertTrue(shell.executed.any { it.contains("set_sync_disabled_for_tests persistent") })
        assertTrue(shell.executed.any { it.contains("appops set com.whatsapp 10008 allow") })
    }

    @Test
    fun `protect idempotent — iki kez calismak sorun degil`() = runTest {
        val (engine, _) = engineWithBucket("5")
        val r1 = engine.protect("com.telegram.messenger")
        val r2 = engine.protect("com.telegram.messenger")

        assertInstanceOf(CommandResult.Applied::class.java, r1)
        assertInstanceOf(CommandResult.Applied::class.java, r2)
    }

    @Test
    fun `ROM override protect sonucunda durustce raporlanir`() = runTest {
        val (engine, _) = engineWithBucket("40") // readback hep RARE → ROM ezdi
        val result = engine.protect("com.instagram.android")

        assertInstanceOf(CommandResult.RomOverrode::class.java, result)
    }

    @Test
    fun `unprotect whitelist'ten cikarir ve bucket'i birakir`() = runTest {
        val (engine, shell) = engineWithBucket("40")
        engine.unprotect("com.whatsapp")

        assertTrue(shell.executed.any { it.contains("deviceidle whitelist -com.whatsapp") })
        assertTrue(shell.executed.any { it.contains("RUN_ANY_IN_BACKGROUND default") })
    }
}
