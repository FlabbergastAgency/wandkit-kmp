package com.flabbergast.wandkit.core.data.networking

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.url
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CommonInterceptorTest {
    private fun intercept(url: String): HttpRequestBuilder {
        val request = HttpRequestBuilder().apply { url(url) }
        createCommonInterceptor(apiKey = "key", baseUrl = "https://api.example.com").intercept(request)
        return request
    }

    @Test
    fun sendsTheKeyToTheApiHost() {
        assertEquals("key", intercept("https://api.example.com/api/v1/sdk/access-gate/claim").headers["X-API-Key"])
    }

    @Test
    fun sendsNothingToAThirdPartyHost() {
        assertNull(intercept("https://uploads.example.net/file").headers["X-API-Key"])
    }
}
