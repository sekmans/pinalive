package com.pinalive.domain

import com.pinalive.domain.model.ProtectionState
import com.pinalive.domain.model.StandbyBucket

/**
 * Bucket + whitelist + Shizuku durumu → insan-dili [ProtectionState] (saf, test edilebilir).
 */
object ProtectionEvaluator {

    fun evaluate(
        shizukuAlive: Boolean,
        bucket: StandbyBucket,
        whitelisted: Boolean,
    ): ProtectionState = when {
        !shizukuAlive -> ProtectionState.CONNECTION_LOST
        bucket.isHealthy -> ProtectionState.PROTECTED
        // ROM daha kötü ama orta seviye dayattı (whitelist var, bucket working_set/frequent)
        whitelisted && (bucket == StandbyBucket.WORKING_SET || bucket == StandbyBucket.FREQUENT) ->
            ProtectionState.DEVICE_LIMITED
        // whitelist var ama RARE/RESTRICTED'e düşmüş → watchdog düzeltecek
        whitelisted -> ProtectionState.FIXING
        else -> ProtectionState.NOT_PROTECTED
    }
}
