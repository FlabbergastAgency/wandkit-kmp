package com.flabbergast.wandkit.core.data.networking

import com.flabbergast.wandkit.core.domain.infrastructure.logger.Logger
import com.flabbergast.wandkit.core.localization.WandKitLanguage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.plugin
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlin.jvm.JvmInline

private const val REQUEST_TIMEOUT_MILLIS = 30_000L
private const val CONNECT_TIMEOUT_MILLIS = 10_000L

@JvmInline
internal value class WandKitHttpClient(
    val client: HttpClient
)

private const val LOGGER_TAG = "[KtorHttpClient]"
private const val ACCESS_GATE_PATH_SEGMENT = "/sdk/access-gate/"

internal fun createHttpClient(
    json: Json,
    commonInterceptor: CommonInterceptor,
    appLogger: Logger,
): WandKitHttpClient {
    val client = HttpClient {
        install(DefaultRequest) {
            contentType(ContentType.Application.Json)
            accept(ContentType.Application.Json)
            // Runs per request, so a language change applies to the next call.
            header(HttpHeaders.AcceptLanguage, WandKitLanguage.current())
            // Only WandKit sends this one, so the backend can store it for the
            // pushes it writes; a bare Accept-Language may be the phone's.
            header("X-WandKit-Language", WandKitLanguage.current())
        }

        install(ContentNegotiation) {
            json(json)
        }

        install(Logging) {
            logger = object : io.ktor.client.plugins.logging.Logger {
                override fun log(message: String) {
                    appLogger.debug(LOGGER_TAG, message)
                }

            }
            level = LogLevel.ALL
            // Invite-gate calls carry the code the user typed (and, in the
            // headers, the API key); keep them out of the debug log entirely.
            filter { request -> !request.url.buildString().contains(ACCESS_GATE_PATH_SEGMENT) }
        }

        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
            connectTimeoutMillis = CONNECT_TIMEOUT_MILLIS
        }
    }

    client.plugin(HttpSend).intercept { request ->
        commonInterceptor.intercept(request)
        execute(request)
    }

    return WandKitHttpClient(client)
}

internal fun createJson() = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}