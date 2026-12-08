package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.data.prompts.Prompts
import io.github.aumohsin99.bayan.domain.ApiKeyStore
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

internal const val GROQ_CHAT_URL = "https://api.groq.com/openai/v1/chat/completions"
/** Groq retired Llama 3.3 (404 model_not_found, 2026-12-08). gpt-oss-120b tested: ~1 s, clean output. */
internal const val GROQ_CHAT_MODEL = "openai/gpt-oss-120b"

/** Text cleanup (Dictate) and "Hey bot" instructions with a Groq-hosted Llama model. */
class GroqTextCleanup(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
) : TextCleanupProvider {

    override val id: ProviderId = ProviderId.Groq

    override suspend fun clean(rawTranscript: String, mode: Mode): Result<String> {
        val key = keys.get(ProviderId.Groq)?.takeIf { it.isNotBlank() }
            ?: return Result.failure(ProviderError.MissingKey())

        val systemPrompt = when (mode) {
            Mode.Dictate -> Prompts.DICTATE
            Mode.Instruction -> Prompts.INSTRUCTION
        }
        val payload = groqJson.encodeToString(
            ChatRequest.serializer(),
            ChatRequest(
                model = GROQ_CHAT_MODEL,
                temperature = 0.2,
                reasoningEffort = "low",
                messages = listOf(
                    ChatMessage(role = "system", content = systemPrompt),
                    ChatMessage(role = "user", content = rawTranscript),
                ),
            ),
        )

        return groqRequest {
            val response = http.post(GROQ_CHAT_URL) {
                header(HttpHeaders.Authorization, bearer(key))
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            val body = response.bodyAsText()
            if (response.status.value !in 200..299) {
                return@groqRequest Result.failure(groqHttpError(response.status.value, body))
            }
            val text = runCatching {
                groqJson.decodeFromString<ChatResponse>(body).choices.firstOrNull()?.message?.content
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
    /** gpt-oss thinks before answering; low keeps it fast. The answer stays in content. */
    @SerialName("reasoning_effort") val reasoningEffort: String,
    val messages: List<ChatMessage>,
)

@Serializable
internal data class ChatResponse(val choices: List<ChatChoice> = emptyList())

@Serializable
internal data class ChatChoice(val message: ChatResponseMessage? = null)

@Serializable
internal data class ChatResponseMessage(val content: String? = null)
