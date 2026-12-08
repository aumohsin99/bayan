package io.github.aumohsin99.bayan.data.gemini

import io.github.aumohsin99.bayan.data.createHttpClient
import io.github.aumohsin99.bayan.domain.LanguageHint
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
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val FAKE_KEY = "test-key-not-real"

class GeminiSpeechToTextTest {

    private val audio = byteArrayOf(0, 1, 2, 3)

    private fun MockRequestHandleScope.jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun stt(engine: MockEngine, key: String? = FAKE_KEY): GeminiSpeechToText {
        val keys = FakeKeyStore(if (key == null) emptyMap() else mapOf(ProviderId.Gemini to key))
        return GeminiSpeechToText(createHttpClient(engine), keys)
    }

    @Test
    fun successJoinsTextPartsAndSendsKeyHeaderAndInlineAudio() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse(
                """{"candidates":[{"content":{"role":"model","parts":[{"text":"  hello "},{"text":"there  "}]}}]}""",
            )
        }

        val result = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.English)

        assertEquals("hello there", result.getOrThrow())
        val request = seen!!
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("generativelanguage.googleapis.com", request.url.host)
        assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", request.url.encodedPath)
        assertEquals(FAKE_KEY, request.headers["x-goog-api-key"])
        assertEquals(null, request.headers[HttpHeaders.Authorization])
        val body = (request.body as io.ktor.http.content.OutgoingContent.ByteArrayContent).bytes().decodeToString()
        assertTrue(body.contains("\"inline_data\""), body)
        assertTrue(body.contains("\"mime_type\":\"audio/mp4\""), body)
        assertTrue(body.contains("\"data\":\"AAECAw==\""), "base64 of 0,1,2,3 is AAECAw==: $body")
        assertTrue(body.contains("Language: English."), body)
        assertTrue(!body.contains("system_instruction"), body)
    }

    @Test
    fun autoLanguageLeavesLanguageOutOfPrompt() = runTest {
        var body = ""
        val engine = MockEngine { request ->
            body = request.body.toByteArray().decodeToString()
            jsonResponse("""{"candidates":[{"content":{"parts":[{"text":"ok"}]}}]}""")
        }

        stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).getOrThrow()

        assertTrue(!body.contains("Language:"), body)
    }

    @Test
    fun badKeyMapsToInvalidKey() = runTest {
        val engine = MockEngine {
            jsonResponse(
                """{"error":{"code":400,"message":"API key not valid. Please pass a valid API key."}}""",
                HttpStatusCode.BadRequest,
            )
        }

        val result = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.InvalidKey>(result.exceptionOrNull())
    }

    @Test
    fun forbiddenMapsToInvalidKey() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"denied"}""", HttpStatusCode.Forbidden) }

        assertIs<ProviderError.InvalidKey>(stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).exceptionOrNull())
    }

    @Test
    fun tooManyRequestsMapsToRateLimited() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"quota"}""", HttpStatusCode.TooManyRequests) }

        assertIs<ProviderError.RateLimited>(stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).exceptionOrNull())
    }

    @Test
    fun otherErrorMapsToServerWithTruncatedBody() = runTest {
        val engine = MockEngine { jsonResponse("x".repeat(1000), HttpStatusCode.InternalServerError) }

        val server = assertIs<ProviderError.Server>(
            stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).exceptionOrNull(),
        )
        assertTrue(server.message!!.startsWith("Provider error 500"))
        assertTrue(server.message!!.length < 400, "error body must be cut to 300 characters")
    }

    @Test
    fun missingKeyFailsBeforeAnyRequest() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            jsonResponse("{}")
        }

        val result = stt(engine, key = null).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.MissingKey>(result.exceptionOrNull())
        assertEquals(0, calls)
    }
}
