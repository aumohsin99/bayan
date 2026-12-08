package io.github.aumohsin99.bayan.data.openai

import io.github.aumohsin99.bayan.data.bearer
import io.github.aumohsin99.bayan.data.providerError
import io.github.aumohsin99.bayan.data.providerJson
import io.github.aumohsin99.bayan.data.providerRequest
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentDisposition
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.Serializable

/**
 * Speech to text for any service with the OpenAI `/audio/transcriptions` API (Groq, OpenAI).
 * Only the base URL, model and provider id differ between them.
 */
open class OpenAiCompatibleSpeechToText(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
    override val id: ProviderId,
    /** For example https://api.groq.com/openai/v1 (no trailing slash). */
    private val baseUrl: String,
    private val model: String,
) : SpeechToTextProvider {

    override suspend fun transcribe(
        audioBytes: ByteArray,
        fileName: String,
        language: LanguageHint,
    ): Result<String> {
        val key = keys.get(id)?.takeIf { it.isNotBlank() }
            ?: return Result.failure(ProviderError.MissingKey())
        if (audioBytes.isEmpty()) {
            return Result.failure(ProviderError.Server(0, "Recording is empty (no audio was saved)"))
        }

        return providerRequest {
            val parts = formData {
                append("model", model)
                append("response_format", "json")
                append("temperature", "0")
                language.code?.let { append("language", it) }
                append(
                    "file",
                    audioBytes,
                    Headers.build {
                        append(HttpHeaders.ContentType, audioContentType(fileName))
                        // Ktor adds `form-data; name="file"` itself; we only add the filename.
                        // A full custom Content-Disposition replaced that and Groq saw no file (400).
                        append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                    },
                )
            }
            val response = http.submitFormWithBinaryData("$baseUrl/audio/transcriptions", parts) {
                header(HttpHeaders.Authorization, bearer(key))
            }
            val body = response.bodyAsText()
            if (response.status.value !in 200..299) {
                return@providerRequest Result.failure(providerError(id, response.status.value, body))
            }
            runCatching { providerJson.decodeFromString<TranscriptionResponse>(body).text.trim() }
                .fold(
                    onSuccess = { Result.success(it) },
                    onFailure = { Result.failure(ProviderError.Server(response.status.value, "unreadable response")) },
                )
        }
    }

    private fun audioContentType(fileName: String): String =
        if (fileName.endsWith(".m4a", ignoreCase = true)) "audio/mp4" else "application/octet-stream"
}

@Serializable
internal data class TranscriptionResponse(val text: String = "")
