package io.github.aumohsin99.bayan.domain

/** Dictate = clean up what was said. Instruction = "Hey bot ..." (O-modes, RUNBOOK §2). */
enum class Mode { Dictate, Instruction }

/** Language hint for speech-to-text. Auto lets the engine detect (mixed EN/UR). */
enum class LanguageHint(val code: String?) { Auto(null), English("en"), Urdu("ur") }

/**
 * Lifecycle of one recording (ARCHITECTURE §0.3). O36: the entry exists from Recording onward,
 * and audio is only ever deleted by the history limit or the user, never by a failure.
 */
enum class RecordingStatus { Recording, Saved, Processing, Done, Failed, NotProcessed }

data class Recording(
    val id: String,
    val createdAtMillis: Long,
    val audioPath: String,
    val durationMillis: Long = 0,
    val status: RecordingStatus = RecordingStatus.Recording,
    val rawTranscript: String? = null,
    val text: String? = null,
    val mode: Mode? = null,
    val errorMessage: String? = null,
    /** Automatic attempts so far. O36/VN22: at most one automatic retry. */
    val autoAttempts: Int = 0,
)

enum class ProviderId { Groq, Gemini }

sealed class ProviderError(message: String) : Exception(message) {
    class MissingKey : ProviderError("No API key set")
    class InvalidKey : ProviderError("API key was rejected")
    class Network(cause: String) : ProviderError("Network problem: $cause")
    class RateLimited : ProviderError("Rate limited, try again shortly")
    class Server(code: Int, body: String) : ProviderError("Provider error $code: $body")
}
