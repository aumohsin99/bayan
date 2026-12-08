package io.github.aumohsin99.bayan.data.gemini

import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.ktor.client.HttpClient
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Speech to text with Gemini (audio sent inline as base64 in the generateContent call). */
@OptIn(ExperimentalEncodingApi::class)
class GeminiSpeechToText(
    private val http: HttpClient,
    private val keys: ApiKeyStore,
) : SpeechToTextProvider {

    override val id: ProviderId = ProviderId.Gemini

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

        val prompt = buildString {
            append("Transcribe this audio exactly as spoken. Output only the transcript.")
            if (language != LanguageHint.Auto) append(" Language: ${language.label}.")
        }
        val payload = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(inlineData = GeminiInlineData(mimeType = "audio/mp4", data = Base64.encode(audioBytes))),
                    ),
                ),
            ),
        )
        return geminiGenerate(http, key, payload)
    }
}
