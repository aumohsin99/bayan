package io.github.aumohsin99.bayan

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.ui.BayanRoot
import io.github.aumohsin99.bayan.ui.theme.BayanTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val themeRepository: ThemeRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        val setupDone = prefs.getBoolean(KEY_SETUP_DONE, false)
        setContent {
            val choice by themeRepository.choice.collectAsState()
            BayanTheme(choice) {
                BayanRoot(
                    startOnSetup = !setupDone,
                    onSetupFinished = { prefs.edit().putBoolean(KEY_SETUP_DONE, true).apply() },
                )
            }
        }
    }

    private companion object {
        const val KEY_SETUP_DONE = "setup_done"
    }
}
