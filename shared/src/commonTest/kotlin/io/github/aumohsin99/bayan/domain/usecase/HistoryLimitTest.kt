package io.github.aumohsin99.bayan.domain.usecase

import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HistoryLimitTest {

    private fun rec(
        id: String,
        createdAt: Long,
        status: RecordingStatus = RecordingStatus.Done,
        autoAttempts: Int = 0,
    ) = Recording(
        id = id,
        createdAtMillis = createdAt,
        audioPath = "$id.m4a",
        status = status,
        autoAttempts = autoAttempts,
    )

    @Test
    fun defaultLimitIsTen() {
        assertEquals(10, DEFAULT_HISTORY_LIMIT)
    }

    @Test
    fun nothingPrunedAtOrBelowLimit() {
        val all = (1..10).map { rec("r$it", it.toLong()) }
        assertTrue(recordingsToPrune(all, limit = 10).isEmpty())
        assertTrue(recordingsToPrune(all.take(3), limit = 10).isEmpty())
    }

    @Test
    fun oldestFirstBeyondLimit() {
        val all = (1..12).map { rec("r$it", it.toLong()) }
        val pruned = recordingsToPrune(all, limit = 10).map { it.id }
        assertEquals(listOf("r1", "r2"), pruned)
    }

    @Test
    fun orderFollowsCreationTimeNotListOrder() {
        val all = listOf(rec("new", 300), rec("old", 100), rec("mid", 200))
        val pruned = recordingsToPrune(all, limit = 2).map { it.id }
        assertEquals(listOf("old"), pruned)
    }

    @Test
    fun inProgressItemsAreNeverPruned() {
        val all = listOf(
            rec("recording", 1, RecordingStatus.Recording),
            rec("saved", 2, RecordingStatus.Saved),
            rec("processing", 3, RecordingStatus.Processing),
            rec("done1", 4),
            rec("done2", 5),
        )
        val pruned = recordingsToPrune(all, limit = 3).map { it.id }
        assertEquals(listOf("done1", "done2"), pruned)
    }

    @Test
    fun failedWithAutoRetryLeftIsKept() {
        val all = listOf(
            rec("retryable", 1, RecordingStatus.Failed, autoAttempts = 1),
            rec("exhausted", 2, RecordingStatus.Failed, autoAttempts = 2),
            rec("done", 3),
        )
        val pruned = recordingsToPrune(all, limit = 2).map { it.id }
        assertEquals(listOf("exhausted"), pruned)
    }

    @Test
    fun keepsLimitWhenProtectedItemsFill() {
        val all = listOf(
            rec("a", 1, RecordingStatus.Processing),
            rec("b", 2, RecordingStatus.Processing),
            rec("c", 3, RecordingStatus.Done),
        )
        // Only one prunable item, and the excess is 2: prune what is allowed, nothing more.
        assertEquals(listOf("c"), recordingsToPrune(all, limit = 1).map { it.id })
    }
}
