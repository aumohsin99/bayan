package io.github.aumohsin99.bayan.domain

import kotlinx.coroutines.flow.Flow

/** Strategy: one implementation per speech engine (Groq Whisper, OpenAI, Gemini, on-device later). */
interface SpeechToTextProvider {
    val id: ProviderId
    /** [audioBytes] is the whole file (m4a/AAC). [fileName] carries the extension. */
    suspend fun transcribe(audioBytes: ByteArray, fileName: String, language: LanguageHint): Result<String>
}

/** Strategy: one implementation per text model. Turns raw speech text into clean text. */
interface TextCleanupProvider {
    val id: ProviderId
    suspend fun clean(rawTranscript: String, mode: Mode, options: CleanupOptions = CleanupOptions()): Result<String>
}

/** API keys (O41). Android impl encrypts with Keystore + Tink. Never log values. */
interface ApiKeyStore {
    suspend fun get(provider: ProviderId): String?
    suspend fun set(provider: ProviderId, key: String)
    suspend fun clear(provider: ProviderId)
    fun hasKey(provider: ProviderId): Flow<Boolean>
}

/** Checks a key by a cheap call (e.g. list models). One implementation handles every provider. */
interface KeyValidator {
    suspend fun validate(provider: ProviderId, key: String): Result<Unit>
}

/** User settings, persisted (DataStore on Android). */
interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun current(): AppSettings
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

/** History storage (O36, O44). Implementations must write durably before returning. */
interface RecordingRepository {
    fun observeAll(): Flow<List<Recording>>
    suspend fun get(id: String): Recording?
    suspend fun upsert(recording: Recording)
    /** Deletes the entry AND its audio. Callers must respect O36. */
    suspend fun delete(id: String)
    suspend fun readAudio(recording: Recording): ByteArray
}

/** Delivers final text to the user (O1, O37). Returns true if inserted into the focused field. */
interface TextSink {
    suspend fun deliver(text: String, insert: Boolean = true, copy: Boolean = true): Boolean
}
