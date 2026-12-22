package com.pinalive.domain.model

/**
 * Android App Standby Bucket seviyeleri (AOSP UsageStatsManager sayısal değerleri).
 * Küçük değer = daha az kısıtlama. pinalive app'leri EXEMPTED/ACTIVE'e çeker.
 */
enum class StandbyBucket(val code: Int) {
    EXEMPTED(5),
    ACTIVE(10),
    WORKING_SET(20),
    FREQUENT(30),
    RARE(40),
    RESTRICTED(45),
    NEVER(50),
    UNKNOWN(-1);

    /** Korunmuş sayılır mı (throttle yok). */
    val isHealthy: Boolean get() = this == EXEMPTED || this == ACTIVE

    companion object {
        fun fromCode(code: Int): StandbyBucket =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
