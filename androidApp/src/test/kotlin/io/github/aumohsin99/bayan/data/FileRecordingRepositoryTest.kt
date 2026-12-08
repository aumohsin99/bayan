package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileRecordingRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun entry(id: String, createdAt: Long) = Recording(
        id = id,
        createdAtMillis = createdAt,
        audioPath = "unused",
        durationMillis = 1500,
        status = RecordingStatus.Done,
        rawTranscript = "raw text",
        text = "clean text",
        mode = Mode.Dictate,
        autoAttempts = 1,
    )

    @Test
    fun entriesSurviveRestartWithANewRepository() {
        runBlocking {
            val first = FileRecordingRepository(folder.root)
            first.upsert(entry("a", 100))
            first.upsert(entry("b", 200))

            val reloaded = FileRecordingRepository(folder.root)
            assertEquals(listOf(entry("b", 200), entry("a", 100)), reloaded.observeAll().first())
        }
    }

    @Test
    fun deleteRemovesJsonAndAudio() {
        runBlocking {
            val repo = FileRecordingRepository(folder.root)
            repo.upsert(entry("a", 100))
            repo.audioFileFor("a").writeBytes(byteArrayOf(1, 2, 3))

            repo.delete("a")

            assertFalse(File(folder.root, "recordings/a.json").exists())
            assertFalse(repo.audioFileFor("a").exists())
            assertTrue(FileRecordingRepository(folder.root).observeAll().first().isEmpty())
        }
    }

    @Test
    fun readAudioReturnsTheStoredBytes() {
        runBlocking {
            val repo = FileRecordingRepository(folder.root)
            val item = entry("a", 100)
            repo.upsert(item)
            repo.audioFileFor("a").writeBytes(byteArrayOf(9, 8, 7))

            assertArrayEquals(byteArrayOf(9, 8, 7), repo.readAudio(item))
        }
    }

    @Test
    fun observeAllIsSortedNewestFirst() {
        runBlocking {
            val repo = FileRecordingRepository(folder.root)
            repo.upsert(entry("middle", 200))
            repo.upsert(entry("oldest", 100))
            repo.upsert(entry("newest", 300))

            assertEquals(
                listOf("newest", "middle", "oldest"),
                repo.observeAll().first().map { it.id },
            )
        }
    }
}
