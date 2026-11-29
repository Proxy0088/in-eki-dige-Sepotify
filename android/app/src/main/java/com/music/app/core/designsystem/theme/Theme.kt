package com.music.app.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { true }
val LocalSepotifyColors = compositionLocalOf { sepotifyColors(true) }

@Composable
fun SepotifyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = AccentCoral,
    content: @Composable () -> Unit
) {
    val adaptiveColors = sepotifyColors(darkTheme, accentColor)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = adaptiveColors.accentPrimary,
            secondary = AccentGold,
            tertiary = AccentMint,
            background = BackgroundDark,
            surface = SurfaceCardDark,
            onPrimary = adaptiveColors.onAccentPrimary,
            onSecondary = BackgroundDark,
            onBackground = TextPrimaryDark,
            onSurface = TextPrimaryDark,
            outline = BorderSubtleDark
        )
    } else {
        lightColorScheme(
            primary = adaptiveColors.accentPrimary,
            secondary = AccentGold,
            tertiary = AccentMint,
            background = BackgroundLight,
            surface = SurfaceCardLight,
            onPrimary = adaptiveColors.onAccentPrimary,
            onSecondary = TextPrimaryLight,
            onBackground = TextPrimaryLight,
            onSurface = TextPrimaryLight,
            outline = BorderSubtleLight
        )
    }
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT

            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalSepotifyColors provides adaptiveColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography
        ) {
            ProvideTextStyle(
                value = TextStyle(fontFamily = UbuntuFontFamily),
                content = content
            )
        }
    }
}
