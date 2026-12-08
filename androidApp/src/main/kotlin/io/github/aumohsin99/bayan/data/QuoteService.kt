package io.github.aumohsin99.bayan.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A quote shown in Settings. ZenQuotes is English only. */
data class Quote(val text: String, val author: String)

@Serializable
private data class ZenQuote(val q: String = "", val a: String = "")

/**
 * Fetches one random quote from ZenQuotes (https://zenquotes.io/). Nothing is cached or stored.
 * Returns null on any error, non-success status or timeout, so the UI can simply hide the card.
 */
class QuoteService(private val http: HttpClient) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun randomQuote(): Quote? = try {
        withTimeoutOrNull(TIMEOUT_MILLIS) {
            val response = http.get(ENDPOINT)
            if (!response.status.isSuccess()) return@withTimeoutOrNull null
            json.decodeFromString<List<ZenQuote>>(response.bodyAsText())
                .firstOrNull { it.q.isNotBlank() }
                ?.let { Quote(text = it.q.trim(), author = it.a.trim()) }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val ENDPOINT = "https://zenquotes.io/api/random"
        const val TIMEOUT_MILLIS = 5_000L
    }
}
