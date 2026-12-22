package io.github.aumohsin99.bayan.data.assemblyai

import io.github.aumohsin99.bayan.data.createHttpClient
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.fakes.FakeKeyStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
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

class AssemblyAiSpeechToTextTest {

    private val audio = byteArrayOf(1, 2, 3)

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    @Test
    fun uploadThenCreateThenPollReturnsTrimmedText() = runTest {
        val calls = mutableListOf<String>()
        val engine = MockEngine { request ->
            calls += "${request.method.value} ${request.url.encodedPath}"
            when {
                request.url.encodedPath == "/v2/upload" -> json("""{"upload_url":"https://cdn.example/a"}""")
                request.method == HttpMethod.Post -> json("""{"id":"t1","status":"queued"}""")
                else -> json("""{"id":"t1","status":"completed","text":"  hello  "}""")
            }
        }
        val stt = AssemblyAiSpeechToText(createHttpClient(engine), FakeKeyStore(mapOf(ProviderId.AssemblyAi to FAKE_KEY)))

        val result = stt.transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertEquals("hello", result.getOrThrow())
        assertEquals(listOf("POST /v2/upload", "POST /v2/transcript", "GET /v2/transcript/t1"), calls)
    }

    @Test
    fun sendsKeyWithoutBearerPrefix() = runTest {
        var authHeader: String? = null
        val engine = MockEngine { request ->
            authHeader = request.headers[HttpHeaders.Authorization]
            if (request.method == HttpMethod.Post && request.url.encodedPath == "/v2/upload") {
                json("""{"upload_url":"https://cdn.example/a"}""")
            } else if (request.method == HttpMethod.Post) {
                json("""{"id":"t1","status":"queued"}""")
            } else {
                json("""{"id":"t1","status":"completed","text":"ok"}""")
            }
        }
        val stt = AssemblyAiSpeechToText(createHttpClient(engine), FakeKeyStore(mapOf(ProviderId.AssemblyAi to FAKE_KEY)))

        stt.transcribe(audio, "clip.m4a", LanguageHint.Urdu).getOrThrow()

        assertEquals(FAKE_KEY, authHeader)
    }

    @Test
    fun transcriptFailureIsReported() = runTest {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/v2/upload" -> json("""{"upload_url":"https://cdn.example/a"}""")
                request.method == HttpMethod.Post -> json("""{"id":"t1","status":"queued"}""")
                else -> json("""{"id":"t1","status":"error","error":"Audio file could not be decoded"}""")
            }
        }
        val stt = AssemblyAiSpeechToText(createHttpClient(engine), FakeKeyStore(mapOf(ProviderId.AssemblyAi to FAKE_KEY)))

        val result = stt.transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("could not be decoded") == true)
    }

    @Test
    fun rejectedKeyBecomesInvalidKeyError() = runTest {
        val engine = MockEngine { json("""{"error":"Authentication error"}""", HttpStatusCode.Unauthorized) }
        val stt = AssemblyAiSpeechToText(createHttpClient(engine), FakeKeyStore(mapOf(ProviderId.AssemblyAi to FAKE_KEY)))

        val result = stt.transcribe(audio, "clip.m4a", LanguageHint.Auto)

        assertIs<ProviderError.InvalidKey>(result.exceptionOrNull())
    }
}
