package com.music.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Apple Music iOS 26 Theme Palettes (True OLED Obsidian & Crisp iOS Light)
val BackgroundDark = Color(0xFF000000)
val BackgroundElevatedDark = Color(0xFF111114)
val SurfaceCardDark = Color(0xFF1C1C1E)
val SurfaceSubtleDark = Color(0xFF2C2C2E)

val BackgroundLight = Color(0xFFFFFFFF)
val SurfaceCardLight = Color(0xFFF2F2F7)
val SurfaceSubtleLight = Color(0xFFE5E5EA)

// Clear Liquid Glass Optical Tokens (High transparency for true light refraction)
val GlassDockDark = Color(0x14FFFFFF)       // Ultra-clear ~8% white glass veil
val GlassDockLight = Color(0x38FFFFFF)      // Crisp clear ~22% light glass veil

val GlassButtonDark = Color(0x12FFFFFF)     // Ultra-clear ~7% button glass
val GlassButtonLight = Color(0x30FFFFFF)    // Clear ~19% light button glass

val GlassActivePillDark = Color(0x28FFFFFF) // Subtle frosted selection pill
val GlassActivePillLight = Color(0xCCFFFFFF)

val GlassBorderDark = Color(0x4DFFFFFF)     // Crisp Fresnel rim light
val GlassBorderLight = Color(0x66FFFFFF)

val GlassHighlightDark = Color(0xA6FFFFFF)  // Specular 45-deg catch-light

// Chromatic Dispersion Prismatic Edge Tints (Refraction split: Cyan / Violet / Rose / Amber)
val DispersionCyan = Color(0xFF67E8F9)
val DispersionViolet = Color(0xFFC084FC)
val DispersionRose = Color(0xFFFB7185)
val DispersionAmber = Color(0xFFFDE68A)

// Signature Apple Music Accents
val AppleMusicRed = Color(0xFFFA233B)
val AccentCoral = AppleMusicRed
val AccentGold = Color(0xFFF5A623)
val AccentMint = Color(0xFF10B981)
val AccentMintSoft = Color(0xFF34D399)

// Legacy Accent Aliases
val AccentAmber = AccentGold
val AccentCyan = AccentCoral
val AccentRose = AccentCoral

// Borders & Dividers (iOS Hairline separators)
val BorderSubtleDark = Color(0x1AFFFFFF)
val BorderMediumDark = Color(0x2EFFFFFF)
val BorderSubtleLight = Color(0x14000000)
val BorderMediumLight = Color(0x24000000)

// Text Colors (Apple Music high-contrast hierarchy)
val TextPrimaryDark = Color(0xFFFFFFFF)
val TextSecondaryDark = Color(0xFF98989F)
val TextMutedDark = Color(0xFF636366)

val TextPrimaryLight = Color(0xFF000000)
val TextSecondaryLight = Color(0xFF6E6E73)
val TextMutedLight = Color(0xFF8E8E93)

/**
 * Ensures the extracted album art accent color always has strong visual contrast
 * against the active background (OLED Dark or Crisp Light).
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

    // Neutral/grayscale cover art -> use signature Apple Music red
    if (safeSat < 0.14f) {
        return AppleMusicRed
    }

    val lum = candidate.luminance()
    return if (isDark) {
        if (lum < 0.22f || l < 0.54f) {
            Color.hsl(h, safeSat.coerceIn(0.72f, 1f), 0.62f)
        } else {
            candidate
        }
    } else {
        if (lum > 0.45f || l > 0.52f) {
            Color.hsl(h, safeSat.coerceIn(0.72f, 1f), 0.44f)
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
    val accentPrimary: Color = AppleMusicRed,
    val onAccentPrimary: Color = if (accentPrimary.luminance() > 0.58f) Color(0xFF000000) else Color.White,
    val accentGold: Color = AccentGold,
    val accentMint: Color = AccentMint,
    val accentMintText: Color = if (isDark) AccentMintSoft else Color(0xFF059669)
)

fun sepotifyColors(isDark: Boolean, accentColor: Color = AppleMusicRed): SepotifyColors = if (isDark) {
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
