package io.github.aumohsin99.bayan.data.gemini

import io.github.aumohsin99.bayan.data.prompts.systemPrompt
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.CleanupOptions
import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.TextCleanupProvider
import io.ktor.client.HttpClient

/** Text cleanup and "Hey bot" instructions with Gemini 2.5 Flash (free tier). */
class GeminiTextCleanup(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
) : TextCleanupProvider {

    override val id: ProviderId = ProviderId.Gemini

    override suspend fun clean(rawTranscript: String, mode: Mode, options: CleanupOptions): Result<String> {
        val key = keys.get(id)?.takeIf { it.isNotBlank() }
            ?: return Result.failure(ProviderError.MissingKey())

        val payload = GeminiRequest(
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt(mode, options)))),
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = rawTranscript)))),
        )
        return geminiGenerate(http, key, payload)
    }
}
