package io.github.aumohsin99.bayan.ui.home

import android.content.Context
import android.media.MediaPlayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.recording.ProcessRecordingWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/** State of the single active player. Only one recording plays at a time (O44). */
data class PlaybackState(
    val id: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
)

/** Home = History (O44). Lists recordings and plays their audio. */
class HomeViewModel(
    private val repository: RecordingRepository,
    private val context: Context,
) : ViewModel() {

    val recordings: StateFlow<List<Recording>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _playback = MutableStateFlow<PlaybackState?>(null)
    val playback: StateFlow<PlaybackState?> = _playback.asStateFlow()

    /** Recordings whose audio file is missing or could not be played. Cards show "Audio unavailable". */
    private val _unavailable = MutableStateFlow<Set<String>>(emptySet())
    val unavailableIds: StateFlow<Set<String>> = _unavailable.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var player: MediaPlayer? = null
    private var playerId: String? = null
    private var prepared = false
    private var progressJob: Job? = null

    /** Play or pause the given recording. Starting another one stops the current one. */
    fun togglePlay(recording: Recording) {
        if (playerId == recording.id && player != null) {
            if (!prepared) return // still loading
            if (_playback.value?.isPlaying == true) pausePlayback() else startPlayback()
            return
        }
        load(recording, startPlaying = true, startAtMs = 0L)
    }

    /**
     * Moves the playhead. While playing, playback continues from the new spot.
     * While paused, only the position changes. A card that is not loaded is loaded paused.
     */
    fun seek(recording: Recording, positionMs: Long) {
        if (playerId != recording.id || player == null) {
            load(recording, startPlaying = false, startAtMs = positionMs)
            return
        }
        if (!prepared) return // still loading; the drag is ignored
        val p = player ?: return
        val total = _playback.value?.durationMs ?: 0L
        val target = if (total > 0) positionMs.coerceIn(0L, total) else positionMs.coerceAtLeast(0L)
        try {
            p.seekTo(target.toInt())
        } catch (e: IllegalStateException) {
            fail(recording.id)
            return
        }
        updateState { it.copy(positionMs = target) }
    }

    /** Stops playback and clears the active player. */
    fun stop() = releasePlayer()

    /** Runs the AI cleanup again (used by "Process again" and "Retry"). */
    fun process(recordingId: String) {
        ProcessRecordingWorker.enqueue(context.applicationContext, recordingId)
    }

    /** Deletes the entry and its audio (O36: only the user does this). */
    fun delete(recording: Recording) {
        if (playerId == recording.id) releasePlayer()
        _unavailable.update { it - recording.id }
        viewModelScope.launch {
            try {
                repository.delete(recording.id)
            } catch (e: Exception) {
                _messages.tryEmit("Could not delete this recording.")
            }
        }
    }

    /** Creates a new player for [recording], replacing any current one. */
    private fun load(recording: Recording, startPlaying: Boolean, startAtMs: Long) {
        releasePlayer()
        _unavailable.update { it - recording.id }
        val file = File(recording.audioPath)
        if (!file.exists()) {
            _unavailable.update { it + recording.id }
            return
        }

        val p = MediaPlayer()
        player = p
        playerId = recording.id
        _playback.value = PlaybackState(recording.id, isPlaying = false, positionMs = startAtMs, durationMs = recording.durationMillis)
        try {
            p.setDataSource(file.absolutePath)
            p.setOnPreparedListener { mp ->
                if (mp !== player) return@setOnPreparedListener
                prepared = true
                val total = mp.duration.toLong().takeIf { it > 0 } ?: recording.durationMillis
                val startAt = startAtMs.coerceIn(0L, total.coerceAtLeast(0L))
                if (startAt > 0) mp.seekTo(startAt.toInt())
                updateState { it.copy(durationMs = total, positionMs = startAt) }
                if (startPlaying) startPlayback()
            }
            p.setOnCompletionListener { mp ->
                if (mp !== player) return@setOnCompletionListener
                stopProgress()
                try {
                    mp.seekTo(0)
                } catch (_: IllegalStateException) {
                    // Player is in a state where seeking is not allowed: the next play starts from the beginning anyway.
                }
                updateState { it.copy(isPlaying = false, positionMs = 0L) }
            }
            p.setOnErrorListener { mp, _, _ ->
                if (mp === player) fail(recording.id)
                true
            }
            p.prepareAsync()
        } catch (e: IOException) {
            fail(recording.id)
        } catch (e: IllegalStateException) {
            fail(recording.id)
        } catch (e: IllegalArgumentException) {
            fail(recording.id)
        } catch (e: SecurityException) {
            fail(recording.id)
        }
    }

    private fun startPlayback() {
        val p = player ?: return
        try {
            p.start()
        } catch (e: IllegalStateException) {
            fail(playerId ?: return)
            return
        }
        updateState { it.copy(isPlaying = true) }
        startProgress()
    }

    private fun pausePlayback() {
        val p = player ?: return
        try {
            p.pause()
        } catch (e: IllegalStateException) {
            fail(playerId ?: return)
            return
        }
        stopProgress()
        val position = currentPosition(p)
        updateState { it.copy(isPlaying = false, positionMs = position ?: it.positionMs) }
    }

    /** Ticks the position every 200 ms while playing. */
    private fun startProgress() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                delay(200)
                val p = player ?: return@launch
                val position = currentPosition(p) ?: return@launch
                updateState { it.copy(positionMs = position) }
            }
        }
    }

    private fun stopProgress() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun currentPosition(p: MediaPlayer): Long? =
        try {
            p.currentPosition.toLong()
        } catch (_: IllegalStateException) {
            null
        }

    /** Playback failed for this recording: release the player and show "Audio unavailable". */
    private fun fail(recordingId: String) {
        releasePlayer()
        _unavailable.update { it + recordingId }
    }

    private fun updateState(transform: (PlaybackState) -> PlaybackState) {
        _playback.value = _playback.value?.let(transform)
    }

    private fun releasePlayer() {
        stopProgress()
        player?.let {
            try {
                it.release()
            } catch (_: IllegalStateException) {
                // Already released: nothing to do.
            }
        }
        player = null
        playerId = null
        prepared = false
        _playback.value = null
    }

    override fun onCleared() {
        releasePlayer()
        super.onCleared()
    }
}
