package com.junkfood.seal.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The four JociTube looks. Tokens come from Bety's themes-4-looks.json
 * (Ember hexes from joc-theme.md). Ember is the default.
 */
enum class JociTubeLook(
    val id: String,
    val displayName: String,
    val isDark: Boolean,
) {
    Ember(id = "ember", displayName = "JOC Ember", isDark = true),
    Cream(id = "cream", displayName = "Retro Dial", isDark = false),
    Neon(id = "neon", displayName = "Neon Ember", isDark = true),
    Chrome(id = "chrome", displayName = "Chrome Minimal", isDark = true);

    fun toColorScheme(): ColorScheme {
        val tokens = tokens()
        val base = if (isDark) darkColorScheme() else lightColorScheme()
        return base.copy(
            primary = tokens.primary,
            onPrimary = tokens.onPrimary,
            primaryContainer = tokens.primaryContainer,
            onPrimaryContainer = tokens.onPrimaryContainer,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.surface2,
            onSecondaryContainer = tokens.text,
            tertiary = tokens.dial,
            onTertiary = tokens.onAccent,
            tertiaryContainer = tokens.surface2,
            onTertiaryContainer = tokens.text,
            error = tokens.error,
            onError = tokens.onError,
            background = tokens.bg,
            onBackground = tokens.text,
            surface = tokens.surface,
            onSurface = tokens.text,
            surfaceVariant = tokens.surface2,
            onSurfaceVariant = tokens.textMuted,
            surfaceTint = tokens.primary,
            inverseSurface = tokens.text,
            inverseOnSurface = tokens.bg,
            inversePrimary = tokens.accent,
            outline = tokens.outline,
            outlineVariant = tokens.surface2,
            scrim = tokens.scrim,
            surfaceContainer = tokens.surface,
            surfaceContainerHigh = tokens.surface2,
            surfaceContainerHighest = tokens.surface2,
            surfaceContainerLow = tokens.surface,
            surfaceContainerLowest = tokens.bg,
            surfaceBright = if (isDark) tokens.surface2 else tokens.surface,
            surfaceDim = if (isDark) tokens.bg else tokens.surface2,
        )
    }

    private fun tokens(): LookTokens = when (this) {
        Ember -> LookTokens(
            bg = Color(0xFF0E0B0A),
            surface = Color(0xFF1C1614),
            surface2 = Color(0xFF2A211E),
            text = Color(0xFFF5E9DC),
            textMuted = Color(0xFFB9A79A),
            primary = Color(0xFFB8321F),
            onPrimary = Color(0xFFFFFFFF),
            accent = Color(0xFFFF7A2F),
            onAccent = Color(0xFF1A0A06),
            dial = Color(0xFFFFB347),
            error = Color(0xFFFF8A7A),
            onError = Color(0xFF1A0A06),
            outline = Color(0xFF8E8A86),
            primaryContainer = Color(0xFF2A211E),
            onPrimaryContainer = Color(0xFFF5E9DC),
            scrim = Color(0xB80E0B0A),
        )
        Cream -> LookTokens(
            bg = Color(0xFFF3E9D8),
            surface = Color(0xFFFBF6EE),
            surface2 = Color(0xFFE8DCC8),
            text = Color(0xFF2C1A10),
            textMuted = Color(0xFF5A3A22),
            primary = Color(0xFFB3261E),
            onPrimary = Color(0xFFFFFFFF),
            accent = Color(0xFFC98A1B),
            onAccent = Color(0xFF2C1A10),
            dial = Color(0xFF5A3A22),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            outline = Color(0xFF6B5B48),
            primaryContainer = Color(0xFFF0D4C4),
            onPrimaryContainer = Color(0xFF2C1A10),
            scrim = Color(0x662C1A10),
        )
        Neon -> LookTokens(
            bg = Color(0xFF0B0B0C),
            surface = Color(0xFF151314),
            surface2 = Color(0xFF1E1919),
            text = Color(0xFFF5F2F0),
            textMuted = Color(0xFFA8A29E),
            primary = Color(0xFFFF2D2D),
            onPrimary = Color(0xFF1A0A06),
            accent = Color(0xFFFF7A00),
            onAccent = Color(0xFF1A0A06),
            dial = Color(0xFFFFB347),
            error = Color(0xFFFF8A7A),
            onError = Color(0xFF1A0A06),
            outline = Color(0xFFA8ADB3),
            primaryContainer = Color(0xFF3A1010),
            onPrimaryContainer = Color(0xFFF5F2F0),
            scrim = Color(0xCC0B0B0C),
        )
        Chrome -> LookTokens(
            bg = Color(0xFF1A1C1E),
            surface = Color(0xFF2B2D30),
            surface2 = Color(0xFF35383C),
            text = Color(0xFFF2F3F5),
            textMuted = Color(0xFFB4B8BE),
            primary = Color(0xFFD7262E),
            onPrimary = Color(0xFFFFFFFF),
            accent = Color(0xFFFF7A7A),
            onAccent = Color(0xFF1A1C1E),
            dial = Color(0xFFC9CDD2),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF1A1C1E),
            outline = Color(0xFFC9CDD2),
            primaryContainer = Color(0xFF5A181C),
            onPrimaryContainer = Color(0xFFF2F3F5),
            scrim = Color(0xB81A1C1E),
        )
    }

    companion object {
        val DEFAULT: JociTubeLook = Ember

        /**
         * Maps a stored look id (and Bety's documented aliases) to a look.
         * Unknown or blank values fall back to [DEFAULT] (Ember).
         */
        fun fromPersistedId(raw: String?): JociTubeLook {
            val id = raw?.trim()?.lowercase().orEmpty()
            if (id.isEmpty()) return DEFAULT
            entries.firstOrNull { it.id == id }?.let { return it }
            return when (id) {
                "joc", "theme-joc" -> Ember
                "default" -> Cream
                else -> DEFAULT
            }
        }
    }
}

private data class LookTokens(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val textMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val dial: Color,
    val error: Color,
    val onError: Color,
    val outline: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val scrim: Color,
)
