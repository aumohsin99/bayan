package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.data.openai.OpenAiCompatibleSpeechToText
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient

internal const val GROQ_BASE_URL = "https://api.groq.com/openai/v1"
internal const val GROQ_STT_MODEL = "whisper-large-v3"

/** Speech to text with Groq's hosted Whisper large-v3. */
class GroqSpeechToText(http: HttpClient, keys: ApiKeyStore) :
    OpenAiCompatibleSpeechToText(http, keys, ProviderId.Groq, GROQ_BASE_URL, GROQ_STT_MODEL)
