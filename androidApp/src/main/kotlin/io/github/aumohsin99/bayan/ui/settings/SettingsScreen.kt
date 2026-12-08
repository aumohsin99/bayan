package io.github.aumohsin99.bayan.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aumohsin99.bayan.accessibility.BayanAccessibilityService
import io.github.aumohsin99.bayan.theme.ThemeMode
import io.github.aumohsin99.bayan.theme.ThemeName
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.theme.Themes
import org.koin.compose.koinInject
import org.koin.androidx.compose.koinViewModel

/** Settings (RUNBOOK "Settings screen"). Speech service, appearance and permissions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { inner ->
        Column(
            Modifier
                .padding(inner)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            SpeechServiceSection(viewModel)
            HorizontalDivider()
            AppearanceSection()
            HorizontalDivider()
            PermissionsSection()
            Spacer(Modifier.height(16.dp))
        }
    }
}


@Composable
private fun SectionTitle(title: String, description: String? = null) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    description?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SpeechServiceSection(viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(
            "Speech service",
            "Groq turns your speech into text. Needs your free Groq key and internet. " +
                "Pros: free, fast, handles Urdu well. Cons: your audio is sent to Groq's servers; " +
                "free limits apply and the terms can change.",
        )
        GroqKeyEntry(viewModel = viewModel)
    }
}

@Composable
private fun AppearanceSection() {
    val repo: ThemeRepository = koinInject()
    val choice by repo.choice.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Appearance", "Colour theme for the app and the mic bubble.")
        Text("Theme", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Themes.all.forEach { theme ->
                FilterChip(
                    selected = choice.name == theme.name,
                    onClick = { repo.setTheme(theme.name) },
                    label = { Text(theme.name.label) },
                )
            }
        }
        Text("Mode", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = choice.mode == mode,
                    onClick = { repo.setMode(mode) },
                    label = { Text(modeLabel(mode)) },
                )
            }
        }
        Text(
            "Follow device uses your phone's light or dark setting.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun modeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.FollowDevice -> "Follow device"
    ThemeMode.Light -> "Light"
    ThemeMode.Dark -> "Dark"
}

@Composable
private fun PermissionsSection() {
    val context = LocalContext.current
    var micGranted by remember { mutableStateOf(hasMicPermission(context)) }
    var notifGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    var accessibilityOn by remember { mutableStateOf(BayanAccessibilityService.isEnabled(context)) }

    // Re-check when the user comes back from the Android settings screens.
    LifecycleResumeEffect(Unit) {
        micGranted = hasMicPermission(context)
        notifGranted = hasNotificationPermission(context)
        accessibilityOn = BayanAccessibilityService.isEnabled(context)
        onPauseOrDispose { }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        micGranted = hasMicPermission(context)
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifGranted = hasNotificationPermission(context)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionTitle("Permissions", "Microphone and Accessibility are required for Bayan to work.")

        PermissionRow(
            title = "Microphone",
            explanation = "Lets Bayan hear your speech while you record.",
            granted = micGranted,
            onAllow = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        )

        if (Build.VERSION.SDK_INT >= 33) {
            PermissionRow(
                title = "Notifications",
                explanation = "Lets Bayan tell you when a recording is processed or has failed.",
                granted = notifGranted,
                onAllow = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        }

        PermissionRow(
            title = "Accessibility",
            explanation = "Lets Bayan notice when you tap into a text box, so the mic bubble can appear, " +
                "and type your text into it. It never reads, stores or sends what is on your screen.",
            granted = accessibilityOn,
            actionLabel = "Open settings",
            onAllow = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    explanation: String,
    granted: Boolean,
    onAllow: () -> Unit,
    actionLabel: String = "Allow",
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (granted) "Allowed" else "Not allowed",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (granted) colors.primary else colors.error,
                )
            }
            if (!granted) {
                OutlinedButton(onClick = onAllow) { Text(actionLabel) }
            }
        }
        Text(explanation, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        if (!granted) {
            TextButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }) { Text("Open app settings") }
        }
    }
}

internal fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Notifications need no permission before Android 13. */
internal fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
