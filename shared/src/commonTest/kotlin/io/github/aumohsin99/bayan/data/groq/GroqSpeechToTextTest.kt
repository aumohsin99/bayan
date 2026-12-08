package io.github.aumohsin99.bayan.data.groq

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

class GroqSpeechToTextTest {

    private val audio = byteArrayOf(0, 1, 2, 3)

    private fun MockRequestHandleScope.jsonResponse(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun stt(engine: MockEngine, key: String? = FAKE_KEY): GroqSpeechToText {
        val keys = FakeKeyStore(if (key == null) emptyMap() else mapOf(ProviderId.Groq to key))
        return GroqSpeechToText(createHttpClient(engine), keys)
    }

    /** Regression: Groq answered 400 "file or url must be provided" when the part header was wrong. */
    @Test
    fun filePartIsNamedFileWithFilename() = runTest {
        var body = ""
        val engine = MockEngine { request ->
            body = request.body.toByteArray().decodeToString()
            jsonResponse("""{"text":"ok"}""")
        }

        stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).getOrThrow()

        // Exactly one disposition for the file part, with name=file and the filename.
        assertTrue(Regex("""Content-Disposition: form-data; name="?file"?; filename="clip\.m4a"""").containsMatchIn(body), body)
        assertEquals(1, Regex("Content-Disposition").findAll(body.substringAfter("name=temperature")).count(), body)
        assertTrue(Regex("""name="?model"?""").containsMatchIn(body), body)
    }

    @Test
    fun emptyAudioFailsWithoutCallingGroq() = runTest {
        var called = false
        val engine = MockEngine { called = true; jsonResponse("""{"text":"x"}""") }

        val result = stt(engine).transcribe(ByteArray(0), "clip.m4a", LanguageHint.Auto)

        assertTrue(result.isFailure)
        assertTrue(!called)
    }

    @Test
    fun successReturnsTrimmedTranscriptAndSendsAuthAndMultipart() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            jsonResponse("""{"text":"  hello from whisper  "}""")
        }

        val result = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertEquals("hello from whisper", result.getOrThrow())
        val request = seen!!
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("api.groq.com", request.url.host)
        assertEquals("/openai/v1/audio/transcriptions", request.url.encodedPath)
        assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization])
        assertTrue(request.body.contentType?.match(ContentType.MultiPart.FormData) == true)
    }

    @Test
    fun unauthorizedMapsToInvalidKey() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"invalid key"}""", HttpStatusCode.Unauthorized) }

        val result = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.InvalidKey>(result.exceptionOrNull())
    }

    @Test
    fun tooManyRequestsMapsToRateLimited() = runTest {
        val engine = MockEngine { jsonResponse("""{"error":"slow down"}""", HttpStatusCode.TooManyRequests) }

        val result = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.RateLimited>(result.exceptionOrNull())
    }

    @Test
    fun otherErrorMapsToServerWithTruncatedBody() = runTest {
        val engine = MockEngine { jsonResponse("x".repeat(1000), HttpStatusCode.InternalServerError) }

        val error = stt(engine).transcribe(audio, "clip.m4a", LanguageHint.Auto).exceptionOrNull()

        val server = assertIs<ProviderError.Server>(error)
        assertTrue(server.message!!.startsWith("Provider error 500"))
        assertTrue(server.message!!.length < 400, "error body must be cut to 300 characters")
    }

    @Test
    fun missingKeyFailsBeforeAnyRequest() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            jsonResponse("""{"text":"x"}""")
        }

        val result = stt(engine, key = null).transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.MissingKey>(result.exceptionOrNull())
        assertEquals(0, calls)
    }
}
