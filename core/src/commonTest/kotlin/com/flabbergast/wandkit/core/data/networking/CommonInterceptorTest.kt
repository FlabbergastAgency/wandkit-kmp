package com.flabbergast.wandkit.core.data.networking

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CommonInterceptorTest {
    private fun intercept(url: String, locale: String?): HttpRequestBuilder {
        val request = HttpRequestBuilder().apply { url(url) }
        createCommonInterceptor(apiKey = "key", baseUrl = "https://api.example.com", locale = { locale }).intercept(request)
        return request
    }

    @Test
    fun sendsTheDeviceLanguageToTheApiHost() {
        val request = intercept("https://api.example.com/api/v1/sdk/access-gate/claim", "hr-HR")

        assertEquals("hr-HR", request.headers[HttpHeaders.AcceptLanguage])
    }

    @Test
    fun normalisesAnIosLocaleIdentifier() {
        val request = intercept("https://api.example.com/x", "hr_HR@calendar=gregorian")

        assertEquals("hr-HR", request.headers[HttpHeaders.AcceptLanguage])
    }

    @Test
    fun omitsTheHeaderWithoutALocale() {
        assertNull(intercept("https://api.example.com/x", null).headers[HttpHeaders.AcceptLanguage])
    }

    @Test
    fun sendsNothingToAThirdPartyHost() {
        val request = intercept("https://uploads.example.net/file", "hr-HR")

        assertNull(request.headers[HttpHeaders.AcceptLanguage])
        assertNull(request.headers["X-API-Key"])
    }
}
