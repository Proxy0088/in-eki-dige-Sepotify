package com.music.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Core Theme Palettes (Obsidian & Warm Alabaster)
val BackgroundDark = Color(0xFF09090B)
val BackgroundElevatedDark = Color(0xFF111115)
val SurfaceCardDark = Color(0xFF16161C)
val SurfaceSubtleDark = Color(0xFF1E1E26)

val BackgroundLight = Color(0xFFF6F5F2)
val SurfaceCardLight = Color(0xFFFFFFFF)
val SurfaceSubtleLight = Color(0xFFECEAE4)

// Liquid Glass Tokens (Internal blur colors preserved)
val GlassDockDark = Color(0x85202638)       // rgba(32, 38, 56, 0.52)
val GlassDockLight = Color(0xA6FFFFFF)      // rgba(255, 255, 255, 0.65)

val GlassButtonDark = Color(0x52161924)     // rgba(22, 25, 36, 0.32)
val GlassButtonLight = Color(0x33000000)

val GlassActivePillDark = Color(0x2EFFFFFF) // rgba(255, 255, 255, 0.18)
val GlassActivePillLight = Color(0xFF0F172A)

val GlassBorderDark = Color(0x33FFFFFF)     // rgba(255, 255, 255, 0.20)
val GlassBorderLight = Color(0x1F000000)

val GlassHighlightDark = Color(0x59FFFFFF)  // rgba(255, 255, 255, 0.35)

// Signature Music Accents (Default when no song is playing)
val AccentCoral = Color(0xFFFF4D6D)
val AccentGold = Color(0xFFF5A623)
val AccentMint = Color(0xFF10B981)
val AccentMintSoft = Color(0xFF34D399)

// Legacy Accent Aliases
val AccentAmber = AccentGold
val AccentCyan = AccentCoral
val AccentRose = AccentCoral

// Borders & Dividers
val BorderSubtleDark = Color(0x14FFFFFF)
val BorderMediumDark = Color(0x24FFFFFF)
val BorderSubtleLight = Color(0x14000000)
val BorderMediumLight = Color(0x22000000)

// Text Colors
val TextPrimaryDark = Color(0xFFF4F4F6)
val TextSecondaryDark = Color(0xFFA1A1AA)
val TextMutedDark = Color(0xFF6B6B76)

val TextPrimaryLight = Color(0xFF141418)
val TextSecondaryLight = Color(0xFF52525B)
val TextMutedLight = Color(0xFF71717A)

/**
 * Ensures the extracted album art accent color always has strong visual contrast
 * against the active background (Dark Obsidian or Light Alabaster).
 */
fun ensureContrastAccent(candidate: Color, isDark: Boolean): Color {
    val r = candidate.red
    val g = candidate.green
    val b = candidate.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val l = (max + min) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * l - 1f))
    var h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    if (h < 0f) h += 360f
    h = h.coerceIn(0f, 359.99f)
    val safeSat = s.coerceIn(0f, 1f)

    // Neutral/grayscale cover art -> use a vibrant contrasting fallback
    if (safeSat < 0.14f) {
        return if (isDark) AccentGold else Color(0xFFE11D48)
    }

    val lum = candidate.luminance()
    return if (isDark) {
        if (lum < 0.20f || l < 0.52f) {
            Color.hsl(h, safeSat.coerceIn(0.68f, 1f), 0.62f)
        } else {
            candidate
        }
    } else {
        if (lum > 0.45f || l > 0.52f) {
            Color.hsl(h, safeSat.coerceIn(0.68f, 1f), 0.42f)
        } else {
            candidate
        }
    }
}

@Immutable
data class SepotifyColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderSubtle: Color,
    val borderMedium: Color,
    val accentPrimary: Color = AccentCoral,
    val onAccentPrimary: Color = if (accentPrimary.luminance() > 0.55f) Color(0xFF09090B) else Color.White,
    val accentGold: Color = AccentGold,
    val accentMint: Color = AccentMint,
    val accentMintText: Color = if (isDark) AccentMintSoft else Color(0xFF059669)
)

fun sepotifyColors(isDark: Boolean, accentColor: Color = AccentCoral): SepotifyColors = if (isDark) {
    SepotifyColors(
        isDark = true,
        background = BackgroundDark,
        surfaceCard = SurfaceCardDark,
        surfaceSubtle = SurfaceSubtleDark,
        textPrimary = TextPrimaryDark,
        textSecondary = TextSecondaryDark,
        textMuted = TextMutedDark,
        borderSubtle = BorderSubtleDark,
        borderMedium = BorderMediumDark,
        accentPrimary = accentColor
    )
} else {
    SepotifyColors(
        isDark = false,
        background = BackgroundLight,
        surfaceCard = SurfaceCardLight,
        surfaceSubtle = SurfaceSubtleLight,
        textPrimary = TextPrimaryLight,
        textSecondary = TextSecondaryLight,
        textMuted = TextMutedLight,
        borderSubtle = BorderSubtleLight,
        borderMedium = BorderMediumLight,
        accentPrimary = accentColor
    )
}
