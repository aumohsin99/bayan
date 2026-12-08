package io.github.aumohsin99.bayan.data.groq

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

internal const val GROQ_TRANSCRIPTIONS_URL = "https://api.groq.com/openai/v1/audio/transcriptions"
internal const val GROQ_STT_MODEL = "whisper-large-v3"

/** Speech to text with Groq's hosted Whisper large-v3 (OpenAI-compatible endpoint). */
class GroqSpeechToText(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
) : SpeechToTextProvider {

    override val id: ProviderId = ProviderId.Groq

    override suspend fun transcribe(
        audioBytes: ByteArray,
        fileName: String,
        language: LanguageHint,
    ): Result<String> {
        val key = keys.get(ProviderId.Groq)?.takeIf { it.isNotBlank() }
            ?: return Result.failure(ProviderError.MissingKey())
        if (audioBytes.isEmpty()) {
            return Result.failure(ProviderError.Server(0, "Recording is empty (no audio was saved)"))
        }

        return groqRequest {
            val parts = formData {
                append("model", GROQ_STT_MODEL)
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
            val response = http.submitFormWithBinaryData(GROQ_TRANSCRIPTIONS_URL, parts) {
                header(HttpHeaders.Authorization, bearer(key))
            }
            val body = response.bodyAsText()
            if (response.status.value !in 200..299) {
                return@groqRequest Result.failure(groqHttpError(response.status.value, body))
            }
            runCatching { groqJson.decodeFromString<TranscriptionResponse>(body).text.trim() }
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
