package io.github.aumohsin99.bayan.recording

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import io.github.aumohsin99.bayan.data.FileRecordingRepository
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingRepository
import io.github.aumohsin99.bayan.domain.RecordingStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.UUID

/** What the bubble shows: nothing, or a recording in progress. */
sealed class RecorderState {
    object Idle : RecorderState()
    data class Recording(val id: String, val startedAtMillis: Long) : RecorderState()
}

/** Live microphone reading: [level] is 0..1 (loudest sound lately); [silencedBySystem] = Android muted the mic. */
data class MicLevel(val level: Float = 0f, val silencedBySystem: Boolean = false)

/**
 * Foreground service (microphone type) that records audio. The history entry is written
 * before the mic opens (O36), so a recording is never lost because of a later failure.
 */
class RecorderService : LifecycleService(), KoinComponent {

    private val repository: RecordingRepository by inject()
    private val events: RecordingEvents by inject()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val opLock = Mutex()
    private var recorder: AudioRecorder? = null
    private var currentId: String? = null
    private var meterJob: Job? = null
    private var peak = 0
    private var mutedDuringRecording = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // Must be called right away for every start: the system kills the service if it doesn't.
        promoteToForeground()
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_STOP -> stopRecording()
            ACTION_CANCEL -> cancelRecording()
            else -> if (currentId == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        recorder?.release()
        recorder = null
        scope.cancel()
        super.onDestroy()
    }

    private fun startRecording() {
        scope.launch {
            opLock.withLock {
                if (currentId != null) return@withLock
                val id = UUID.randomUUID().toString()
                val startedAt = System.currentTimeMillis()
                val file = FileRecordingRepository.audioFileIn(filesDir, id)

                // O36: the history entry exists before the microphone opens.
                repository.upsert(
                    Recording(
                        id = id,
                        createdAtMillis = startedAt,
                        audioPath = file.absolutePath,
                        status = RecordingStatus.Recording,
                    ),
                )
                try {
                    val audio = AudioRecorder(this@RecorderService)
                    withContext(Dispatchers.IO) { audio.start(file) }
                    recorder = audio
                    currentId = id
                    peak = 0
                    mutedDuringRecording = false
                    startMetering(audio)
                    _state.value = RecorderState.Recording(id, startedAt)
                } catch (e: Exception) {
                    // The mic never opened, so no audio exists. Remove the empty entry and stop.
                    repository.delete(id)
                    stopSelf()
                }
            }
        }
    }

    private fun stopRecording() {
        scope.launch {
            opLock.withLock {
                val id = currentId
                val audio = recorder
                if (id != null && audio != null) {
                    val durationMillis = withContext(Dispatchers.IO) { audio.stop() }
                    stopMetering()
                    recorder = null
                    currentId = null
                    val silenceReason = silenceReason(durationMillis)
                    repository.get(id)?.let {
                        if (silenceReason == null) {
                            repository.upsert(
                                it.copy(status = RecordingStatus.Saved, durationMillis = durationMillis),
                            )
                        } else {
                            // The audio is kept (O36), but nothing is sent to the AI for silence.
                            repository.upsert(
                                it.copy(
                                    status = RecordingStatus.Failed,
                                    durationMillis = durationMillis,
                                    errorMessage = silenceReason,
                                ),
                            )
                        }
                    }
                    _state.value = RecorderState.Idle
                    if (silenceReason == null) events.onSaved(id)
                }
                stopSelf()
            }
        }
    }

    private fun cancelRecording() {
        scope.launch {
            opLock.withLock {
                val id = currentId
                if (id != null) {
                    withContext(Dispatchers.IO) { recorder?.stop() }
                    stopMetering()
                    recorder = null
                    currentId = null
                    _state.value = RecorderState.Idle
                    // The user chose to cancel during this session, so the entry and audio go.
                    repository.delete(id)
                    events.onCancelled(id)
                }
                stopSelf()
            }
        }
    }

    /** Samples the mic every 100 ms for the bubble and remembers the loudest sound and any system mute. */
    private fun startMetering(audio: AudioRecorder) {
        meterJob?.cancel()
        meterJob = scope.launch {
            while (isActive) {
                val sample = audio.peakSinceLastCall()
                peak = maxOf(peak, sample)
                val muted = audio.isSilencedBySystem()
                if (muted) mutedDuringRecording = true
                _mic.value = MicLevel((sample / MAX_AMPLITUDE).coerceIn(0f, 1f), muted)
                delay(METER_INTERVAL_MILLIS)
            }
        }
    }

    private fun stopMetering() {
        meterJob?.cancel()
        meterJob = null
        _mic.value = MicLevel()
    }

    /** Why this recording must not go to the AI, or null when it has speech in it. */
    private fun silenceReason(durationMillis: Long): String? = when {
        mutedDuringRecording -> MUTED_BY_ANDROID_MESSAGE
        durationMillis >= MIN_JUDGED_MILLIS && peak < SILENCE_PEAK -> SILENT_MESSAGE
        else -> null
    }

    private fun promoteToForeground() {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
        )
    }

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setContentTitle("Bayan")
        .setContentText("Bayan is listening")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .addAction(
            android.R.drawable.ic_media_pause,
            "Stop",
            PendingIntent.getService(
                this,
                0,
                Intent(this, RecorderService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .build()

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Recording", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_START = "io.github.aumohsin99.bayan.recording.START"
        const val ACTION_STOP = "io.github.aumohsin99.bayan.recording.STOP"
        const val ACTION_CANCEL = "io.github.aumohsin99.bayan.recording.CANCEL"

        private const val CHANNEL_ID = "recording"
        private const val NOTIFICATION_ID = 1001

        /** Peak below this (of 32767) counts as silence: about -44 dB. */
        private const val SILENCE_PEAK = 200

        /** Silence is only judged for recordings at least this long, so a quick tap is not flagged. */
        private const val MIN_JUDGED_MILLIS = 1_000L

        /** How often the mic level is sampled for the bubble's wave. */
        private const val METER_INTERVAL_MILLIS = 100L

        /** Largest value MediaRecorder.getMaxAmplitude() can return (16-bit audio). */
        private const val MAX_AMPLITUDE = 32767f

        const val SILENT_MESSAGE =
            "Bayan heard no sound. Check that the microphone is not muted, speak closer to the phone, and record again."
        const val MUTED_BY_ANDROID_MESSAGE =
            "Android muted the microphone for Bayan during this recording, usually because another app is using it. " +
                "Close that app and record again."

        private val _state = MutableStateFlow<RecorderState>(RecorderState.Idle)

        /** Current recorder state, for the bubble. */
        val state: StateFlow<RecorderState> = _state.asStateFlow()

        private val _mic = MutableStateFlow(MicLevel())

        /** Live mic level for the bubble's wave. [MicLevel.silencedBySystem] is true when Android muted the mic. */
        val mic: StateFlow<MicLevel> = _mic.asStateFlow()

        fun start(context: Context) = send(context, ACTION_START)

        fun stop(context: Context) = send(context, ACTION_STOP)

        fun cancel(context: Context) = send(context, ACTION_CANCEL)

        private fun send(context: Context, action: String) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, RecorderService::class.java).setAction(action),
            )
        }
    }
}
