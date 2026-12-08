package io.github.aumohsin99.bayan.data.gemini

import io.github.aumohsin99.bayan.data.createHttpClient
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
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val FAKE_KEY = "test-key-not-real"

class GeminiTextCleanupTest {

    private fun MockRequestHandleScope.jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun cleanup(engine: MockEngine, key: String? = FAKE_KEY): GeminiTextCleanup {
        val keys = FakeKeyStore(if (key == null) emptyMap() else mapOf(ProviderId.Gemini to key))
        return GeminiTextCleanup(createHttpClient(engine), keys)
    }

    @Test
    fun successParsesCandidateAndSendsSystemInstructionAndUserText() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse("""{"candidates":[{"content":{"role":"model","parts":[{"text":"  Hello there.  "}]}}]}""")
        }

        val result = cleanup(engine).clean("um hello there", Mode.Dictate, CleanupOptions(LanguageHint.English))

        assertEquals("Hello there.", result.getOrThrow())
        val request = seen!!
        assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", request.url.encodedPath)
        assertEquals(FAKE_KEY, request.headers["x-goog-api-key"])
        val body = (request.body as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes().decodeToString()
        assertTrue(body.contains("\"system_instruction\""), body)
        assertTrue(body.contains("The speaker is using English."), body)
        assertTrue(body.contains("\"role\":\"user\""), body)
        assertTrue(body.contains("um hello there"), body)
        assertTrue(!body.contains("\"inline_data\""), "cleanup sends text only")
    }

    @Test
    fun instructionModeUsesInstructionPrompt() = runTest {
        var body = ""
        val engine = MockEngine { request ->
            body = request.body.toByteArray().decodeToString()
            jsonResponse("""{"candidates":[{"content":{"parts":[{"text":"Dear Sir"}]}}]}""")
        }

        cleanup(engine).clean("Hey bot, reply politely", Mode.Instruction)

        assertTrue(body.contains("writing assistant"), body)
    }

    @Test
    fun badKeyMapsToInvalidKey() = runTest {
        val engine = MockEngine {
            jsonResponse("""{"error":{"message":"API key not valid. Please pass a valid API key."}}""", HttpStatusCode.BadRequest)
        }

        assertIs<ProviderError.InvalidKey>(cleanup(engine).clean("hi", Mode.Dictate).exceptionOrNull())
    }

    @Test
    fun unauthorizedMapsToInvalidKey() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"no"}""", HttpStatusCode.Unauthorized) }

        assertIs<ProviderError.InvalidKey>(cleanup(engine).clean("hi", Mode.Dictate).exceptionOrNull())
    }

    @Test
    fun tooManyRequestsMapsToRateLimited() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"quota"}""", HttpStatusCode.TooManyRequests) }

        assertIs<ProviderError.RateLimited>(cleanup(engine).clean("hi", Mode.Dictate).exceptionOrNull())
    }

    @Test
    fun emptyCandidatesIsServerError() = runTest {
        val engine = MockEngine { jsonResponse("""{"candidates":[]}""") }

        assertIs<ProviderError.Server>(cleanup(engine).clean("hi", Mode.Dictate).exceptionOrNull())
    }

    @Test
    fun missingKeyFailsBeforeAnyRequest() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            jsonResponse("{}")
        }

        val result = cleanup(engine, key = null).clean("hi", Mode.Dictate)

        assertIs<ProviderError.MissingKey>(result.exceptionOrNull())
        assertEquals(0, calls)
    }
}
