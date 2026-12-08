package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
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

class MultiKeyValidatorTest {

    private fun MockRequestHandleScope.reply(status: HttpStatusCode, body: String = "{}") =
        respond(
            content = body,
            status = status,
            headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
        )

    private fun validator(engine: MockEngine) = MultiKeyValidator(createHttpClient(engine))

    @Test
    fun groqChecksModelsWithBearerKey() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            reply(HttpStatusCode.OK)
        }

        val result = validator(engine).validate(ProviderId.Groq, FAKE_KEY)

        assertTrue(result.isSuccess)
        val request = seen!!
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("api.groq.com", request.url.host)
        assertEquals("/openai/v1/models", request.url.encodedPath)
        assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun openAiChecksModelsWithBearerKey() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            reply(HttpStatusCode.OK)
        }

        assertTrue(validator(engine).validate(ProviderId.OpenAI, FAKE_KEY).isSuccess)

        val request = seen!!
        assertEquals("api.openai.com", request.url.host)
        assertEquals("/v1/models", request.url.encodedPath)
        assertEquals("Bearer $FAKE_KEY", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun geminiChecksModelsWithKeyHeader() = runTest {
        var seen: HttpRequestData? = null
        val engine = MockEngine { request ->
            seen = request
            reply(HttpStatusCode.OK)
        }

        assertTrue(validator(engine).validate(ProviderId.Gemini, FAKE_KEY).isSuccess)

        val request = seen!!
        assertEquals("generativelanguage.googleapis.com", request.url.host)
        assertEquals("/v1beta/models", request.url.encodedPath)
        assertEquals(FAKE_KEY, request.headers["x-goog-api-key"])
        assertEquals(null, request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun unauthorizedIsInvalidKeyForGroqAndOpenAi() = runTest {
        for (id in listOf(ProviderId.Groq, ProviderId.OpenAI)) {
            val engine = MockEngine { reply(HttpStatusCode.Unauthorized) }
            assertIs<ProviderError.InvalidKey>(validator(engine).validate(id, FAKE_KEY).exceptionOrNull(), id.name)
        }
    }

    @Test
    fun geminiBadKeyIsInvalidKey() = runTest {
        val engine = MockEngine {
            reply(
                HttpStatusCode.BadRequest,
                """{"error":{"message":"API key not valid. Please pass a valid API key."}}""",
            )
        }

        assertIs<ProviderError.InvalidKey>(validator(engine).validate(ProviderId.Gemini, FAKE_KEY).exceptionOrNull())
    }

    @Test
    fun otherGeminiBadRequestIsNotTreatedAsBadKey() = runTest {
        val engine = MockEngine { reply(HttpStatusCode.BadRequest, """{"error":"bad body"}""") }

        assertIs<ProviderError.Server>(validator(engine).validate(ProviderId.Gemini, FAKE_KEY).exceptionOrNull())
    }

    @Test
    fun rateLimitedIsReported() = runTest {
        val engine = MockEngine { reply(HttpStatusCode.TooManyRequests) }

        assertIs<ProviderError.RateLimited>(validator(engine).validate(ProviderId.OpenAI, FAKE_KEY).exceptionOrNull())
    }

    @Test
    fun blankKeyFailsWithoutRequest() = runTest {
        var calls = 0
        val engine = MockEngine {
            calls++
            reply(HttpStatusCode.OK)
        }

        assertIs<ProviderError.MissingKey>(validator(engine).validate(ProviderId.Groq, "  ").exceptionOrNull())
        assertEquals(0, calls)
    }
}
