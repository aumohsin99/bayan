package io.github.aumohsin99.bayan.data.openai

import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.HttpClient

/** Text cleanup and "Hey bot" instructions with OpenAI gpt-4o-mini (paid). No reasoning setting. */
class OpenAiTextCleanup(http: HttpClient, keys: ApiKeyStore) :
    OpenAiCompatibleCleanup(http, keys, ProviderId.OpenAI, OPENAI_BASE_URL, OPENAI_CHAT_MODEL, reasoningEffort = null)
