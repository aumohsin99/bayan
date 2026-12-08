package io.github.aumohsin99.bayan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.aumohsin99.bayan.ui.home.HomeScreen
import io.github.aumohsin99.bayan.ui.settings.SettingsScreen
import io.github.aumohsin99.bayan.ui.setup.SetupScreen

enum class Screen { Setup, Home, Settings }

/**
 * Root of the app. Simple state-based navigation (no navigation library).
 * [startOnSetup] is true on first launch; [onSetupFinished] lets the caller remember that.
 */
@Composable
fun BayanRoot(startOnSetup: Boolean, onSetupFinished: () -> Unit) {
    var screen by rememberSaveable {
        mutableStateOf(if (startOnSetup) Screen.Setup else Screen.Home)
    }

    BackHandler(enabled = screen == Screen.Settings) { screen = Screen.Home }

    when (screen) {
        Screen.Setup -> SetupScreen(onFinished = {
            onSetupFinished()
            screen = Screen.Home
        })
        Screen.Home -> HomeScreen(onOpenSettings = { screen = Screen.Settings })
        Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Home })
    }
}
