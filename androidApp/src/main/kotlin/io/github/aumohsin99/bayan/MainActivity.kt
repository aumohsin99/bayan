package io.github.aumohsin99.bayan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aumohsin99.bayan.theme.ThemeMode
import io.github.aumohsin99.bayan.theme.ThemeName
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.ui.theme.BayanTheme

class MainActivity : ComponentActivity() {
    // Replaced by Koin injection in the next step (BUILD-PLAN step 2).
    private val themeRepository = ThemeRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val choice by themeRepository.choice.collectAsState()
            BayanTheme(choice) {
                HomePlaceholder(themeRepository)
            }
        }
    }
}

@Composable
private fun HomePlaceholder(repo: ThemeRepository) {
    val choice by repo.choice.collectAsState()
    Scaffold(Modifier.fillMaxSize()) { inner ->
        Column(
            Modifier.padding(inner).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Bayan", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Speak in any app. Your recordings will appear here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Theme", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeName.entries.forEach { name ->
                    FilterChip(
                        selected = choice.name == name,
                        onClick = { repo.setTheme(name) },
                        label = { Text(name.label) },
                    )
                }
            }
            Text("Mode", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = choice.mode == mode,
                        onClick = { repo.setMode(mode) },
                        label = { Text(mode.name) },
                    )
                }
            }
        }
    }
}
