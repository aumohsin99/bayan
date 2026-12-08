package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.domain.KeyValidator
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders

internal const val GROQ_MODELS_URL = "https://api.groq.com/openai/v1/models"

/** Checks a Groq key with the cheap "list models" call. The key is never logged. */
class GroqKeyValidator(private val http: HttpClient) : KeyValidator {

    override suspend fun validate(provider: ProviderId, key: String): Result<Unit> {
        if (provider != ProviderId.Groq) {
            return Result.failure(IllegalArgumentException("GroqKeyValidator only checks Groq keys"))
        }
        if (key.isBlank()) return Result.failure(ProviderError.MissingKey())

        return groqRequest {
            val response = http.get(GROQ_MODELS_URL) {
                header(HttpHeaders.Authorization, bearer(key))
            }
            if (response.status.value in 200..299) {
                Result.success(Unit)
            } else {
                Result.failure(groqHttpError(response.status.value, response.bodyAsText()))
            }
        }
    }
}
