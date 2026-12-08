package io.github.aumohsin99.bayan.theme

/**
 * Design tokens (O45–O48). The ONLY place in the codebase where raw colors live.
 * Every screen, the floating bubble, dialogs and notifications read these roles.
 * Colors are ARGB as Long so this file has no Android/Compose dependency (KMP, iOS later).
 */
data class Palette(
    val background: Long,
    val surface: Long,
    val text: Long,
    val textMuted: Long,
    val primary: Long,
    val onPrimary: Long,
    val recording: Long,
    val onRecording: Long,
    val error: Long,
    val onError: Long,
    val border: Long,
    val subtle: Long,
    val bubbleFill: Long,
    val bubbleRing: Long,
    val bubbleShadow: Long,
)

enum class ThemeName(val label: String) {
    CalmTeal("Calm Teal"),
    MidnightBlue("Midnight Blue"),
    InkSaffron("Ink & Saffron"),
    Plum("Plum"),
}

/** Light/dark choice (O42). FollowDevice is the default. */
enum class ThemeMode { FollowDevice, Light, Dark }

data class AppTheme(val name: ThemeName, val light: Palette, val dark: Palette) {
    fun palette(isDark: Boolean): Palette = if (isDark) dark else light
}

object Themes {
    /** O45: Calm Teal is the default theme. */
    val Default: ThemeName = ThemeName.CalmTeal

    val all: List<AppTheme> = listOf(
        AppTheme(
            ThemeName.CalmTeal,
            light = palette(0xFFF6FAF9, 0xFFFFFFFF, 0xFF14302C, 0xFF5B716D, 0xFF0F766E, 0xFFFFFFFF, 0xFFE11D48, 0xFFFFFFFF, 0xFFB91C1C, 0xFFFFFFFF, 0xFFD5E3E0, 0xFFE8F2F0, 0xFF0F766E, 0xFFFFFFFF, 0x33000000),
            dark = palette(0xFF0E1715, 0xFF16211F, 0xFFE3EFEC, 0xFF93A8A4, 0xFF2DD4BF, 0xFF042F2B, 0xFFFB7185, 0xFF3B0712, 0xFFF87171, 0xFF3B0A0A, 0xFF2A3A37, 0xFF1C2A27, 0xFF2DD4BF, 0xFF0E1715, 0x66000000),
        ),
        AppTheme(
            ThemeName.MidnightBlue,
            light = palette(0xFFF5F7FC, 0xFFFFFFFF, 0xFF141B2D, 0xFF5A6478, 0xFF1D4ED8, 0xFFFFFFFF, 0xFFE11D48, 0xFFFFFFFF, 0xFFB91C1C, 0xFFFFFFFF, 0xFFD6DCEA, 0xFFE9EDF7, 0xFF1D4ED8, 0xFFFFFFFF, 0x33000000),
            dark = palette(0xFF0B1020, 0xFF131A2E, 0xFFE2E8F5, 0xFF8F9AB3, 0xFF60A5FA, 0xFF0B1E3F, 0xFFFB7185, 0xFF3B0712, 0xFFF87171, 0xFF3B0A0A, 0xFF26304A, 0xFF1A2238, 0xFF60A5FA, 0xFF0B1020, 0x66000000),
        ),
        AppTheme(
            ThemeName.InkSaffron,
            light = palette(0xFFFBF8F3, 0xFFFFFFFF, 0xFF1C1917, 0xFF6B625A, 0xFFD97706, 0xFF1C1917, 0xFFDC2626, 0xFFFFFFFF, 0xFFB91C1C, 0xFFFFFFFF, 0xFFE7DFD3, 0xFFF3ECE1, 0xFFD97706, 0xFF1C1917, 0x33000000),
            dark = palette(0xFF141210, 0xFF1D1A17, 0xFFF1ECE4, 0xFFA39A90, 0xFFFBBF24, 0xFF2A1A02, 0xFFF87171, 0xFF3B0A0A, 0xFFF87171, 0xFF3B0A0A, 0xFF332E29, 0xFF24201C, 0xFFFBBF24, 0xFF141210, 0x66000000),
        ),
        AppTheme(
            ThemeName.Plum,
            light = palette(0xFFFAF6FB, 0xFFFFFFFF, 0xFF24152A, 0xFF6C5C72, 0xFF7E22CE, 0xFFFFFFFF, 0xFFE11D48, 0xFFFFFFFF, 0xFFB91C1C, 0xFFFFFFFF, 0xFFE4D8E8, 0xFFF1E9F4, 0xFF7E22CE, 0xFFFFFFFF, 0x33000000),
            dark = palette(0xFF140E17, 0xFF1E1522, 0xFFEFE5F2, 0xFFA493AA, 0xFFC084FC, 0xFF2A0B45, 0xFFFB7185, 0xFF3B0712, 0xFFF87171, 0xFF3B0A0A, 0xFF34283A, 0xFF251B2A, 0xFFC084FC, 0xFF140E17, 0x66000000),
        ),
    )

    fun get(name: ThemeName): AppTheme = all.first { it.name == name }

    private fun palette(vararg c: Long) = Palette(
        background = c[0], surface = c[1], text = c[2], textMuted = c[3],
        primary = c[4], onPrimary = c[5], recording = c[6], onRecording = c[7],
        error = c[8], onError = c[9], border = c[10], subtle = c[11],
        bubbleFill = c[12], bubbleRing = c[13], bubbleShadow = c[14],
    )
}
