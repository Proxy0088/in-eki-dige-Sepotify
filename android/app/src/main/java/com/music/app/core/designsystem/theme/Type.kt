package com.music.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Apple Music Typography (`apple-music.design.md`):
 * - Uses platform geometric sans-serif (`system-ui` SF Pro fallback) with tight negative display tracking
 * - Weights anchored on Regular (400) and SemiBold (600) across Display & Text ladders
 */
val SFProDisplayFamily: FontFamily = FontFamily.SansSerif
val SFProTextFamily: FontFamily = FontFamily.SansSerif

// Preserved aliases so all screens inherit Apple system typography seamlessly
val UbuntuFontFamily: FontFamily = SFProTextFamily
val AudexFontFamily: FontFamily = SFProDisplayFamily

val AppTypography = Typography(
    // heading-lg (32sp / 600 / -0.4sp)
    displayLarge = TextStyle(
        fontFamily = SFProDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp
    ),
    // lead (24sp / 600 / -0.25sp)
    headlineMedium = TextStyle(
        fontFamily = SFProDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    // subhead (21sp / 600 / -0.2sp)
    titleLarge = TextStyle(
        fontFamily = SFProDisplayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    // body-strong (17sp / 600 / -0.37sp)
    titleMedium = TextStyle(
        fontFamily = SFProTextFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.37).sp
    ),
    // body (17sp / 400 / 1.47 / -0.37sp)
    bodyLarge = TextStyle(
        fontFamily = SFProTextFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.37).sp
    ),
    // compact UI subtitle (14sp / 400 / -0.2sp)
    bodyMedium = TextStyle(
        fontFamily = SFProTextFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.2).sp
    ),
    // CTA pill / badge label (13sp / 600 / -0.12sp)
    labelLarge = TextStyle(
        fontFamily = SFProTextFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = (-0.12).sp
    ),
    // caption (12sp / 400 / -0.12sp)
    labelSmall = TextStyle(
        fontFamily = SFProTextFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.12).sp
    )
)
