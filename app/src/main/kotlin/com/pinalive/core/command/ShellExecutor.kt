package com.pinalive.core.command

/**
 * Ayrıcalıklı shell çalıştırma soyutlaması (test edilebilirlik için).
 * Gerçek impl Shizuku UserService; test sahte çıktı döndürür.
 */
interface ShellExecutor {
    /** Komutu çalıştır. Shizuku yoksa/başarısızsa [ShellOutput.available] = false. */
    suspend fun run(command: String): ShellOutput
}

data class ShellOutput(
    val text: String,
    val available: Boolean,
)
