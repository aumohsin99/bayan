package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.fakes.FakeCleanup
import io.github.aumohsin99.bayan.fakes.FakeStt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class ProviderRegistryTest {

    @Test
    fun returnsProviderWithTheRequestedId() {
        val groq = FakeStt(ProviderId.Groq)
        val openAi = FakeStt(ProviderId.OpenAI)
        val cleanup = FakeCleanup(ProviderId.Gemini)
        val registry = ProviderRegistry(listOf(groq, openAi), listOf(cleanup))

        assertSame(openAi, registry.stt(ProviderId.OpenAI))
        assertSame(cleanup, registry.cleanup(ProviderId.Gemini))
    }

    @Test
    fun missingProviderThrowsWithLabel() {
        val registry = ProviderRegistry(listOf(FakeStt(ProviderId.Groq)), emptyList())

        val stt = assertFailsWith<IllegalStateException> { registry.stt(ProviderId.Gemini) }
        assertEquals("Google Gemini (free tier) is not available", stt.message)

        val cleanup = assertFailsWith<IllegalStateException> { registry.cleanup(ProviderId.OpenAI) }
        assertEquals("OpenAI (paid) is not available", cleanup.message)
    }
}
