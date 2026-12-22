package io.github.aumohsin99.bayan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.aumohsin99.bayan.theme.Palette
import io.github.aumohsin99.bayan.theme.ThemeChoice
import io.github.aumohsin99.bayan.theme.ThemeRepository
import io.github.aumohsin99.bayan.theme.Themes

/** Full token set for anything Material doesn't cover (bubble, recording state). O48. */
val LocalPalette = staticCompositionLocalOf { Themes.get(Themes.Default).light }

/** Converts an ARGB token from shared/theme into a Compose [Color]. */
internal fun Long.c() = Color(this.toULong().toLong() and 0xFFFFFFFFL)

/** Maps the shared tokens onto Material 3. No raw colors here: all come from shared/theme. */
@Composable
fun BayanTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    val dark = ThemeRepository.isDark(choice.mode, isSystemInDarkTheme())
    val p: Palette = Themes.get(choice.name).palette(dark)
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    val colors = scheme.copy(
        primary = p.primary.c(), onPrimary = p.onPrimary.c(),
        background = p.background.c(), onBackground = p.text.c(),
        surface = p.surface.c(), onSurface = p.text.c(),
        surfaceVariant = p.subtle.c(), onSurfaceVariant = p.textMuted.c(),
        error = p.error.c(), onError = p.onError.c(),
        outline = p.border.c(),
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
