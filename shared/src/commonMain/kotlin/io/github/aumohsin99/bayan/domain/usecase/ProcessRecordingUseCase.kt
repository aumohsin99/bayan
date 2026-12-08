package io.github.aumohsin99.bayan.domain.usecase

import io.github.aumohsin99.bayan.data.prompts.detectMode
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import io.github.aumohsin99.bayan.domain.SpeechToTextProvider
import io.github.aumohsin99.bayan.domain.TextCleanupProvider
import io.github.aumohsin99.bayan.domain.TextSink

/** Automatic attempts allowed per recording: the first try plus one automatic retry (O36, VN22). */
private const val MAX_AUTO_ATTEMPTS = 2

/** True when a failed recording still has its one automatic retry left. */
fun canAutoRetry(r: Recording): Boolean =
    r.status == RecordingStatus.Failed && r.autoAttempts < MAX_AUTO_ATTEMPTS

/**
 * Runs speech to text, then cleanup, for one recording.
 *
 * O36: audio is never deleted here. Every status change is written to the repository before the
 * next network step, so a crash or failure leaves the recording and its audio in place.
 */
class ProcessRecordingUseCase(
    private val repo: RecordingRepository,
    private val stt: SpeechToTextProvider,
    private val cleanup: TextCleanupProvider,
    private val sink: TextSink,
    /** Injected for callers that stamp times. Not read here: [Recording] has no update timestamp. */
    private val clock: () -> Long,
) {

    suspend operator fun invoke(id: String, isAutomatic: Boolean, deliver: Boolean = true): Result<Recording> {
        val loaded = repo.get(id)
            ?: return Result.failure(NoSuchElementException("Recording $id not found"))

        var current = loaded.copy(
            status = RecordingStatus.Processing,
            errorMessage = null,
            autoAttempts = loaded.autoAttempts + if (isAutomatic) 1 else 0,
        )
        repo.upsert(current)

        val audio = try {
            repo.readAudio(current)
        } catch (e: Exception) {
            return fail(current, e.message ?: "Could not read the audio file")
        }

        val raw = stt.transcribe(audio, fileNameOf(current), LanguageHint.Auto).getOrElse { error ->
            return fail(current, error.message ?: "Transcription failed", error)
        }

        // Save the transcript before cleanup, so a cleanup failure never loses it.
        current = current.copy(rawTranscript = raw)
        repo.upsert(current)

        val mode = detectMode(raw)
        current = current.copy(mode = mode)

        val text = cleanup.clean(raw, mode).getOrElse { error ->
            return fail(current, error.message ?: "Cleanup failed", error)
        }

        current = current.copy(
            text = text,
            status = RecordingStatus.Done,
            errorMessage = null,
        )
        repo.upsert(current)

        if (deliver) sink.deliver(text)
        return Result.success(current)
    }

    private suspend fun fail(current: Recording, message: String, cause: Throwable? = null): Result<Recording> {
        val failed = current.copy(status = RecordingStatus.Failed, errorMessage = message)
        repo.upsert(failed)
        return Result.failure(cause ?: IllegalStateException(message))
    }

    /** The file name carries the extension (.m4a) that the speech provider uses for the content type. */
    private fun fileNameOf(r: Recording): String =
        r.audioPath.substringAfterLast('/').substringAfterLast('\\').ifEmpty { "${r.id}.m4a" }
}
