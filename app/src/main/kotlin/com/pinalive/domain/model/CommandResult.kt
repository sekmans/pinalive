package com.pinalive.domain.model

/**
 * Ayrıcalıklı komut sonucu. Plan: "yazdım" asla yeterli değil — her komut readback ile
 * doğrulanır. ROM istenen değeri ezerse YALAN söylenmez, gerçek döner (Monik modeli).
 */
sealed interface CommandResult {

    /** İstenen uygulandı ve readback doğruladı. */
    data class Applied(val readback: String) : CommandResult

    /** ROM istenen değeri ezdi — gerçek durum [actual] (dürüstlük teşhiri). */
    data class RomOverrode(val requested: String, val actual: String) : CommandResult

    /** Komut başarısız. */
    data class Failed(val reason: String) : CommandResult

    val isSuccess: Boolean get() = this is Applied
}
