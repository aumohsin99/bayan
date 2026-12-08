package io.github.aumohsin99.bayan.data.openai

import io.github.aumohsin99.bayan.data.createHttpClient
import io.github.aumohsin99.bayan.data.groq.GroqSpeechToText
import io.github.aumohsin99.bayan.data.groq.GroqTextCleanup
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.github.aumohsin99.bayan.domain.TextCleanupProvider
import io.github.aumohsin99.bayan.domain.CleanupOptions
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.fakes.FakeKeyStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val FAKE_KEY = "test-key-not-real"

/**
 * Groq and OpenAI share one OpenAI-compatible base. These tests run the same checks on both,
 * so a difference in URL, model, auth or reasoning setting shows up for each provider.
 */
class OpenAiCompatibleTest {

    private val audio = byteArrayOf(0, 1, 2, 3)

    private fun MockRequestHandleScope.jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun speech(id: ProviderId, engine: MockEngine): SpeechToTextProvider {
        val http = createHttpClient(engine)
        val keys = FakeKeyStore(mapOf(id to FAKE_KEY))
        return when (id) {
            ProviderId.Groq -> GroqSpeechToText(http, keys)
            ProviderId.OpenAI -> OpenAiSpeechToText(http, keys)
            else -> error("not an OpenAI-compatible provider")
        }
    }

    private fun cleanup(id: ProviderId, engine: MockEngine): TextCleanupProvider {
        val http = createHttpClient(engine)
        val keys = FakeKeyStore(mapOf(id to FAKE_KEY))
        return when (id) {
            ProviderId.Groq -> GroqTextCleanup(http, keys)
            ProviderId.OpenAI -> OpenAiTextCleanup(http, keys)
            else -> error("not an OpenAI-compatible provider")
        }
    }

    private fun bodyText(request: HttpRequestData): String =
        (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    private val speechExpect = mapOf(
        ProviderId.Groq to Triple("api.groq.com", "/openai/v1/audio/transcriptions", "whisper-large-v3"),
        ProviderId.OpenAI to Triple("api.openai.com", "/v1/audio/transcriptions", "gpt-4o-transcribe"),
    )

    private val cleanupExpect = mapOf(
        ProviderId.Groq to Triple("api.groq.com", "/openai/v1/chat/completions", "openai/gpt-oss-120b"),
        ProviderId.OpenAI to Triple("api.openai.com", "/v1/chat/completions", "gpt-4o-mini"),
    )

    @Test
    fun speechSendsUrlModelAuthAndNamedFilePart() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            var seen: HttpRequestData? = null
            val engine = MockEngine { request ->
                seen = request
                jsonResponse("""{"text":" hi "}""")
            }

            val result = speech(id, engine).transcribe(audio, "clip.m4a", LanguageHint.Urdu).getOrThrow()

            assertEquals("hi", result, id.name)
            val request = seen!!
            val (host, path, model) = speechExpect.getValue(id)
            assertEquals(HttpMethod.Post, request.method, id.name)
            assertEquals(host, request.url.host, id.name)
            assertEquals(path, request.url.encodedPath, id.name)
            assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization], id.name)
            val body = request.body.toByteArray().decodeToString()
            assertTrue(body.contains(model), "$id model in body")
            assertTrue(Regex("""name="?language"?[\s\S]*?\bur\b""").containsMatchIn(body), "$id language sent")
            // The file part keeps its filename. Ktor adds form-data; name="file" itself.
            assertTrue(
                Regex("""Content-Disposition: form-data; name="?file"?; filename="clip\.m4a"""").containsMatchIn(body),
                body,
            )
        }
    }

    @Test
    fun speechWithAutoLanguageDoesNotSendLanguage() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            var body = ""
            val engine = MockEngine { request ->
                body = request.body.toByteArray().decodeToString()
                jsonResponse("""{"text":"ok"}""")
            }

            speech(id, engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).getOrThrow()

            assertFalse(body.contains("name=\"language\""), "$id should auto-detect")
        }
    }

    @Test
    fun cleanupSendsUrlModelAuthAndTranscript() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            var seen: HttpRequestData? = null
            val engine = MockEngine { request ->
                seen = request
                jsonResponse("""{"choices":[{"message":{"role":"assistant","content":"  Hello.  "}}]}""")
            }

            val result = cleanup(id, engine).clean("um hello", Mode.Dictate)

            assertEquals("Hello.", result.getOrThrow(), id.name)
            val request = seen!!
            val (host, path, model) = cleanupExpect.getValue(id)
            assertEquals(host, request.url.host, id.name)
            assertEquals(path, request.url.encodedPath, id.name)
            assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization], id.name)
            val body = bodyText(request)
            assertTrue(body.contains("\"model\":\"$model\""), "$id model in body: $body")
            assertTrue(body.contains("um hello"), id.name)
        }
    }

    @Test
    fun onlyGroqSendsReasoningEffort() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            var seen: HttpRequestData? = null
            val engine = MockEngine { request ->
                seen = request
                jsonResponse("""{"choices":[{"message":{"content":"ok"}}]}""")
            }

            cleanup(id, engine).clean("hi", Mode.Dictate, CleanupOptions())

            val body = bodyText(seen!!)
            if (id == ProviderId.Groq) {
                assertTrue(body.contains("\"reasoning_effort\":\"low\""), body)
            } else {
                assertFalse(body.contains("reasoning_effort"), body)
            }
        }
    }

    @Test
    fun cleanupUsesSystemPromptWithCleanupOptions() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse("""{"choices":[{"message":{"content":"ok"}}]}""")
        }

        cleanup(ProviderId.OpenAI, engine).clean(
            "salam",
            Mode.Dictate,
            CleanupOptions(LanguageHint.Urdu, romanUrdu = true),
        )

        assertTrue(bodyText(seen!!).contains("Roman (Latin) letters"))
    }

    @Test
    fun unauthorizedMapsToInvalidKeyForBothProviders() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            val engine = MockEngine { jsonResponse("""{"error":"bad key"}""", HttpStatusCode.Unauthorized) }

            assertIs<ProviderError.InvalidKey>(
                speech(id, engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).exceptionOrNull(),
                id.name,
            )
            assertIs<ProviderError.InvalidKey>(
                cleanup(id, engine).clean("hi", Mode.Dictate).exceptionOrNull(),
                id.name,
            )
        }
    }

    @Test
    fun tooManyRequestsMapsToRateLimitedForBothProviders() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            val engine = MockEngine { jsonResponse("""{"error":"slow"}""", HttpStatusCode.TooManyRequests) }

            assertIs<ProviderError.RateLimited>(
                cleanup(id, engine).clean("hi", Mode.Dictate).exceptionOrNull(),
                id.name,
            )
        }
    }
}
