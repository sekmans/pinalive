package com.pinalive.core.shizuku

import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * P0 smoke test — sahte gateway üzerinden çekirdek sözleşme (DoD: sahte gateway'le bir test geçiyor).
 * Gerçek Shizuku gerektirmez; domain sözleşmesini doğrular.
 */
class FakePrivilegedGatewayTest {

    @Test
    fun `protect bir app'i EXEMPTED'e ceker ve whitelist'e alir`() = runTest {
        val gw = FakePrivilegedGateway()
        val result = gw.protect("com.whatsapp")

        assertInstanceOf(CommandResult.Applied::class.java, result)
        assertEquals(StandbyBucket.EXEMPTED, gw.readStandbyBucket("com.whatsapp"))
        assertTrue(gw.isWhitelisted("com.whatsapp"))
    }

    @Test
    fun `ROM override durumu durustce raporlanir (yalan soylemez)`() = runTest {
        val gw = FakePrivilegedGateway(overridePackages = setOf("com.instagram.android"))
        val result = gw.protect("com.instagram.android")

        assertInstanceOf(CommandResult.RomOverrode::class.java, result)
        val over = result as CommandResult.RomOverrode
        assertEquals("WORKING_SET·20", over.actual)
    }

    @Test
    fun `shizuku yoksa protect basarisiz olur`() = runTest {
        val gw = FakePrivilegedGateway(available = false)
        val result = gw.protect("com.whatsapp")

        assertInstanceOf(CommandResult.Failed::class.java, result)
        assertFalse(result.isSuccess)
    }

    @Test
    fun `unprotect korumayi geri alir (rollback)`() = runTest {
        val gw = FakePrivilegedGateway()
        gw.protect("com.telegram.messenger")
        gw.unprotect("com.telegram.messenger")

        assertEquals(StandbyBucket.RARE, gw.readStandbyBucket("com.telegram.messenger"))
        assertFalse(gw.isWhitelisted("com.telegram.messenger"))
    }

    @Test
    fun `StandbyBucket fromCode dogru eslesir`() {
        assertEquals(StandbyBucket.EXEMPTED, StandbyBucket.fromCode(5))
        assertEquals(StandbyBucket.RARE, StandbyBucket.fromCode(40))
        assertEquals(StandbyBucket.UNKNOWN, StandbyBucket.fromCode(999))
        assertTrue(StandbyBucket.ACTIVE.isHealthy)
        assertFalse(StandbyBucket.RARE.isHealthy)
    }
}
