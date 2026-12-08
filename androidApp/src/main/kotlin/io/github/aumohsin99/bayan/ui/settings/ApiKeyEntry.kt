package io.github.aumohsin99.bayan.ui.settings

import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aumohsin99.bayan.domain.ProviderId
import org.koin.androidx.compose.koinViewModel

/**
 * Key guide and entry for one AI provider (O41). Used by Settings (one per provider) and the setup
 * wizard (Groq). [onSaved] runs after the key is checked and stored.
 */
@Composable
fun ApiKeyEntry(
    provider: ProviderId,
    viewModel: SettingsViewModel = koinViewModel(),
    onSaved: () -> Unit = {},
) {
    val states by viewModel.keyStates.collectAsStateWithLifecycle()
    val state = states.getValue(provider)
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("How to get a key", style = MaterialTheme.typography.titleSmall)
        Text("1. Tap \"Get a key\" to open the ${provider.name} key page.", style = MaterialTheme.typography.bodyMedium)
        Text("2. Sign in and choose \"Create API key\" (or similar) and give it a name.", style = MaterialTheme.typography.bodyMedium)
        Text("3. Copy the key and paste it here. Some providers show it only once.", style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { uriHandler.openUri(provider.keyUrl) }) {
            Text("Get a key")
        }

        if (state.hasKey && !state.editing) {
            Text(
                "Saved key: ${state.maskedKey.orEmpty()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.startChange(provider) }) { Text("Change") }
                OutlinedButton(onClick = { viewModel.remove(provider) }) { Text("Remove") }
            }
        } else {
            OutlinedTextField(
                value = state.input,
                onValueChange = { viewModel.onInputChange(provider, it) },
                label = { Text("${provider.name} API key") },
                singleLine = true,
                enabled = !state.checking,
                visualTransformation = if (state.showInput) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                trailingIcon = {
                    TextButton(onClick = { viewModel.toggleShowInput(provider) }) {
                        Text(if (state.showInput) "Hide" else "Show")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !state.checking,
                    onClick = {
                        val text = context.getSystemService(ClipboardManager::class.java)
                            ?.primaryClip
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.coerceToText(context)
                            ?.toString()
                            ?.trim()
                        if (text.isNullOrEmpty()) {
                            viewModel.showNote(provider, "Nothing to paste. Copy your key first.")
                        } else {
                            viewModel.onInputChange(provider, text)
                        }
                    },
                ) { Text("Paste") }
                Button(
                    enabled = !state.checking && state.input.isNotBlank(),
                    onClick = { viewModel.save(provider, onSaved) },
                ) { Text("Check & save") }
                if (state.hasKey) {
                    TextButton(onClick = { viewModel.cancelEdit(provider) }) { Text("Cancel") }
                }
            }
            if (state.checking) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.padding(end = 4.dp))
                    Text("Checking key...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        state.result?.let { result ->
            Text(
                result,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.resultIsError) colors.error else colors.primary,
            )
        }
    }
}
