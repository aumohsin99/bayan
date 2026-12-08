package io.github.aumohsin99.bayan.data

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Request timeout for one provider call. Long recordings can take a while to upload. */
private const val REQUEST_TIMEOUT_MILLIS = 120_000L

/**
 * Builds the shared HTTP client used by all cloud providers.
 * Pass [engine] in tests (Ktor MockEngine) or on Android (OkHttp, see androidApp wiring).
 */
fun createHttpClient(engine: HttpClientEngine? = null): HttpClient {
    val config: HttpClientConfig<*>.() -> Unit = {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MILLIS
        }
    }
    return if (engine == null) HttpClient(config) else HttpClient(engine, config)
}
