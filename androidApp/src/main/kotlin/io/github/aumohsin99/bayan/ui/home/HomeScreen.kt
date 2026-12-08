package io.github.aumohsin99.bayan.ui.home

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aumohsin99.bayan.domain.Recording
import io.github.aumohsin99.bayan.domain.RecordingStatus
import io.github.aumohsin99.bayan.recording.RecorderService
import io.github.aumohsin99.bayan.recording.RecorderState
import io.github.aumohsin99.bayan.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")

/** Index of the newest recording card in the list (the "Try it here" card is item 0). */
private const val NEWEST_CARD_INDEX = 1

/** Home = History (O44). Try-it recorder on top, then newest recordings first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenSettings: () -> Unit, viewModel: HomeViewModel = koinViewModel()) {
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val unavailableIds by viewModel.unavailableIds.collectAsStateWithLifecycle()
    val recorderState by RecorderService.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pendingDelete by remember { mutableStateOf<Recording?>(null) }
    var knownIds by remember { mutableStateOf<Set<String>?>(null) }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            RecorderService.start(context)
        } else {
            scope.launch { snackbar.showSnackbar("Bayan needs the microphone to record.") }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    // When a new recording appears at the top, scroll its card into view.
    // The first load (empty -> saved list) is skipped so the Try-it card stays visible on launch.
    LaunchedEffect(recordings) {
        val previous = knownIds
        val newest = recordings.firstOrNull()
        if (previous != null && previous.isNotEmpty() && newest != null && newest.id !in previous) {
            listState.animateScrollToItem(NEWEST_CARD_INDEX)
        }
        knownIds = recordings.map { it.id }.toSet()
    }

    fun onMicClick() {
        when (recorderState) {
            is RecorderState.Recording -> RecorderService.stop(context)
            RecorderState.Idle -> {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    RecorderService.start(context)
                } else {
                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bayan") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = inner.calculateTopPadding() + 8.dp,
                bottom = inner.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "try-it") {
                TryItCard(
                    recorderState = recorderState,
                    onMicClick = { onMicClick() },
                    onCancel = { RecorderService.cancel(context) },
                )
            }
            if (recordings.isEmpty()) {
                item(key = "empty") { EmptyState() }
            } else {
                items(recordings, key = { it.id }) { recording ->
                    RecordingCard(
                        recording = recording,
                        // Only the card that owns the active player gets playback state.
                        playback = playback?.takeIf { it.id == recording.id },
                        unavailable = recording.id in unavailableIds,
                        onTogglePlay = { viewModel.togglePlay(recording) },
                        onSeek = { viewModel.seek(recording, it) },
                        onCopy = { copyText(context, recording.text ?: recording.rawTranscript.orEmpty()) },
                        onProcess = { viewModel.process(recording.id) },
                        onDelete = { pendingDelete = recording },
                    )
                }
            }
        }
    }

    pendingDelete?.let { recording ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this recording?") },
            text = { Text("The audio and text will be removed from this phone. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(recording)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

/** Big mic button, live timer and Cancel while recording. Always shown at the top of Home. */
@Composable
private fun TryItCard(
    recorderState: RecorderState,
    onMicClick: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val palette = LocalPalette.current
    val recording = recorderState as? RecorderState.Recording
    val isRecording = recording != null
    val startedAt = recording?.startedAtMillis

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            now = System.currentTimeMillis()
            delay(250)
        }
    }

    val pulse by rememberInfiniteTransition(label = "mic-pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "mic-pulse-scale",
    )
    val scale = if (isRecording) pulse else 1f
    val buttonColor = if (isRecording) palette.recording.toColor() else colors.primary
    val buttonContent = if (isRecording) palette.onRecording.toColor() else colors.onPrimary

    Card(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Try it here",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Text(
                "Tap the mic and speak. Your clean text appears below and is copied to your clipboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FilledIconButton(
                onClick = onMicClick,
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .semantics {
                        contentDescription = if (isRecording) "Stop recording" else "Start recording"
                    },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = buttonColor,
                    contentColor = buttonContent,
                ),
            ) {
                androidx.compose.material3.Icon(
                    painter = androidx.compose.ui.res.painterResource(
                        if (isRecording) io.github.aumohsin99.bayan.R.drawable.ic_stop
                        else io.github.aumohsin99.bayan.R.drawable.ic_mic,
                    ),
                    contentDescription = if (isRecording) "Stop recording" else "Start recording",
                    tint = buttonContent,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                if (recording != null) {
                    formatDuration((now - recording.startedAtMillis).coerceAtLeast(0L))
                } else {
                    "Tap to speak"
                },
                style = MaterialTheme.typography.titleLarge,
                color = if (isRecording) colors.onSurface else colors.onSurfaceVariant,
            )
            if (isRecording) {
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            "Tap the mic bubble in any app and speak. Your recordings appear here.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RecordingCard(
    recording: Recording,
    playback: PlaybackState?,
    unavailable: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onCopy: () -> Unit,
    onProcess: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val transcript = recording.text ?: recording.rawTranscript
    val needsRetry = recording.status == RecordingStatus.Failed ||
        recording.status == RecordingStatus.NotProcessed
    var menuOpen by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        formatDate(recording.createdAtMillis),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                    )
                    Text(
                        formatDuration(recording.durationMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                StatusChip(recording.status)
            }

            if (unavailable) {
                Text(
                    "Audio unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            } else {
                AudioPlayerRow(
                    durationMs = playback?.durationMs?.takeIf { it > 0 } ?: recording.durationMillis,
                    positionMs = playback?.positionMs ?: 0L,
                    isPlaying = playback?.isPlaying == true,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                )
            }

            // Transcript (never cut short)
            Text(
                transcript ?: "No text yet",
                style = MaterialTheme.typography.bodyLarge,
                color = if (transcript == null) colors.onSurfaceVariant else colors.onSurface,
            )

            if (recording.status == RecordingStatus.Failed && recording.errorMessage != null) {
                Text(
                    recording.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (needsRetry) {
                    Button(onClick = onProcess) { Text("Retry") }
                } else {
                    TextButton(onClick = onCopy, enabled = !transcript.isNullOrEmpty()) {
                        Text("Copy text")
                    }
                }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More actions")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (!needsRetry) {
                            DropdownMenuItem(
                                text = { Text("Process again") },
                                onClick = { menuOpen = false; onProcess() },
                            )
                        }
                        // TODO: "Share audio" needs a FileProvider, which is not configured yet.
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = { menuOpen = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

/** Round play/pause button, a seek slider and "elapsed / total" time. */
@Composable
private fun AudioPlayerRow(
    durationMs: Long,
    positionMs: Long,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val total = durationMs.coerceAtLeast(0L)
    // Fraction (0..1) the user is dragging to; null when the slider follows playback.
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val playedFraction = if (total > 0) (positionMs.toFloat() / total).coerceIn(0f, 1f) else 0f
    val sliderValue = dragFraction ?: playedFraction
    val shownPositionMs = if (dragFraction != null) (sliderValue * total).toLong() else positionMs

    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledIconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .size(40.dp)
                .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
        ) {
            if (isPlaying) {
                PauseGlyph(color = colors.onPrimary)
            } else {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
            }
        }
        Slider(
            value = sliderValue,
            onValueChange = { dragFraction = it },
            onValueChangeFinished = {
                dragFraction?.let { onSeek((it * total).toLong()) }
                dragFraction = null
            },
            valueRange = 0f..1f,
            enabled = total > 0,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        Text(
            "${formatDuration(shownPositionMs)} / ${formatDuration(total)}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Two vertical bars. Drawn by hand because material-icons-extended (which has Pause) is not a dependency. */
@Composable
private fun PauseGlyph(color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val barWidth = size.width * 0.28f
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.18f, 0f),
            size = Size(barWidth, size.height),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.54f, 0f),
            size = Size(barWidth, size.height),
        )
    }
}

@Composable
private fun StatusChip(status: RecordingStatus) {
    // Finished recordings show no chip: the transcript text itself means "done".
    if (status == RecordingStatus.Done) return

    val colors = MaterialTheme.colorScheme
    val isError = status == RecordingStatus.Failed || status == RecordingStatus.NotProcessed
    val containerColor = if (isError) colors.errorContainer else colors.surfaceVariant
    val textColor = if (isError) colors.onErrorContainer else colors.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (status == RecordingStatus.Processing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = textColor,
                )
            }
            Text(
                statusLabel(status),
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
            )
        }
    }
}

private fun statusLabel(status: RecordingStatus): String = when (status) {
    RecordingStatus.Recording, RecordingStatus.Saved -> "Saved"
    RecordingStatus.Processing -> "Processing…"
    RecordingStatus.Done -> "Done"
    RecordingStatus.Failed, RecordingStatus.NotProcessed -> "Not processed"
}

/** Same packing as BayanTheme.kt: ARGB token (Long) to Compose Color. */
private fun Long.toColor(): Color = Color(this.toULong().toLong() and 0xFFFFFFFFL)

private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateFormat)

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun copyText(context: Context, text: String) {
    if (text.isEmpty()) return
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Bayan transcript", text))
}
