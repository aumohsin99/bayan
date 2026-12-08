package io.github.aumohsin99.bayan.recording

import android.content.Context
import io.github.aumohsin99.bayan.data.FileRecordingRepository
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Run on app start. Entries left in Recording or Processing were cut off by a kill or reboot.
 * Their audio is never deleted; only the status is repaired.
 */
class RecoveryManager(
    private val repository: RecordingRepository,
    private val context: Context,
) {

    suspend fun recover() {
        val all = repository.observeAll().first()
        for (recording in all) {
            val updated = repair(recording) ?: continue
            repository.upsert(updated)
        }
        repository.observeAll().first()
            .filter { it.status == RecordingStatus.Saved }
            .forEach { ProcessRecordingWorker.enqueue(context, it.id) }
    }

    private suspend fun repair(recording: Recording): Recording? {
        val status = recording.status
        if (status != RecordingStatus.Recording && status != RecordingStatus.Processing) return null
        val hasAudio = withContext(Dispatchers.IO) {
            FileRecordingRepository.audioFileIn(context.filesDir, recording.id)
                .let { it.exists() && it.length() > 0 }
        }
        return when {
            status == RecordingStatus.Recording && hasAudio ->
                recording.copy(status = RecordingStatus.Saved, errorMessage = null)
            status == RecordingStatus.Processing && hasAudio ->
                recording.copy(status = RecordingStatus.Failed, errorMessage = "Interrupted, tap Retry")
            else ->
                recording.copy(status = RecordingStatus.NotProcessed, errorMessage = "Recording was interrupted")
        }
    }
}
