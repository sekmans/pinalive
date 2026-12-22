package com.pinalive.domain

import com.pinalive.domain.model.ProtectionState
import com.pinalive.domain.model.StandbyBucket
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ProtectionEvaluatorTest {

    @Test
    fun `shizuku yoksa her durumda CONNECTION_LOST`() {
        assertEquals(
            ProtectionState.CONNECTION_LOST,
            ProtectionEvaluator.evaluate(shizukuAlive = false, bucket = StandbyBucket.EXEMPTED, whitelisted = true),
        )
    }

    @Test
    fun `saglikli bucket PROTECTED`() {
        assertEquals(
            ProtectionState.PROTECTED,
            ProtectionEvaluator.evaluate(true, StandbyBucket.ACTIVE, whitelisted = true),
        )
        assertEquals(
            ProtectionState.PROTECTED,
            ProtectionEvaluator.evaluate(true, StandbyBucket.EXEMPTED, whitelisted = false),
        )
    }

    @Test
    fun `whitelist var RARE'a dusmus FIXING`() {
        assertEquals(
            ProtectionState.FIXING,
            ProtectionEvaluator.evaluate(true, StandbyBucket.RARE, whitelisted = true),
        )
    }

    @Test
    fun `whitelist var ROM orta seviye dayatmis DEVICE_LIMITED`() {
        assertEquals(
            ProtectionState.DEVICE_LIMITED,
            ProtectionEvaluator.evaluate(true, StandbyBucket.WORKING_SET, whitelisted = true),
        )
    }

    @Test
    fun `whitelist yok RARE NOT_PROTECTED`() {
        assertEquals(
            ProtectionState.NOT_PROTECTED,
            ProtectionEvaluator.evaluate(true, StandbyBucket.RARE, whitelisted = false),
        )
    }
}
