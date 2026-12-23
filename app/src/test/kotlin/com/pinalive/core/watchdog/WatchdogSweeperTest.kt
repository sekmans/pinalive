package com.pinalive.core.watchdog

import com.pinalive.core.shizuku.FakePrivilegedGateway
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Sahte SweepStore — bellekte korunan paketler + günlük olay sayacı. */
private class FakeSweepStore(private val packages: List<String>) : SweepStore {
    val healthy = mutableListOf<String>()
    val events = mutableListOf<String>()
    override suspend fun protectedPackages(): List<String> = packages
    override suspend fun markHealthy(packageName: String, now: Long) { healthy += packageName }
    override suspend fun logSweep(fixedCount: Int, now: Long) { events += "sweep:$fixedCount" }
    override suspend fun logDriftFixed(packageName: String, now: Long) { events += "fixed:$packageName" }
    override suspend fun logRomOverride(packageName: String, actual: String, now: Long) { events += "override:$packageName" }
    override suspend fun logShizukuLost(now: Long) { events += "lost" }
}

class WatchdogSweeperTest {

    @Test
    fun `saglikli app'ler dokunulmadan healthy isaretlenir`() = runTest {
        val gw = FakePrivilegedGateway().apply {
            // ikisini de önceden koru → EXEMPTED
            protect("com.whatsapp"); protect("com.telegram.messenger")
        }
        val store = FakeSweepStore(listOf("com.whatsapp", "com.telegram.messenger"))
        val result = WatchdogSweeper(gw, store) { 1000L }.sweep()

        assertInstanceOf(SweepResult.Done::class.java, result)
        result as SweepResult.Done
        assertEquals(2, result.checked)
        assertEquals(0, result.fixed) // drift yok
        assertTrue(store.healthy.containsAll(listOf("com.whatsapp", "com.telegram.messenger")))
    }

    @Test
    fun `drift eden app yeniden pinlenir ve gunlukte fixed`() = runTest {
        val gw = FakePrivilegedGateway().apply { protect("com.whatsapp") }
        gw.simulateDrift("com.whatsapp") // RARE'a düştü
        val store = FakeSweepStore(listOf("com.whatsapp"))
        val result = WatchdogSweeper(gw, store) { 1000L }.sweep()

        result as SweepResult.Done
        assertEquals(1, result.fixed)
        assertTrue(store.events.any { it == "fixed:com.whatsapp" })
    }

    @Test
    fun `ROM override driftte override sayilir, fixed degil`() = runTest {
        val gw = FakePrivilegedGateway(overridePackages = setOf("com.instagram.android"))
        gw.simulateDrift("com.instagram.android")
        val store = FakeSweepStore(listOf("com.instagram.android"))
        val result = WatchdogSweeper(gw, store) { 1000L }.sweep()

        result as SweepResult.Done
        assertEquals(0, result.fixed)
        assertEquals(1, result.overrides)
        assertTrue(store.events.any { it.startsWith("override:") })
    }

    @Test
    fun `shizuku yoksa sweep atlanir, hicbir komut denenmez`() = runTest {
        val gw = FakePrivilegedGateway(permission = false)
        val store = FakeSweepStore(listOf("com.whatsapp"))
        val result = WatchdogSweeper(gw, store) { 1000L }.sweep()

        assertInstanceOf(SweepResult.ShizukuUnavailable::class.java, result)
        assertTrue(store.healthy.isEmpty()) // hiçbir komut denenmedi
        // Bağlantı-yok durumu günlüğe spam yazılmaz (üst bildirim/ana ekran gösterir)
    }
}
