package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.data.assemblyai.ASSEMBLYAI_BASE_URL
import io.github.aumohsin99.bayan.data.gemini.GEMINI_KEY_HEADER
import io.github.aumohsin99.bayan.data.gemini.GEMINI_MODELS_URL
import io.github.aumohsin99.bayan.data.groq.GROQ_BASE_URL
import io.github.aumohsin99.bayan.data.openai.OPENAI_BASE_URL
import io.github.aumohsin99.bayan.domain.KeyValidator
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders

/**
 * Checks a key of any provider with that provider's cheap "list models" call.
 * The key is never logged or put in an error message.
 */
class MultiKeyValidator(private val http: HttpClient) : KeyValidator {

    override suspend fun validate(provider: ProviderId, key: String): Result<Unit> {
        if (key.isBlank()) return Result.failure(ProviderError.MissingKey())

        return providerRequest {
            val response = when (provider) {
                ProviderId.Groq -> http.get("$GROQ_BASE_URL/models") {
                    header(HttpHeaders.Authorization, bearer(key))
                }
                ProviderId.OpenAI -> http.get("$OPENAI_BASE_URL/models") {
                    header(HttpHeaders.Authorization, bearer(key))
                }
                ProviderId.Gemini -> http.get(GEMINI_MODELS_URL) {
                    header(GEMINI_KEY_HEADER, key)
                }
                // Lists one transcript: a cheap call that only checks the key (AssemblyAI has no "models" list).
                ProviderId.AssemblyAi -> http.get("$ASSEMBLYAI_BASE_URL/transcript?limit=1") {
                    header(HttpHeaders.Authorization, key)
                }
            }
            val status = response.status.value
            if (status in 200..299) {
                Result.success(Unit)
            } else {
                Result.failure(providerError(provider, status, response.bodyAsText()))
            }
        }
    }
}
