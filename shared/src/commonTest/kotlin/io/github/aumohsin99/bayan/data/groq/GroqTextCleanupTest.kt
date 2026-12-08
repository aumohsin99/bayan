package io.github.aumohsin99.bayan.data.groq

import io.github.aumohsin99.bayan.data.createHttpClient
import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.fakes.FakeKeyStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val FAKE_KEY = "test-key-not-real"

class GroqTextCleanupTest {

    private fun MockRequestHandleScope.jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun cleanup(engine: MockEngine, key: String? = FAKE_KEY): GroqTextCleanup {
        val keys = FakeKeyStore(if (key == null) emptyMap() else mapOf(ProviderId.Groq to key))
        return GroqTextCleanup(createHttpClient(engine), keys)
    }

    private fun bodyText(request: HttpRequestData): String =
        (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    @Test
    fun successReturnsTrimmedContentAndSendsModelAndTranscript() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse(
                """{"choices":[{"message":{"role":"assistant","content":"  Hello there.  "}}]}""",
            )
        }

        val result = cleanup(engine).clean("um hello there", Mode.Dictate)

        assertEquals("Hello there.", result.getOrThrow())
        val request = seen!!
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/openai/v1/chat/completions", request.url.encodedPath)
        assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization])
        val body = bodyText(request)
        assertTrue(body.contains("openai/gpt-oss-120b") && body.contains("\"reasoning_effort\":\"low\""))
        assertTrue(body.contains("um hello there"))
        assertTrue(body.contains("\"temperature\":0.2"))
    }

    @Test
    fun instructionModeUsesInstructionPrompt() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse("""{"choices":[{"message":{"content":"Dear Sir, ..."}}]}""")
        }

        cleanup(engine).clean("Hey bot, reply politely", Mode.Instruction)

        assertTrue(bodyText(seen!!).contains("writing assistant"))
    }

    @Test
    fun unauthorizedMapsToInvalidKey() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"bad key"}""", HttpStatusCode.Unauthorized) }

        val result = cleanup(engine).clean("hi", Mode.Dictate)

        assertIs<ProviderError.InvalidKey>(result.exceptionOrNull())
    }

    @Test
    fun tooManyRequestsMapsToRateLimited() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"slow"}""", HttpStatusCode.TooManyRequests) }

        val result = cleanup(engine).clean("hi", Mode.Dictate)

        assertIs<ProviderError.RateLimited>(result.exceptionOrNull())
    }

    @Test
    fun missingKeyFailsBeforeAnyRequest() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            jsonResponse("""{"choices":[]}""")
        }

        val result = cleanup(engine, key = null).clean("hi", Mode.Dictate)

        assertIs<ProviderError.MissingKey>(result.exceptionOrNull())
        assertEquals(0, calls)
    }
}
