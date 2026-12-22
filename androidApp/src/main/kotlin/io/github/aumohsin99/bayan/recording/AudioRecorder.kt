package io.github.aumohsin99.bayan.recording

import android.content.Context
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thin wrapper over MediaRecorder. Writes AAC (16 kHz mono, 32 kbps) in an MPEG-4 container
 * straight into the target file, so audio is on disk while recording (O36).
 *
 * It also reports two things the service needs to stay honest:
 * - [peakSinceLastCall]: the loudest sound since the last call (for the bubble's wave and for
 *   detecting a silent recording).
 * - [isSilencedBySystem]: true when Android has muted the mic for this app (for example while
 *   another app is using it). Android gives no error in that case, the recording is just silent.
 */
class AudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var startedAtElapsedMillis = 0L
    private val silencedBySystem = AtomicBoolean(false)
    private var recordingCallback: AudioManager.AudioRecordingCallback? = null

    @Throws(IOException::class)
    fun start(file: File) {
        val mr = createMediaRecorder()
        try {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(SAMPLE_RATE_HZ)
            mr.setAudioChannels(CHANNELS)
            mr.setAudioEncodingBitRate(BIT_RATE)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
        } catch (e: Exception) {
            mr.release()
            throw e
        }
        recorder = mr
        silencedBySystem.set(false)
        startedAtElapsedMillis = SystemClock.elapsedRealtime()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) watchForSystemSilencing()
    }

    /**
     * Stops recording and returns the duration in ms. Stopping a too-short recording makes
     * MediaRecorder throw; that returns 0 and the file is kept anyway.
     */
    fun stop(): Long {
        val mr = recorder ?: return 0L
        recorder = null
        val elapsed = SystemClock.elapsedRealtime() - startedAtElapsedMillis
        unwatchSystemSilencing()
        return try {
            mr.stop()
            elapsed
        } catch (e: RuntimeException) {
            0L
        } finally {
            mr.release()
        }
    }

    /** Largest sound level (0..32767) since the previous call. 0 when not recording. */
    fun peakSinceLastCall(): Int = try {
        recorder?.maxAmplitude ?: 0
    } catch (e: IllegalStateException) {
        0
    }

    /** True while Android has muted the microphone for Bayan (Android 10 and later). */
    fun isSilencedBySystem(): Boolean = silencedBySystem.get()

    /** Releases the hardware if still held. Safe to call more than once. */
    fun release() {
        unwatchSystemSilencing()
        recorder?.release()
        recorder = null
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun watchForSystemSilencing() {
        val audioManager = context.getSystemService(AudioManager::class.java) ?: return
        val callback = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
                silencedBySystem.set(configs.any { it.isClientSilenced })
            }
        }
        audioManager.registerAudioRecordingCallback(callback, Handler(Looper.getMainLooper()))
        recordingCallback = callback
    }

    private fun unwatchSystemSilencing() {
        val callback = recordingCallback ?: return
        recordingCallback = null
        context.getSystemService(AudioManager::class.java)?.unregisterAudioRecordingCallback(callback)
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

    private companion object {
        const val SAMPLE_RATE_HZ = 16_000
        const val CHANNELS = 1
        const val BIT_RATE = 32_000
    }
}
