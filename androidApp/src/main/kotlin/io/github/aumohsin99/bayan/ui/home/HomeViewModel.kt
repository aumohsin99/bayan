package io.github.aumohsin99.bayan.ui.home

import android.content.Context
import android.media.MediaPlayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.recording.ProcessRecordingWorker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/** Which card is playing. Only one recording plays at a time. */
data class Playback(val recordingId: String, val playing: Boolean)

/** Home = History (O44). Lists recordings and plays their audio. */
class HomeViewModel(
    private val repository: RecordingRepository,
    private val context: Context,
) : ViewModel() {

    val recordings: StateFlow<List<Recording>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _playback = MutableStateFlow<Playback?>(null)
    val playback: StateFlow<Playback?> = _playback.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var player: MediaPlayer? = null
    private var prepared = false

    /** Play, pause or resume the given recording. Starting another one stops the current one. */
    fun togglePlay(recording: Recording) {
        val current = _playback.value
        if (current?.recordingId == recording.id) {
            val p = player ?: return
            if (!prepared) return // still loading
            try {
                if (current.playing) {
                    p.pause()
                    _playback.value = current.copy(playing = false)
                } else {
                    p.start()
                    _playback.value = current.copy(playing = true)
                }
            } catch (e: IllegalStateException) {
                releasePlayer()
                _messages.tryEmit("Could not play this recording.")
            }
            return
        }

        releasePlayer()
        val file = File(recording.audioPath)
        if (!file.exists()) {
            _messages.tryEmit("The audio file for this recording is missing.")
            return
        }
        val p = MediaPlayer()
        try {
            p.setDataSource(file.absolutePath)
            p.setOnPreparedListener {
                prepared = true
                it.start()
                _playback.value = Playback(recording.id, playing = true)
            }
            p.setOnCompletionListener { releasePlayer() }
            p.setOnErrorListener { _, _, _ ->
                releasePlayer()
                _messages.tryEmit("Could not play this recording.")
                true
            }
            player = p
            _playback.value = Playback(recording.id, playing = false)
            p.prepareAsync()
        } catch (e: Exception) {
            p.release()
            player = null
            _playback.value = null
            _messages.tryEmit("Could not play this recording.")
        }
    }

    /** Runs the AI cleanup again (used by "Process again" and "Retry"). */
    fun process(recordingId: String) {
        ProcessRecordingWorker.enqueue(context.applicationContext, recordingId)
    }

    /** Deletes the entry and its audio (O36: only the user does this). */
    fun delete(recording: Recording) {
        if (_playback.value?.recordingId == recording.id) releasePlayer()
        viewModelScope.launch {
            try {
                repository.delete(recording.id)
            } catch (e: Exception) {
                _messages.tryEmit("Could not delete this recording.")
            }
        }
    }

    private fun releasePlayer() {
        player?.let {
            try {
                it.release()
            } catch (_: IllegalStateException) {
                // Already released: nothing to do.
            }
        }
        player = null
        prepared = false
        _playback.value = null
    }

    override fun onCleared() {
        releasePlayer()
        super.onCleared()
    }
}
