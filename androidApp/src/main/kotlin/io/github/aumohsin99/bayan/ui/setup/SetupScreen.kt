package io.github.aumohsin99.bayan.ui.setup

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.aumohsin99.bayan.accessibility.BayanAccessibilityService
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.ui.settings.ApiKeyEntry
import io.github.aumohsin99.bayan.ui.settings.SettingsViewModel
import io.github.aumohsin99.bayan.ui.settings.hasMicPermission
import org.koin.androidx.compose.koinViewModel

/** The four setup steps, in order (RUNBOOK "First-time setup"; O38). */
enum class SetupStep { Welcome, Microphone, Accessibility, Key, Done }

/**
 * Short guided setup. Every step can be skipped and finished later.
 * [onFinished] runs when the user taps Finish.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    onFinished: () -> Unit,
    settingsViewModel: SettingsViewModel = koinViewModel(),
) {
    var step by rememberSaveable { mutableStateOf(SetupStep.Welcome) }
    val steps = SetupStep.entries
    val index = steps.indexOf(step)

    fun next() {
        if (index < steps.lastIndex) step = steps[index + 1]
    }
    fun back() {
        if (index > 0) step = steps[index - 1]
    }

    BackHandler(enabled = index > 0) { back() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Setup, step ${index + 1} of ${steps.size}") },
            )
        },
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (step) {
                SetupStep.Welcome -> WelcomeStep()
                SetupStep.Microphone -> MicrophoneStep()
                SetupStep.Accessibility -> AccessibilityStep()
                SetupStep.Key -> KeyStep(settingsViewModel, onSaved = { next() })
                SetupStep.Done -> DoneStep()
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (index > 0 && step != SetupStep.Done) {
                    OutlinedButton(onClick = { back() }) { Text("Back") }
                }
                Column(Modifier.weight(1f)) {}
                if (step == SetupStep.Done) {
                    Button(onClick = onFinished) { Text("Finish") }
                } else {
                    if (step != SetupStep.Welcome) {
                        TextButton(onClick = { next() }) { Text("Skip for now") }
                    }
                    Button(onClick = { next() }) {
                        Text(if (step == SetupStep.Welcome) "Start" else "Next")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeader(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun WelcomeStep() {
    StepHeader(
        "Welcome to Bayan",
        "Speak in any app. Tap the floating mic bubble, say what you want, and clean text " +
            "is typed into the box and copied to your clipboard. English and Urdu both work.",
    )
    Text(
        "Setup takes about three minutes. You can skip any step and finish it later in Settings.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun MicrophoneStep() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasMicPermission(context)) }
    LifecycleResumeEffect(Unit) {
        granted = hasMicPermission(context)
        onPauseOrDispose { }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = hasMicPermission(context)
    }

    StepHeader(
        "Allow the microphone",
        "Bayan needs the microphone to hear your speech. Audio is only recorded while you record.",
    )
    StatusLine(granted)
    if (!granted) {
        Button(onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Allow microphone") }
    }
}

@Composable
private fun AccessibilityStep() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(BayanAccessibilityService.isEnabled(context)) }
    LifecycleResumeEffect(Unit) {
        enabled = BayanAccessibilityService.isEnabled(context)
        onPauseOrDispose { }
    }

    StepHeader(
        "Turn on Accessibility",
        "Bayan uses Accessibility only to notice when you tap into a text box, so it can show the " +
            "mic bubble, and to type your text into that box. It never reads, stores or sends " +
            "what is on your screen.\n\n" +
            "Tip: in that screen, leave \"Bayan shortcut\" off. Bayan only needs the main switch; " +
            "the shortcut just adds an extra floating Android button you don't need.",
    )
    StatusLine(enabled)
    if (!enabled) {
        Button(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }) { Text("Open Accessibility settings") }
        Text(
            "Find Bayan in the list, turn it on, then come back here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun KeyStep(viewModel: SettingsViewModel, onSaved: () -> Unit) {
    StepHeader(
        "Add your free Groq key",
        "Groq turns your speech into text. The key is stored encrypted on this phone. " +
            "Bayan checks it right away.",
    )
    ApiKeyEntry(provider = ProviderId.Groq, viewModel = viewModel, onSaved = onSaved)
}

@Composable
private fun DoneStep() {
    StepHeader(
        "You are all set",
        "Open any app, tap a text box, tap the bubble and speak. " +
            "Your recordings appear on the Bayan home screen.",
    )
}

@Composable
private fun StatusLine(ok: Boolean) {
    Text(
        if (ok) "Allowed" else "Not allowed yet",
        style = MaterialTheme.typography.labelLarge,
        color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
    )
}
