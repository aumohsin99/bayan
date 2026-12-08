package io.github.aumohsin99.bayan.domain.usecase

import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingStatus

/** Default number of recordings kept in history (O21, user-configurable). */
const val DEFAULT_HISTORY_LIMIT = 10

/**
 * Picks the recordings to delete so that history fits [limit].
 *
 * Oldest first (by createdAtMillis). Never picks a recording that is still in progress
 * (Recording, Saved, Processing) or a failed one that still has an automatic retry (O36).
 * Those stay even if that means history stays above the limit for a while.
 */
fun recordingsToPrune(all: List<Recording>, limit: Int): List<Recording> {
    val excess = all.size - limit
    if (excess <= 0) return emptyList()
    return all
        .sortedBy { it.createdAtMillis }
        .filter { isPrunable(it) }
        .take(excess)
}

private fun isPrunable(r: Recording): Boolean = when (r.status) {
    RecordingStatus.Recording, RecordingStatus.Saved, RecordingStatus.Processing -> false
    RecordingStatus.Failed -> !canAutoRetry(r)
    RecordingStatus.Done, RecordingStatus.NotProcessed -> true
}
