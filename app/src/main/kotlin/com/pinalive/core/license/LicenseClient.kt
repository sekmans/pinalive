package com.pinalive.core.license

import com.pinalive.core.log.LogTag
import com.pinalive.core.log.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface LicenseResult {
    data class Valid(val tier: String) : LicenseResult
    data class Invalid(val reason: String) : LicenseResult
    data object NetworkError : LicenseResult
}

/**
 * foss build lisans doğrulama — CF Worker'a POST. Play build bunu kullanmaz (Play Billing).
 * CF cold-start ara sıra 1042 verebildiği için kısa retry yapılır.
 */
class LicenseClient(
    private val baseUrl: String,
    private val httpPost: suspend (url: String, body: String) -> HttpResponse = ::defaultPost,
) {
    data class HttpResponse(val code: Int, val body: String)

    suspend fun verify(key: String, deviceId: String): LicenseResult {
        if (baseUrl.isBlank()) return LicenseResult.Invalid("no_api")
        val payload = JSONObject().put("key", key).put("deviceId", deviceId).toString()

        repeat(MAX_ATTEMPTS) { attempt ->
            val response = runCatching { httpPost("$baseUrl/v1/license/verify", payload) }
                .getOrElse { HttpResponse(-1, "") }

            // Cold-start / geçici (1042 CF, 5xx) → retry
            if (response.code == -1 || response.code >= 500 || response.body.contains("1042")) {
                Logger.w(LogTag.APP, "lisans doğrulama geçici hata (deneme ${attempt + 1})")
                if (attempt < MAX_ATTEMPTS - 1) { delay(RETRY_DELAY_MS); return@repeat }
                return LicenseResult.NetworkError
            }
            return parse(response)
        }
        return LicenseResult.NetworkError
    }

    private fun parse(response: HttpResponse): LicenseResult = runCatching {
        val json = JSONObject(response.body)
        if (json.optBoolean("valid", false)) {
            LicenseResult.Valid(json.optString("tier", "pro"))
        } else {
            LicenseResult.Invalid(json.optString("reason", "invalid"))
        }
    }.getOrDefault(LicenseResult.NetworkError)

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val RETRY_DELAY_MS = 800L

        private suspend fun defaultPost(url: String, body: String): HttpResponse =
            withContext(Dispatchers.IO) {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("content-type", "application/json")
                }
                conn.outputStream.use { it.write(body.toByteArray()) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                HttpResponse(code, text)
            }
    }
}
