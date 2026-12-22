package com.pinalive.domain.model

/**
 * Bir app için "çalışıyor" kanıtı (plan P3). Dürüstlük çerçevesi (blocker #1):
 * bu, SİSTEM-SEVİYESİ kısıtlamanın kalktığını gösterir — bildirimin gerçekten zamanında
 * geldiğini DEĞİL (o, uygulamanın kendi sunucusuna/push'una bağlı).
 */
data class ProtectionProof(
    val packageName: String,
    val label: String,
    /** Koruma öncesi gözlenen bucket (ilk teşhis). */
    val beforeBucket: StandbyBucket,
    /** Şu anki bucket (readback). */
    val afterBucket: StandbyBucket,
    val whitelisted: Boolean,
    /** Watchdog bu app'i kaç kez drift'ten geri aldı. */
    val timesReapplied: Int,
    val appliedCommands: List<String>,
) {
    val improved: Boolean get() = afterBucket.code < beforeBucket.code
    val isHealthy: Boolean get() = afterBucket.isHealthy
}
