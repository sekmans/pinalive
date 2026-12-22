package com.pinalive.domain.gateway

import com.pinalive.domain.model.CommandResult
import com.pinalive.domain.model.StandbyBucket
import kotlinx.coroutines.flow.Flow

/**
 * Ayrıcalıklı sistem erişimi soyutlaması (dependency inversion).
 *
 * domain bu interface'i tanımlar; core gerçek Shizuku ile implement eder,
 * test/preview sahte ([com.pinalive.core.shizuku.FakePrivilegedGateway]) kullanır.
 * domain gerçek Shizuku'yu hiç bilmez → %100 test edilebilir.
 */
interface PrivilegedGateway {

    /** Ayrıcalıklı kanal (Shizuku) şu an canlı mı. Reboot/wifi ile düşebilir. */
    val isAvailable: Flow<Boolean>

    /** İzin verildi mi (kullanıcı Shizuku'da onayladı mı). */
    suspend fun hasPermission(): Boolean

    /** Bir app'in anlık standby bucket'ını oku (am get-standby-bucket). */
    suspend fun readStandbyBucket(packageName: String): StandbyBucket

    /** Doze/battery whitelist'te mi (persist eden kaldıraç). */
    suspend fun isWhitelisted(packageName: String): Boolean

    /**
     * Bir app'i korumaya al: whitelist + active bucket + appops + autostart.
     * İçeride her komut yaz→readback→doğrula; sonuç [CommandResult] (ROM override dürüstçe raporlanır).
     */
    suspend fun protect(packageName: String): CommandResult

    /** Korumayı kaldır / orijinal duruma döndür (plan blocker #5: rollback). */
    suspend fun unprotect(packageName: String): CommandResult
}
