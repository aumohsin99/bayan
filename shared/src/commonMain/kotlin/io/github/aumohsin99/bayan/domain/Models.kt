package io.github.aumohsin99.bayan.domain

/** Dictate = clean up what was said. Instruction = "Hey bot ..." (O-modes, RUNBOOK §2). */
enum class Mode { Dictate, Instruction }

/**
 * Language hint for speech-to-text. Auto lets the engine detect (best for mixed speech).
 * [code] is the ISO-639-1 code Whisper-style APIs accept. [label] is shown in Settings.
 */
enum class LanguageHint(val code: String?, val label: String) {
    Auto(null, "Auto-detect"),
    English("en", "English"),
    Urdu("ur", "Urdu (اردو)"),
}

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

/** AI services the user can pick (bring your own key, O41). [keyUrl] is where to create a key. */
enum class ProviderId(val label: String, val keyUrl: String, val canClean: Boolean = true) {
    Groq("Groq (free tier, fast)", "https://console.groq.com/keys"),
    OpenAI("OpenAI (paid)", "https://platform.openai.com/api-keys"),
    Gemini("Google Gemini (free tier)", "https://aistudio.google.com/app/apikey"),
    /** Speech to text only: its LLM gateway needs a funded balance, so it is not offered for cleanup. */
    AssemblyAi("AssemblyAI (speech only, free credit)", "https://www.assemblyai.com/dashboard/signup", canClean = false),
}

sealed class ProviderError(message: String) : Exception(message) {
    class MissingKey : ProviderError("No API key set")
    class InvalidKey : ProviderError("API key was rejected")
    class Network(cause: String) : ProviderError("Network problem: $cause")
    class RateLimited : ProviderError("Rate limited, try again shortly")
    class Server(code: Int, body: String) : ProviderError("Provider error $code: $body")
}

/** How the cleanup step should write its answer. */
data class CleanupOptions(
    val language: LanguageHint = LanguageHint.Auto,
    /** Urdu written in Latin letters instead of Urdu script (RUNBOOK §4). */
    val romanUrdu: Boolean = false,
)

/**
 * Every user setting (RUNBOOK §2 Settings, O35, O37, O38). Defaults = recommended out-of-the-box
 * behaviour: Groq for both steps, auto language, cleanup on, insert + clipboard on, history 10.
 */
data class AppSettings(
    val speechProvider: ProviderId = ProviderId.Groq,
    val cleanupProvider: ProviderId = ProviderId.Groq,
    val language: LanguageHint = LanguageHint.Auto,
    /** Off = paste the raw transcript as heard, no AI rewrite. */
    val cleanupEnabled: Boolean = true,
    val romanUrdu: Boolean = false,
    /** O1: type the text into the focused box. */
    val autoInsert: Boolean = true,
    /** O37: also copy to clipboard. */
    val copyToClipboard: Boolean = true,
    /** O44/VN5: FIFO history size. */
    val historyLimit: Int = 10,
)
