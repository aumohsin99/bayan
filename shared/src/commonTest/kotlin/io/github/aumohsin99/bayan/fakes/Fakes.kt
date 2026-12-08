package io.github.aumohsin99.bayan.fakes

import io.github.aumohsin99.bayan.domain.ApiKeyStore
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.github.aumohsin99.bayan.domain.TextCleanupProvider
import io.github.aumohsin99.bayan.domain.TextSink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory history. Every upsert is recorded so tests can check the order of status writes. */
class FakeRecordingRepository : RecordingRepository {
    private val items = MutableStateFlow<Map<String, Recording>>(emptyMap())
    val audio = mutableMapOf<String, ByteArray>()
    val upserts = mutableListOf<Recording>()
    var readAudioError: Throwable? = null

    val all: List<Recording> get() = items.value.values.toList()

    override fun observeAll(): Flow<List<Recording>> =
        items.map { map -> map.values.sortedBy { it.createdAtMillis } }

    override suspend fun get(id: String): Recording? = items.value[id]

    override suspend fun upsert(recording: Recording) {
        items.value = items.value + (recording.id to recording)
        upserts += recording
    }

    override suspend fun delete(id: String) {
        items.value = items.value - id
        audio.remove(id)
    }

    override suspend fun readAudio(recording: Recording): ByteArray {
        readAudioError?.let { throw it }
        return audio[recording.id] ?: error("No audio for ${recording.id}")
    }
}

/** Keys live in memory only. Values are fake and never reach a real provider. */
class FakeKeyStore(initial: Map<ProviderId, String> = emptyMap()) : ApiKeyStore {
    private val keys = MutableStateFlow(initial)

    override suspend fun get(provider: ProviderId): String? = keys.value[provider]

    override suspend fun set(provider: ProviderId, key: String) {
        keys.value = keys.value + (provider to key)
    }

    override suspend fun clear(provider: ProviderId) {
        keys.value = keys.value - provider
    }

    override fun hasKey(provider: ProviderId): Flow<Boolean> =
        keys.map { it.containsKey(provider) }
}

class FakeSink : TextSink {
    val delivered = mutableListOf<String>()

    override suspend fun deliver(text: String): Boolean {
        delivered += text
        return true
    }
}

class FakeStt(var result: Result<String> = Result.success("raw text")) : SpeechToTextProvider {
    override val id: ProviderId = ProviderId.Groq
    val languages = mutableListOf<LanguageHint>()

    override suspend fun transcribe(audioBytes: ByteArray, fileName: String, language: LanguageHint): Result<String> {
        languages += language
        return result
    }
}

class FakeCleanup(var result: Result<String> = Result.success("clean text")) : TextCleanupProvider {
    override val id: ProviderId = ProviderId.Groq
    val modes = mutableListOf<Mode>()
    val inputs = mutableListOf<String>()

    override suspend fun clean(rawTranscript: String, mode: Mode): Result<String> {
        inputs += rawTranscript
        modes += mode
        return result
    }
}

/** A provider failure used by tests. */
fun networkFailure(): ProviderError.Network = ProviderError.Network("offline")
