package com.flabbergast.wandkit.core.data.networking

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.headers
import io.ktor.http.HttpHeaders
import io.ktor.http.Url

private const val API_KEY_HEADER = "X-API-Key"

/**
 * Appends the project API key and the device language (so the backend can
 * localise its error messages) - but only to requests aimed at our own API.
 * Some requests (presigned attachment uploads) go straight to a third-party
 * host, and the key must never leak there.
 */
internal class CommonInterceptor(
    private val apiKey: String,
    private val apiHost: String,
    /** The device locale, read per request so a language change is picked up. */
    private val locale: () -> String? = { null },
) {
    fun intercept(request: HttpRequestBuilder) {
        if (request.url.host != apiHost) return

        request.headers {
            append(API_KEY_HEADER, apiKey)
            locale()?.toLanguageTagOrNull()?.let { append(HttpHeaders.AcceptLanguage, it) }
        }
    }
}

/** iOS reports `hr_HR@calendar=gregorian`; the header wants `hr-HR`. */
private fun String.toLanguageTagOrNull(): String? =
    substringBefore('@').replace('_', '-').trim().takeIf { it.isNotEmpty() }

internal fun createCommonInterceptor(
    apiKey: String,
    baseUrl: String,
    locale: () -> String? = { null },
) = CommonInterceptor(
    apiKey = apiKey,
    apiHost = Url(baseUrl).host,
    locale = locale,
)
