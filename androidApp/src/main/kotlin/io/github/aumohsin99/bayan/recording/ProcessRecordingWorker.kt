package io.github.aumohsin99.bayan.recording

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.usecase.ProcessRecordingUseCase
import io.github.aumohsin99.bayan.domain.usecase.canAutoRetry
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/**
 * Runs one automatic transcription attempt once the network is back. Only one automatic
 * attempt is allowed when it fails for good (VN22); after that the user decides (Retry/Discard).
 */
class ProcessRecordingWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params), KoinComponent {

    private val process: ProcessRecordingUseCase by inject()
    private val repository: RecordingRepository by inject()

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_ID) ?: return Result.failure()
        if (process(id, isAutomatic = true).isSuccess) return Result.success()

        val recording = repository.get(id) ?: return Result.success()
        // Failed items stay in History for a manual Retry, so a failure here is not a reason to fail the work.
        return if (canAutoRetry(recording)) Result.retry() else Result.success()
    }

    companion object {
        const val KEY_ID = "id"

        /** Queues processing of one recording. Duplicate requests for the same id are ignored. */
        fun enqueue(context: Context, id: String) {
            val request = OneTimeWorkRequestBuilder<ProcessRecordingWorker>()
                .setInputData(workDataOf(KEY_ID to id))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("process-$id", ExistingWorkPolicy.KEEP, request)
        }
    }
}
