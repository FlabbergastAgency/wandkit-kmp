package com.flabbergast.wandkit.core.data.networking

import com.flabbergast.wandkit.core.localization.WandKitLanguage
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.headers
import io.ktor.http.HttpHeaders
import io.ktor.http.Url

private const val API_KEY_HEADER = "X-API-Key"
private const val LANGUAGE_HEADER = "X-WandKit-Language"

/**
 * Appends the project API key and the SDK's language - but only to requests
 * aimed at our own API. Some requests (presigned attachment uploads) go
 * straight to a third-party host, and the key must never leak there.
 */
internal class CommonInterceptor(
    private val apiKey: String,
    private val apiHost: String,
) {
    fun intercept(request: HttpRequestBuilder) {
        if (request.url.host != apiHost) return

        // Read per request, so a language change applies to the next call.
        val language = WandKitLanguage.current()
        request.headers {
            append(API_KEY_HEADER, apiKey)
            append(HttpHeaders.AcceptLanguage, language)
            // Only WandKit sends this one, so the backend can store it for the
            // pushes it writes; a bare Accept-Language may be the phone's.
            append(LANGUAGE_HEADER, language)
        }
    }
}

internal fun createCommonInterceptor(
    apiKey: String,
    baseUrl: String,
) = CommonInterceptor(
    apiKey = apiKey,
    apiHost = Url(baseUrl).host,
)
