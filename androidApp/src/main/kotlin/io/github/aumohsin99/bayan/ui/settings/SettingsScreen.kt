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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aumohsin99.bayan.accessibility.BayanAccessibilityService
import io.github.aumohsin99.bayan.data.Quote
import io.github.aumohsin99.bayan.domain.AppSettings
import io.github.aumohsin99.bayan.domain.LanguageHint
import io.github.aumohsin99.bayan.domain.ProviderId
import io.github.aumohsin99.bayan.theme.ThemeMode
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.theme.Themes
import io.github.aumohsin99.bayan.ui.theme.LocalPalette
import io.github.aumohsin99.bayan.ui.theme.c
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private const val GITHUB_URL = "https://github.com/aumohsin99/bayan"
private const val ZENQUOTES_URL = "https://zenquotes.io/"
private const val HISTORY_MIN = 5
private const val HISTORY_MAX = 50
private const val HISTORY_STEP = 5

/** Settings (RUNBOOK "Settings screen"). Every option has a one-line explanation (O35). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val keyStates by viewModel.keyStates.collectAsStateWithLifecycle()
    val quote by viewModel.quote.collectAsStateWithLifecycle()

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
            SpeechToTextSection(settings, keyStates, viewModel)
            CleanupSection(settings, keyStates, viewModel)
            ApiKeysSection(viewModel)
            LanguageSection(settings, viewModel)
            AfterSpeakingSection(settings, viewModel)
            AppearanceSection()
            PermissionsSection()
            QuoteCard(quote, onRefresh = viewModel::refreshQuote)
            HorizontalDivider()
            AboutSection()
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
private fun SpeechToTextSection(
    settings: AppSettings,
    keyStates: Map<ProviderId, ApiKeyState>,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(
            "Speech to text",
            "The engine that turns what you say into text. Its key is needed under API keys below.",
        )
        ProviderPicker(
            providers = ProviderId.entries,
            selected = settings.speechProvider,
            enabled = true,
            keyStates = keyStates,
            onSelect = { provider -> viewModel.updateSettings { it.copy(speechProvider = provider) } },
        )
    }
}

@Composable
private fun CleanupSection(
    settings: AppSettings,
    keyStates: Map<ProviderId, ApiKeyState>,
    viewModel: SettingsViewModel,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Text cleanup", "An AI step that tidies the transcript into clean written text.")
        SwitchRow(
            title = "Clean up with AI",
            explanation = "On: the AI fixes punctuation and wording. Off: the text is pasted exactly as heard.",
            checked = settings.cleanupEnabled,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(cleanupEnabled = on) } },
        )
        ProviderPicker(
            providers = ProviderId.entries.filter { it.canClean },
            selected = settings.cleanupProvider,
            enabled = settings.cleanupEnabled,
            keyStates = keyStates,
            onSelect = { provider -> viewModel.updateSettings { it.copy(cleanupProvider = provider) } },
        )
    }
}

@Composable
private fun ApiKeysSection(viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SectionTitle(
            "API keys",
            "Each AI service needs its own key. Keys are stored encrypted on this phone, " +
                "are never shown in full, and are sent only to that service.",
        )
        ProviderId.entries.forEach { provider ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(provider.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                ApiKeyEntry(provider = provider, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LanguageSection(settings: AppSettings, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Language", "The language you speak in.")
        LanguageHint.entries.forEach { hint ->
            RadioOption(
                title = hint.label,
                explanation = hint.explanation(),
                selected = settings.language == hint,
                badge = if (hint == LanguageHint.Auto) "Recommended" else null,
                onClick = { viewModel.updateSettings { it.copy(language = hint) } },
            )
        }
        SwitchRow(
            title = "Roman Urdu",
            explanation = "Write Urdu in English letters, e.g. 'aap kaise hain'.",
            checked = settings.romanUrdu,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(romanUrdu = on) } },
        )
    }
}

@Composable
private fun AfterSpeakingSection(settings: AppSettings, viewModel: SettingsViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("After speaking", "What Bayan does with the text once it is ready.")
        SwitchRow(
            title = "Type into the text box",
            explanation = "Types the text into the box you were writing in. Off: the text is not typed in.",
            checked = settings.autoInsert,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(autoInsert = on) } },
        )
        SwitchRow(
            title = "Copy to clipboard",
            explanation = "Also copies the text so you can paste it anywhere. It replaces what you copied before.",
            checked = settings.copyToClipboard,
            onCheckedChange = { on -> viewModel.updateSettings { it.copy(copyToClipboard = on) } },
        )
        HistorySizeRow(
            limit = settings.historyLimit,
            onChange = { next -> viewModel.updateSettings { it.copy(historyLimit = next) } },
        )
    }
}

@Composable
private fun HistorySizeRow(limit: Int, onChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("History size", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            OutlinedButton(
                enabled = limit > HISTORY_MIN,
                onClick = { onChange((limit - HISTORY_STEP).coerceIn(HISTORY_MIN, HISTORY_MAX)) },
            ) { Text("-") }
            Text(
                "$limit",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            OutlinedButton(
                enabled = limit < HISTORY_MAX,
                onClick = { onChange((limit + HISTORY_STEP).coerceIn(HISTORY_MIN, HISTORY_MAX)) },
            ) { Text("+") }
        }
        Text(
            "Keep the last $limit recordings; older ones are removed automatically.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProviderPicker(
    providers: List<ProviderId>,
    selected: ProviderId,
    enabled: Boolean,
    keyStates: Map<ProviderId, ApiKeyState>,
    onSelect: (ProviderId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        providers.forEach { provider ->
            RadioOption(
                title = provider.label,
                explanation = provider.explanation(),
                selected = selected == provider,
                enabled = enabled,
                badge = if (provider == ProviderId.Groq) "Recommended" else null,
                onClick = { onSelect(provider) },
            )
        }
        // Each step uses only the key of the provider picked here. Other saved keys are not used.
        val hasKey = keyStates[selected]?.hasKey == true
        if (enabled && hasKey) {
            Text(
                "In use: ${selected.label}. Only its key is used for this step.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (enabled) {
            Text(
                "No ${selected.name} key saved yet. Add it under API keys below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RadioOption(
    title: String,
    explanation: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    badge: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
                )
                badge?.let {
                    Text(
                        "  $it",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                }
            }
            Text(explanation, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    explanation: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            )
            Text(explanation, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = switchColors(),
        )
    }
}

/**
 * Toggle colours from the theme palette. Off = a visible track with a strong outline and a
 * bright thumb, so the switch reads clearly in light and dark mode. On = the theme's primary colour.
 */
@Composable
private fun switchColors(): SwitchColors {
    val p = LocalPalette.current
    return SwitchDefaults.colors(
        checkedThumbColor = p.onPrimary.c(),
        checkedTrackColor = p.primary.c(),
        checkedBorderColor = p.primary.c(),
        uncheckedThumbColor = p.text.c(),
        uncheckedTrackColor = p.subtle.c(),
        uncheckedBorderColor = p.textMuted.c(),
    )
}

private fun ProviderId.explanation(): String = when (this) {
    ProviderId.Groq -> "Free tier, very fast, good English and Urdu."
    ProviderId.OpenAI -> "Paid per minute, high quality."
    ProviderId.Gemini -> "Free tier, also understands audio directly."
    ProviderId.AssemblyAi -> "Speech only. New accounts get free credit. Handles English and Urdu."
}

private fun LanguageHint.explanation(): String = when (this) {
    LanguageHint.Auto -> "Detects each sentence itself. Handles mixed English and Urdu best."
    LanguageHint.English -> "Use when you speak only English. Urdu words may come out less accurately."
    LanguageHint.Urdu -> "Use when you speak only Urdu. English words may come out less accurately."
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
                "and type your text into it. It never reads, stores or sends what is on your screen. " +
                "Leave \"Bayan shortcut\" off there: it only adds an extra floating Android button.",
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

@Composable
private fun QuoteCard(quote: Quote?, onRefresh: () -> Unit) {
    // Nothing is shown when the quote is missing (offline or the service failed).
    if (quote == null) return
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text(
            "“${quote.text}”",
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
            color = colors.onSurfaceVariant,
        )
        if (quote.author.isNotBlank()) {
            Text("— ${quote.author}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            LinkText("Quotes by ZenQuotes.io", ZENQUOTES_URL, MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onRefresh) { Text("New quote") }
        }
    }
}

@Composable
private fun AboutSection() {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            .orEmpty()
    }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Bayan v$version", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Built with ❤️ by ", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            LinkText("Mohsin", GITHUB_URL, MaterialTheme.typography.bodyMedium)
        }
        Text("Open source on GitHub", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

/** Text that opens [url] in the browser when tapped. */
@Composable
private fun LinkText(text: String, url: String, style: TextStyle) {
    val uriHandler = LocalUriHandler.current
    Text(
        text,
        style = style,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier.clickable { uriHandler.openUri(url) },
    )
}

internal fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Notifications need no permission before Android 13. */
internal fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
