package io.github.aumohsin99.bayan.data.gemini

import io.github.aumohsin99.bayan.data.ERROR_BODY_MAX_CHARS
import io.github.aumohsin99.bayan.data.providerError
import io.github.aumohsin99.bayan.data.providerJson
import io.github.aumohsin99.bayan.data.providerRequest
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal const val GEMINI_MODELS_URL = "https://generativelanguage.googleapis.com/v1beta/models"
internal const val GEMINI_MODEL = "gemini-2.5-flash"
internal const val GEMINI_GENERATE_URL = "$GEMINI_MODELS_URL/$GEMINI_MODEL:generateContent"

/** Gemini takes the key in this header, never in the URL, so it stays out of logs. */
internal const val GEMINI_KEY_HEADER = "x-goog-api-key"

@Serializable
internal data class GeminiInlineData(
    @SerialName("mime_type") val mimeType: String,
    val data: String,
)

@Serializable
internal data class GeminiPart(
    val text: String? = null,
    @SerialName("inline_data") val inlineData: GeminiInlineData? = null,
)

@Serializable
internal data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList(),
)

@Serializable
internal data class GeminiRequest(
    @SerialName("system_instruction") val systemInstruction: GeminiContent? = null,
    val contents: List<GeminiContent>,
)

@Serializable
internal data class GeminiResponse(val candidates: List<GeminiCandidate> = emptyList())

@Serializable
internal data class GeminiCandidate(val content: GeminiContent? = null)

/**
 * Sends one generateContent call and returns the answer text: the text parts of the first
 * candidate, joined and trimmed. Errors are mapped like the other providers.
 */
internal suspend fun geminiGenerate(http: HttpClient, key: String, payload: GeminiRequest): Result<String> =
    providerRequest {
        val response = http.post(GEMINI_GENERATE_URL) {
            header(GEMINI_KEY_HEADER, key)
            contentType(ContentType.Application.Json)
            setBody(providerJson.encodeToString(GeminiRequest.serializer(), payload))
        }
        val body = response.bodyAsText()
        val status = response.status.value
        if (status !in 200..299) {
            return@providerRequest Result.failure(providerError(ProviderId.Gemini, status, body))
        }
        val answer = runCatching {
            providerJson.decodeFromString<GeminiResponse>(body)
                .candidates.firstOrNull()?.content?.parts
                ?.mapNotNull { it.text }
                ?.joinToString("")
                ?.trim()
        }.getOrNull()

        if (answer.isNullOrEmpty()) {
            Result.failure(ProviderError.Server(status, "empty response".take(ERROR_BODY_MAX_CHARS)))
        } else {
            Result.success(answer)
        }
    }
