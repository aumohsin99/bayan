package io.github.aumohsin99.bayan.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.io.IOException

/**
 * Thin wrapper over MediaRecorder. Writes AAC (16 kHz mono, 32 kbps) in an MPEG-4 container
 * straight into the target file, so audio is on disk while recording (O36).
 */
class AudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var startedAtElapsedMillis = 0L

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
        startedAtElapsedMillis = SystemClock.elapsedRealtime()
    }

    /**
     * Stops recording and returns the duration in ms. Stopping a too-short recording makes
     * MediaRecorder throw; that returns 0 and the file is kept anyway.
     */
    fun stop(): Long {
        val mr = recorder ?: return 0L
        recorder = null
        val elapsed = SystemClock.elapsedRealtime() - startedAtElapsedMillis
        return try {
            mr.stop()
            elapsed
        } catch (e: RuntimeException) {
            0L
        } finally {
            mr.release()
        }
    }

    /** Releases the hardware if still held. Safe to call more than once. */
    fun release() {
        recorder?.release()
        recorder = null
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
