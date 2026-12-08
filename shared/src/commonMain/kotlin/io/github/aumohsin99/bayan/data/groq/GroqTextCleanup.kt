package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.data.openai.OpenAiCompatibleCleanup
import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient

/** Groq retired Llama 3.3 (404 model_not_found, 2026-12-08). gpt-oss-120b tested: ~1 s, clean output. */
internal const val GROQ_CHAT_MODEL = "openai/gpt-oss-120b"

/** Text cleanup and "Hey bot" instructions with Groq-hosted gpt-oss-120b. "low" reasoning keeps it fast. */
class GroqTextCleanup(http: HttpClient, keys: ApiKeyStore) :
    OpenAiCompatibleCleanup(http, keys, ProviderId.Groq, GROQ_BASE_URL, GROQ_CHAT_MODEL, reasoningEffort = "low")
