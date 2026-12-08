package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.domain.ProviderError
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

/** Lenient JSON for Groq responses: new fields added by the provider are ignored. */
internal val groqJson = Json { ignoreUnknownKeys = true }

/** Keeps error bodies short so they fit in an error message and never echo a whole page. */
internal const val ERROR_BODY_MAX_CHARS = 300

/** Maps a non-2xx Groq answer to a domain error. The API key is never part of the message. */
internal fun groqHttpError(status: Int, body: String): ProviderError = when (status) {
    401 -> ProviderError.InvalidKey()
    429 -> ProviderError.RateLimited()
    else -> ProviderError.Server(status, body.take(ERROR_BODY_MAX_CHARS))
}

/**
 * Runs one Groq call and turns transport problems into [ProviderError.Network].
 * Cancellation is rethrown so coroutine cancellation keeps working.
 */
internal suspend fun <T> groqRequest(block: suspend () -> Result<T>): Result<T> = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: HttpRequestTimeoutException) {
    Result.failure(ProviderError.Network("request timed out"))
} catch (e: IOException) {
    Result.failure(ProviderError.Network(e.message ?: "connection failed"))
}

/** Bearer header value. Keep the key out of logs and error text. */
internal fun bearer(key: String): String = "Bearer $key"
