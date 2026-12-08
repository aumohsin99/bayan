package io.github.aumohsin99.bayan.data.openai

import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient

internal const val OPENAI_BASE_URL = "https://api.openai.com/v1"
internal const val OPENAI_STT_MODEL = "gpt-4o-transcribe"
internal const val OPENAI_CHAT_MODEL = "gpt-4o-mini"

/** Speech to text with OpenAI gpt-4o-transcribe (paid). */
class OpenAiSpeechToText(http: HttpClient, keys: ApiKeyStore) :
    OpenAiCompatibleSpeechToText(http, keys, ProviderId.OpenAI, OPENAI_BASE_URL, OPENAI_STT_MODEL)
