package com.pinalive.core.command

import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CommandRunnerTest {

    // ---- saf parse (companion) ----

    @Test
    fun `parseStandbyBucket duz sayiyi cozer`() {
        assertEquals(StandbyBucket.RARE, CommandRunner.parseStandbyBucket("40"))
        assertEquals(StandbyBucket.EXEMPTED, CommandRunner.parseStandbyBucket(" 5 \n"))
        assertEquals(StandbyBucket.ACTIVE, CommandRunner.parseStandbyBucket("10"))
    }

    @Test
    fun `parseStandbyBucket gurultulu ciktidan sayiyi bulur`() {
        assertEquals(StandbyBucket.RARE, CommandRunner.parseStandbyBucket("standby bucket:\n40\n"))
    }

    @Test
    fun `parseStandbyBucket gecersizde UNKNOWN`() {
        assertEquals(StandbyBucket.UNKNOWN, CommandRunner.parseStandbyBucket(""))
        assertEquals(StandbyBucket.UNKNOWN, CommandRunner.parseStandbyBucket("error: not found"))
    }

    @Test
    fun `parseWhitelistContains csv formatini tanir`() {
        val out = "system,com.android.vending,10045\nuser,com.whatsapp,10283"
        assertTrue(CommandRunner.parseWhitelistContains(out, "com.whatsapp"))
        assertFalse(CommandRunner.parseWhitelistContains(out, "com.instagram.android"))
    }

    // ---- davranış (fake shell) ----

    @Test
    fun `applyBucketVerified basarili readback Applied`() = runTest {
        val shell = FakeShellExecutor { cmd ->
            if (cmd.startsWith("am get-standby-bucket")) "10" else ""
        }
        val runner = CommandRunner(shell)
        val result = runner.applyBucketVerified("com.whatsapp", StandbyBucket.ACTIVE)

        assertInstanceOf(CommandResult.Applied::class.java, result)
        assertTrue(shell.executed.any { it.contains("set-standby-bucket com.whatsapp active") })
    }

    @Test
    fun `applyBucketVerified ROM daha kotu verince RomOverrode (durustluk)`() = runTest {
        // İstenen active(10) ama readback RARE(40) → ROM ezdi
        val shell = FakeShellExecutor { cmd ->
            if (cmd.startsWith("am get-standby-bucket")) "40" else ""
        }
        val runner = CommandRunner(shell)
        val result = runner.applyBucketVerified("com.instagram.android", StandbyBucket.ACTIVE)

        assertInstanceOf(CommandResult.RomOverrode::class.java, result)
        assertEquals("RARE·40", (result as CommandResult.RomOverrode).actual)
    }

    @Test
    fun `shizuku yoksa applyBucketVerified Failed`() = runTest {
        val shell = FakeShellExecutor(available = false)
        val runner = CommandRunner(shell)
        val result = runner.applyBucketVerified("com.whatsapp", StandbyBucket.ACTIVE)

        assertInstanceOf(CommandResult.Failed::class.java, result)
    }
}
