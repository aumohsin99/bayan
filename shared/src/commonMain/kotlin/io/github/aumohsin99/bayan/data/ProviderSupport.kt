package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.plugins.HttpRequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

/** Lenient JSON for provider responses: new fields added by a provider are ignored. */
internal val providerJson = Json { ignoreUnknownKeys = true }

/** Keeps error bodies short so they fit in an error message and never echo a whole page. */
internal const val ERROR_BODY_MAX_CHARS = 300

/**
 * Maps a non-2xx answer to a domain error. Gemini reports a bad key as 400 "API key not valid"
 * (or 403), so it gets its own rule. The API key is never part of the message.
 */
internal fun providerError(provider: ProviderId, status: Int, body: String): ProviderError {
    val keyRejected = when (provider) {
        ProviderId.Gemini -> status == 401 || status == 403 || (status == 400 && body.contains("API key not valid"))
        ProviderId.Groq, ProviderId.OpenAI, ProviderId.AssemblyAi -> status == 401
    }
    return when {
        keyRejected -> ProviderError.InvalidKey()
        status == 429 -> ProviderError.RateLimited()
        else -> ProviderError.Server(status, body.take(ERROR_BODY_MAX_CHARS))
    }
}

/**
 * Runs one provider call and turns transport problems into [ProviderError.Network].
 * Cancellation is rethrown so coroutine cancellation keeps working.
 */
internal suspend fun <T> providerRequest(block: suspend () -> Result<T>): Result<T> = try {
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
