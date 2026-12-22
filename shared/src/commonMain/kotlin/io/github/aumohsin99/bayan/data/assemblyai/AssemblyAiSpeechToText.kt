package io.github.aumohsin99.bayan.data.assemblyai

import io.github.aumohsin99.bayan.data.ERROR_BODY_MAX_CHARS
import io.github.aumohsin99.bayan.data.providerError
import io.github.aumohsin99.bayan.data.providerJson
import io.github.aumohsin99.bayan.data.providerRequest
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

internal const val ASSEMBLYAI_BASE_URL = "https://api.assemblyai.com/v2"

private const val POLL_DELAY_MILLIS = 3_000L
private const val MAX_POLLS = 200 // about 10 minutes

/**
 * Universal-3 style "stt-3-7" covers English and Urdu natively; "universal-2" takes languages it does not.
 * AssemblyAI uses the first listed model that supports the language.
 */
private val SPEECH_MODELS = listOf("assemblyai-stt-3-7", "universal-2")

/**
 * Speech to text with AssemblyAI (pre-recorded flow: upload, create transcript, poll until done).
 * The key goes in the `authorization` header with no "Bearer" prefix. The key is never logged.
 */
class AssemblyAiSpeechToText(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
) : SpeechToTextProvider {

    override val id: ProviderId = ProviderId.AssemblyAi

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
            // 1. Upload the raw audio file.
            val upload = http.post("$ASSEMBLYAI_BASE_URL/upload") {
                header(HttpHeaders.Authorization, key)
                contentType(ContentType.Application.OctetStream)
                setBody(audioBytes)
            }
            val uploadBody = upload.bodyAsText()
            if (upload.status.value !in 200..299) {
                return@providerRequest Result.failure(providerError(id, upload.status.value, uploadBody))
            }
            val uploadUrl = runCatching { providerJson.decodeFromString<UploadResponse>(uploadBody).uploadUrl }
                .getOrDefault("")
            if (uploadUrl.isEmpty()) {
                return@providerRequest Result.failure(ProviderError.Server(upload.status.value, "unreadable upload response"))
            }

            // 2. Ask for a transcript of that upload.
            val create = http.post("$ASSEMBLYAI_BASE_URL/transcript") {
                header(HttpHeaders.Authorization, key)
                contentType(ContentType.Application.Json)
                setBody(transcriptRequest(uploadUrl, language))
            }
            val createBody = create.bodyAsText()
            if (create.status.value !in 200..299) {
                return@providerRequest Result.failure(providerError(id, create.status.value, createBody))
            }
            val transcriptId = runCatching { providerJson.decodeFromString<Transcript>(createBody).id }
                .getOrDefault("")
            if (transcriptId.isEmpty()) {
                return@providerRequest Result.failure(ProviderError.Server(create.status.value, "unreadable response"))
            }

            // 3. Wait until AssemblyAI finishes.
            pollUntilDone(transcriptId, key)
        }
    }

    private suspend fun pollUntilDone(transcriptId: String, key: String): Result<String> {
        repeat(MAX_POLLS) {
            delay(POLL_DELAY_MILLIS)
            val response = http.get("$ASSEMBLYAI_BASE_URL/transcript/$transcriptId") {
                header(HttpHeaders.Authorization, key)
            }
            val body = response.bodyAsText()
            if (response.status.value !in 200..299) {
                return Result.failure(providerError(id, response.status.value, body))
            }
            val transcript = runCatching { providerJson.decodeFromString<Transcript>(body) }.getOrNull()
                ?: return Result.failure(ProviderError.Server(response.status.value, "unreadable response"))
            when (transcript.status) {
                "completed" -> return Result.success(transcript.text.orEmpty().trim())
                "error" -> return Result.failure(
                    ProviderError.Server(response.status.value, transcript.error.orEmpty().take(ERROR_BODY_MAX_CHARS)),
                )
            }
        }
        return Result.failure(ProviderError.Server(0, "transcription took too long"))
    }

    /** Sends the language choice: a fixed language when the user picked one, otherwise automatic detection. */
    private fun transcriptRequest(audioUrl: String, language: LanguageHint): String {
        val code = language.code
        return buildJsonObject {
            put("audio_url", audioUrl)
            putJsonArray("speech_models") { SPEECH_MODELS.forEach { add(JsonPrimitive(it)) } }
            if (code == null) {
                put("language_detection", true)
            } else {
                put("language_code", code)
            }
        }.toString()
    }
}

@Serializable
internal data class UploadResponse(@SerialName("upload_url") val uploadUrl: String = "")

@Serializable
internal data class Transcript(
    val id: String = "",
    val status: String = "",
    val text: String? = null,
    val error: String? = null,
)
