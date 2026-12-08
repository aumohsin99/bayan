package io.github.aumohsin99.bayan.data.openai

import io.github.aumohsin99.bayan.data.bearer
import io.github.aumohsin99.bayan.data.prompts.systemPrompt
import io.github.aumohsin99.bayan.data.providerError
import io.github.aumohsin99.bayan.data.providerJson
import io.github.aumohsin99.bayan.data.providerRequest
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.CleanupOptions
import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.TextCleanupProvider
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Text cleanup for any service with the OpenAI `/chat/completions` API (Groq, OpenAI).
 * [reasoningEffort] is sent only when non-null (models that think before answering).
 */
open class OpenAiCompatibleCleanup(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
    override val id: ProviderId,
    /** For example https://api.openai.com/v1 (no trailing slash). */
    private val baseUrl: String,
    private val model: String,
    private val reasoningEffort: String?,
) : TextCleanupProvider {

    override suspend fun clean(rawTranscript: String, mode: Mode, options: CleanupOptions): Result<String> {
        val key = keys.get(id)?.takeIf { it.isNotBlank() }
            ?: return Result.failure(ProviderError.MissingKey())

        val payload = providerJson.encodeToString(
            ChatRequest.serializer(),
            ChatRequest(
                model = model,
                temperature = 0.2,
                reasoningEffort = reasoningEffort,
                messages = listOf(
                    ChatMessage(role = "system", content = systemPrompt(mode, options)),
                    ChatMessage(role = "user", content = rawTranscript),
                ),
            ),
        )

        return providerRequest {
            val response = http.post("$baseUrl/chat/completions") {
                header(HttpHeaders.Authorization, bearer(key))
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            val body = response.bodyAsText()
            if (response.status.value !in 200..299) {
                return@providerRequest Result.failure(providerError(id, response.status.value, body))
            }
            val text = runCatching {
                providerJson.decodeFromString<ChatResponse>(body).choices.firstOrNull()?.message?.content
            }.getOrNull()?.trim()

            if (text.isNullOrBlank()) {
                Result.failure(ProviderError.Server(response.status.value, "empty response"))
            } else {
                Result.success(text)
            }
        }
    }
}

@Serializable
internal data class ChatMessage(val role: String, val content: String)

@Serializable
internal data class ChatRequest(
    val model: String,
    val temperature: Double,
    /** Only sent when set. gpt-oss thinks before answering; low keeps it fast. */
    @SerialName("reasoning_effort") val reasoningEffort: String? = null,
    val messages: List<ChatMessage>,
)

@Serializable
internal data class ChatResponse(val choices: List<ChatChoice> = emptyList())

@Serializable
internal data class ChatChoice(val message: ChatResponseMessage? = null)

@Serializable
internal data class ChatResponseMessage(val content: String? = null)
