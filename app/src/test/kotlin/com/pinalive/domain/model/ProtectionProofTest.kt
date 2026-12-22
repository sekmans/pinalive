package com.pinalive.domain.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ProtectionProofTest {

    private fun proof(before: StandbyBucket, after: StandbyBucket) = ProtectionProof(
        packageName = "com.whatsapp",
        label = "WhatsApp",
        beforeBucket = before,
        afterBucket = after,
        whitelisted = true,
        timesReapplied = 0,
        appliedCommands = emptyList(),
    )

    @Test
    fun `RARE'dan ACTIVE'e iyilesme improved true`() {
        val p = proof(StandbyBucket.RARE, StandbyBucket.ACTIVE)
        assertTrue(p.improved)
        assertTrue(p.isHealthy)
    }

    @Test
    fun `ayni kotu seviyede improved false`() {
        val p = proof(StandbyBucket.RARE, StandbyBucket.RARE)
        assertFalse(p.improved)
        assertFalse(p.isHealthy)
    }

    @Test
    fun `EXEMPTED saglikli`() {
        assertTrue(proof(StandbyBucket.RARE, StandbyBucket.EXEMPTED).isHealthy)
    }
}
