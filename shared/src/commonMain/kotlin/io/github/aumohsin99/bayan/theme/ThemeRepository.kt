package io.github.aumohsin99.bayan.theme

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ThemeChoice(val mode: ThemeMode = ThemeMode.FollowDevice, val name: ThemeName = Themes.Default)

/**
 * Holds the user's theme choice (O42, O46). The app UI and the floating bubble both observe
 * [choice], so a change in Settings updates both at once. Persistence (DataStore) comes later.
 */
class ThemeRepository(initial: ThemeChoice = ThemeChoice()) {
    private val state = MutableStateFlow(initial)
    val choice: StateFlow<ThemeChoice> = state.asStateFlow()

    fun setMode(mode: ThemeMode) = state.update { it.copy(mode = mode) }
    fun setTheme(name: ThemeName) = state.update { it.copy(name = name) }

    companion object {
        fun isDark(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
            ThemeMode.FollowDevice -> systemDark
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
    }
}
