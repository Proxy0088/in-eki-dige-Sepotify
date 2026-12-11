package com.music.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Core Theme Palettes (Apple Music iOS 18 / iOS 26 Dark & Light)
val BackgroundDark = Color(0xFF0E0E11)         // dark base (#0E0E11)
val BackgroundElevatedDark = Color(0xFF141418) // elevated dark
val SurfaceCardDark = Color(0xFF1C1C21)        // dark elevated card (#1C1C21)
val SurfaceSubtleDark = Color(0xFF28282F)

val BackgroundLight = Color(0xFFF5F5F7)        // light base (#F5F5F7)
val SurfaceCardLight = Color(0xFFFFFFFF)       // light elevated card (#FFFFFF)
val SurfacePearlLight = Color(0xFFFAFAFC)      // surface-pearl (#fafafc)
val SurfaceSubtleLight = Color(0xFFE8E8ED)     // surface-cool (#e8e8ed)

// Liquid Glass Tokens (Clear Optical Crystal Glass — Subtle balanced frost)
val GlassDockDark = Color(0x3E18181E)
val GlassDockLight = Color(0x46FFFFFF)

val GlassButtonDark = Color(0x22FFFFFF)
val GlassButtonLight = Color(0x28FFFFFF)

val GlassActivePillDark = Color(0x24FA243C)
val GlassActivePillLight = Color(0x1AFA243C)

val GlassBorderDark = Color(0x38FFFFFF)
val GlassBorderLight = Color(0xFFD2D2D7)

val GlassHighlightDark = Color(0x52FFFFFF)

// Signature Apple Music Palette (apple-music.design.md)
val AccentAppleRed = Color(0xFFFA243C)         // brand-music-red
val BrandMusicRedDeep = Color(0xFFD6143A)      // brand-music-red-deep
val GradientCrimson = Color(0xFFC00020)        // gradient-crimson
val GradientCoral = Color(0xFFDC4C24)          // gradient-coral
val GradientRose = Color(0xFFE43240)           // gradient-rose
val GradientPink = Color(0xFFE83273)           // gradient-pink
val GradientMagenta = Color(0xFFFF4DC3)        // gradient-magenta
val GradientAubergine = Color(0xFF591962)      // gradient-aubergine
val GradientBurgundy = Color(0xFF991E2F)       // gradient-burgundy
val SurfaceNearBlack = Color(0xFF0D161F)       // surface-near-black

val ActionBlueLight = Color(0xFF0066CC)        // primary-action-blue
val ActionBlueFocus = Color(0xFF0071E3)        // primary-action-blue-focus
val ActionBlueDark = Color(0xFF0A84FF)

// WCAG 4.5:1+ accessible filled button backgrounds for white text
val AccessibleRedFill = Color(0xFFC40023)
val AccessibleBlueFill = Color(0xFF005AB3)

val AccentCoral = AccentAppleRed
val AccentGold = Color(0xFFFF9F0A)
val AccentMint = Color(0xFF30D158)
val AccentMintSoft = Color(0xFF34D399)

// Legacy Accent Aliases
val AccentAmber = AccentGold
val AccentCyan = AccentAppleRed
val AccentRose = AccentAppleRed

// Borders & Hairlines
val BorderSubtleDark = Color(0x18FFFFFF)
val BorderMediumDark = Color(0x2CFFFFFF)
val BorderSubtleLight = Color(0xFFD2D2D7)      // hairline (#d2d2d7)
val BorderMediumLight = Color(0xFFB8B8C0)

// Text Ink Colors
val TextPrimaryDark = Color(0xFFF4F4F8)        // dark primary text (#F4F4F8)
val TextSecondaryDark = Color(0xFF98989F)
val TextMutedDark = Color(0xFF86868B)

val TextPrimaryLight = Color(0xFF1D1D1F)       // ink (#1d1d1f)
val TextSecondaryLight = Color(0xFF6E6E73)     // ink-secondary (#6e6e73)
val TextMutedLight = Color(0xFF86868B)         // ink-muted (#86868b)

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
    val accentMintText: Color = if (isDark) AccentMintSoft else Color(0xFF059669),
    val actionBlue: Color = if (isDark) ActionBlueDark else ActionBlueLight,
    val accessibleRed: Color = AccessibleRedFill,
    val accessibleBlue: Color = AccessibleBlueFill,
    val surfacePearl: Color = if (isDark) BackgroundElevatedDark else SurfacePearlLight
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
