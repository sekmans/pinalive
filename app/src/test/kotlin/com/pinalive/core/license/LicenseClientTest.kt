package com.pinalive.core.license

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LicenseClientTest {

    @Test
    fun `gecerli anahtar Valid tier dondurur`() = runTest {
        val client = LicenseClient("https://api") { _, _ ->
            LicenseClient.HttpResponse(200, """{"valid":true,"tier":"pro"}""")
        }
        val result = client.verify("KEY", "deviceA")
        assertInstanceOf(LicenseResult.Valid::class.java, result)
        assertEquals("pro", (result as LicenseResult.Valid).tier)
    }

    @Test
    fun `gecersiz anahtar Invalid reason`() = runTest {
        val client = LicenseClient("https://api") { _, _ ->
            LicenseClient.HttpResponse(404, """{"valid":false,"reason":"not_found"}""")
        }
        val result = client.verify("KEY", "deviceA")
        assertInstanceOf(LicenseResult.Invalid::class.java, result)
        assertEquals("not_found", (result as LicenseResult.Invalid).reason)
    }

    @Test
    fun `cold-start 1042 sonrasi retry ile basari`() = runTest {
        var attempt = 0
        val client = LicenseClient("https://api") { _, _ ->
            attempt++
            if (attempt == 1) LicenseClient.HttpResponse(500, "error code: 1042")
            else LicenseClient.HttpResponse(200, """{"valid":true,"tier":"pro"}""")
        }
        val result = client.verify("KEY", "deviceA")
        assertInstanceOf(LicenseResult.Valid::class.java, result)
        assertTrue(attempt >= 2) // retry oldu
    }

    @Test
    fun `surekli 5xx NetworkError`() = runTest {
        val client = LicenseClient("https://api") { _, _ ->
            LicenseClient.HttpResponse(503, "unavailable")
        }
        assertInstanceOf(LicenseResult.NetworkError::class.java, client.verify("KEY", "deviceA"))
    }

    @Test
    fun `bos baseUrl Invalid no_api (play build)`() = runTest {
        val result = LicenseClient("").verify("KEY", "deviceA")
        assertEquals("no_api", (result as LicenseResult.Invalid).reason)
    }
}
