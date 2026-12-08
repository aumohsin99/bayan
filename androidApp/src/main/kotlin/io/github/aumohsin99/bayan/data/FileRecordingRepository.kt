package io.github.aumohsin99.bayan.data

import io.github.aumohsin99.bayan.domain.Mode
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Stores history on disk under [filesDir]/recordings/: `<id>.m4a` (audio) and `<id>.json` (metadata).
 * Metadata is written durably (temp file, fsync, rename) so an entry is never half-written (O36).
 * Audio files are only removed by [delete].
 */
class FileRecordingRepository(private val filesDir: File) : RecordingRepository {

    private val dir: File = File(filesDir, DIR_NAME)
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private val items = MutableStateFlow<List<Recording>>(emptyList())

    @Volatile
    private var loaded = false

    override fun observeAll(): Flow<List<Recording>> = flow {
        ensureLoaded()
        emitAll(items)
    }

    override suspend fun get(id: String): Recording? {
        ensureLoaded()
        return items.value.firstOrNull { it.id == id }
    }

    override suspend fun upsert(recording: Recording) {
        lock.withLock {
            loadLocked()
            withContext(Dispatchers.IO) {
                dir.mkdirs()
                val bytes = json.encodeToString(RecordingDto.serializer(), recording.toDto()).toByteArray(Charsets.UTF_8)
                writeDurably(jsonFileFor(recording.id), bytes)
            }
            items.value = (items.value.filterNot { it.id == recording.id } + recording)
                .sortedByDescending { it.createdAtMillis }
        }
    }

    override suspend fun delete(id: String) {
        lock.withLock {
            loadLocked()
            try {
                withContext(Dispatchers.IO) {
                    deleteOrThrow(jsonFileFor(id))
                    deleteOrThrow(File(dir, "$id.json.tmp"))
                    deleteOrThrow(audioFileFor(id))
                }
            } finally {
                items.value = items.value.filterNot { it.id == id }
            }
        }
    }

    /** Reads the audio bytes of [recording] from its file. */
    override suspend fun readAudio(recording: Recording): ByteArray = withContext(Dispatchers.IO) {
        audioFileFor(recording.id).readBytes()
    }

    /** Where the audio for [id] lives. The file may not exist yet. */
    fun audioFileFor(id: String): File = audioFileIn(filesDir, id)

    private fun jsonFileFor(id: String): File = File(dir, "$id.json")

    private suspend fun ensureLoaded() {
        if (!loaded) lock.withLock { loadLocked() }
    }

    /** Must be called while holding [lock]. */
    private suspend fun loadLocked() {
        if (loaded) return
        items.value = withContext(Dispatchers.IO) {
            dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".json") }
                .orEmpty()
                .mapNotNull { file ->
                    // A corrupt entry is skipped, never deleted; its audio stays on disk.
                    runCatching {
                        json.decodeFromString(RecordingDto.serializer(), file.readText()).toDomain()
                    }.getOrNull()
                }
                .sortedByDescending { it.createdAtMillis }
        }
        loaded = true
    }

    private fun writeDurably(target: File, bytes: ByteArray) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(bytes)
            out.flush()
            out.fd.sync()
        }
        try {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (e: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun deleteOrThrow(file: File) {
        if (file.exists() && !file.delete()) throw IOException("Could not delete ${file.name}")
    }

    companion object {
        private const val DIR_NAME = "recordings"

        /** Audio file location for [id], shared by the recorder service and the repository. */
        fun audioFileIn(filesDir: File, id: String): File = File(File(filesDir, DIR_NAME), "$id.m4a")
    }
}

/** On-disk shape of one history entry. Enums are stored by name so the domain enums need no annotations. */
@Serializable
private data class RecordingDto(
    val id: String,
    val createdAtMillis: Long,
    val audioPath: String,
    val durationMillis: Long = 0,
    val status: String,
    val rawTranscript: String? = null,
    val text: String? = null,
    val mode: String? = null,
    val errorMessage: String? = null,
    val autoAttempts: Int = 0,
)

private fun Recording.toDto(): RecordingDto = RecordingDto(
    id = id,
    createdAtMillis = createdAtMillis,
    audioPath = audioPath,
    durationMillis = durationMillis,
    status = status.name,
    rawTranscript = rawTranscript,
    text = text,
    mode = mode?.name,
    errorMessage = errorMessage,
    autoAttempts = autoAttempts,
)

private fun RecordingDto.toDomain(): Recording = Recording(
    id = id,
    createdAtMillis = createdAtMillis,
    audioPath = audioPath,
    durationMillis = durationMillis,
    status = RecordingStatus.valueOf(status),
    rawTranscript = rawTranscript,
    text = text,
    mode = mode?.let { Mode.valueOf(it) },
    errorMessage = errorMessage,
    autoAttempts = autoAttempts,
)
