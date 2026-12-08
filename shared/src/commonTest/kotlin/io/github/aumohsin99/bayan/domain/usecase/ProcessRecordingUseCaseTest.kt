package io.github.aumohsin99.bayan.domain.usecase

import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.ProviderError
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingStatus
import io.github.aumohsin99.bayan.fakes.FakeCleanup
import io.github.aumohsin99.bayan.fakes.FakeRecordingRepository
import io.github.aumohsin99.bayan.fakes.FakeSink
import io.github.aumohsin99.bayan.fakes.FakeStt
import io.github.aumohsin99.bayan.fakes.networkFailure
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProcessRecordingUseCaseTest {

    private val repo = FakeRecordingRepository()
    private val stt = FakeStt()
    private val cleanup = FakeCleanup()
    private val sink = FakeSink()
    private val useCase = ProcessRecordingUseCase(repo, stt, cleanup, sink, clock = { 0L })

    private suspend fun seed(
        id: String = "r1",
        createdAt: Long = 1_000L,
        autoAttempts: Int = 0,
        status: RecordingStatus = RecordingStatus.Recording,
    ): Recording {
        val r = Recording(
            id = id,
            createdAtMillis = createdAt,
            audioPath = "audio/$id.m4a",
            status = status,
            autoAttempts = autoAttempts,
        )
        repo.upsert(r)
        repo.audio[id] = byteArrayOf(1, 2, 3)
        return r
    }

    @Test
    fun successSavesRawAndCleanTextAndDelivers() = runTest {
        seed()
        stt.result = Result.success("um hello there")
        cleanup.result = Result.success("Hello there.")

        val result = useCase("r1", isAutomatic = false)

        assertTrue(result.isSuccess)
        val stored = assertNotNull(repo.get("r1"))
        assertEquals(RecordingStatus.Done, stored.status)
        assertEquals("um hello there", stored.rawTranscript)
        assertEquals("Hello there.", stored.text)
        assertEquals(Mode.Dictate, stored.mode)
        assertNull(stored.errorMessage)
        assertEquals(listOf("Hello there."), sink.delivered)
    }

    @Test
    fun statusIsSavedBeforeEachStep() = runTest {
        seed()
        stt.result = Result.success("hello")
        cleanup.result = Result.success("Hello.")

        useCase("r1", isAutomatic = false)

        val statuses = repo.upserts.map { it.status }
        // Processing before STT, Processing with raw transcript before cleanup, then Done.
        assertEquals(
            listOf(RecordingStatus.Processing, RecordingStatus.Processing, RecordingStatus.Done),
            statuses.drop(repo.upserts.size - 3),
        )
        assertEquals("hello", repo.upserts[repo.upserts.size - 2].rawTranscript)
    }

    @Test
    fun instructionModeIsDetectedFromTranscript() = runTest {
        seed()
        stt.result = Result.success("Hey bot, write this more formally")

        useCase("r1", isAutomatic = false)

        assertEquals(listOf(Mode.Instruction), cleanup.modes)
        assertEquals(Mode.Instruction, repo.get("r1")?.mode)
    }

    @Test
    fun transcriptionFailureKeepsAudioAndMarksFailed() = runTest {
        seed()
        stt.result = Result.failure(networkFailure())

        val result = useCase("r1", isAutomatic = false)

        assertTrue(result.isFailure)
        assertIs<ProviderError.Network>(result.exceptionOrNull())
        val stored = assertNotNull(repo.get("r1"))
        assertEquals(RecordingStatus.Failed, stored.status)
        assertNotNull(stored.errorMessage)
        assertNull(stored.rawTranscript)
        // O36: audio is still there.
        assertTrue(repo.audio.containsKey("r1"))
        assertTrue(sink.delivered.isEmpty())
    }

    @Test
    fun cleanupFailureKeepsRawTranscript() = runTest {
        seed()
        stt.result = Result.success("raw words")
        cleanup.result = Result.failure(ProviderError.RateLimited())

        val result = useCase("r1", isAutomatic = false)

        assertTrue(result.isFailure)
        val stored = assertNotNull(repo.get("r1"))
        assertEquals(RecordingStatus.Failed, stored.status)
        assertEquals("raw words", stored.rawTranscript)
        assertNull(stored.text)
        assertTrue(sink.delivered.isEmpty())
        assertTrue(repo.audio.containsKey("r1"))
    }

    @Test
    fun unreadableAudioMarksFailedAndKeepsFile() = runTest {
        seed()
        repo.readAudioError = IllegalStateException("disk gone")

        val result = useCase("r1", isAutomatic = false)

        assertTrue(result.isFailure)
        assertEquals(RecordingStatus.Failed, repo.get("r1")?.status)
        assertFalse(stt.languages.isNotEmpty())
    }

    @Test
    fun automaticAttemptsAreCounted() = runTest {
        seed()
        stt.result = Result.failure(networkFailure())

        useCase("r1", isAutomatic = true)
        assertEquals(1, repo.get("r1")?.autoAttempts)
        assertTrue(canAutoRetry(assertNotNull(repo.get("r1"))))

        useCase("r1", isAutomatic = true)
        assertEquals(2, repo.get("r1")?.autoAttempts)
        assertFalse(canAutoRetry(assertNotNull(repo.get("r1"))))
    }

    @Test
    fun manualAttemptsDoNotUseUpAutomaticRetry() = runTest {
        seed()
        stt.result = Result.failure(networkFailure())

        useCase("r1", isAutomatic = false)
        useCase("r1", isAutomatic = false)
        useCase("r1", isAutomatic = false)

        val stored = assertNotNull(repo.get("r1"))
        assertEquals(0, stored.autoAttempts)
        assertTrue(canAutoRetry(stored))
    }

    @Test
    fun deliverFalseSkipsSink() = runTest {
        seed()
        stt.result = Result.success("hello")
        cleanup.result = Result.success("Hello.")

        useCase("r1", isAutomatic = false, deliver = false)

        assertEquals(RecordingStatus.Done, repo.get("r1")?.status)
        assertTrue(sink.delivered.isEmpty())
    }

    @Test
    fun missingRecordReturnsFailure() = runTest {
        val result = useCase("nope", isAutomatic = false)
        assertTrue(result.isFailure)
    }

    @Test
    fun canAutoRetryOnlyForFailedWithAttemptsLeft() {
        val base = Recording(id = "x", createdAtMillis = 0, audioPath = "a.m4a")
        assertFalse(canAutoRetry(base.copy(status = RecordingStatus.Failed, autoAttempts = 2)))
        assertTrue(canAutoRetry(base.copy(status = RecordingStatus.Failed, autoAttempts = 1)))
        assertFalse(canAutoRetry(base.copy(status = RecordingStatus.Done, autoAttempts = 0)))
    }
}
