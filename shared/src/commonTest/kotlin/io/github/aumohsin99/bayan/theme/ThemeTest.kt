package io.github.aumohsin99.bayan.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemeTest {
    @Test
    fun calmTealIsDefault() = assertEquals(ThemeName.CalmTeal, ThemeRepository().choice.value.name)

    @Test
    fun everyThemeHasLightAndDark() {
        assertEquals(ThemeName.entries.size, Themes.all.size)
        Themes.all.forEach { assertTrue(it.light != it.dark, "${it.name} light == dark") }
    }

    @Test
    fun modeResolution() {
        assertTrue(ThemeRepository.isDark(ThemeMode.FollowDevice, systemDark = true))
        assertFalse(ThemeRepository.isDark(ThemeMode.Light, systemDark = true))
        assertTrue(ThemeRepository.isDark(ThemeMode.Dark, systemDark = false))
    }

    @Test
    fun changingThemeUpdatesFlow() {
        val repo = ThemeRepository()
        repo.setTheme(ThemeName.Plum)
        assertEquals(ThemeName.Plum, repo.choice.value.name)
    }
}
