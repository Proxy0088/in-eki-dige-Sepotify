package com.music.app.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.ActionBlueDark
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.LocalIsDarkTheme

/**
 * Subtle, GPU-friendly animated shimmering aurora background layer.
 * Oscillates softly between 0.18 and 0.44 intensity with translucent radial gradient blobs
 * so Liquid Glass surfaces refract a gentle living atmosphere without competing with text.
 */
@Composable
fun ShimmerAuroraBackground(
    modifier: Modifier = Modifier,
    primaryTint: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    val transition = rememberInfiniteTransition(label = "shimmer_aurora")

    val waveAlpha by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.44f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_alpha"
    )
    val driftX by transition.animateFloat(
        initialValue = -0.08f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift_x"
    )
    val driftY by transition.animateFloat(
        initialValue = -0.05f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift_y"
    )

    val redColor = (primaryTint ?: AccentAppleRed)
    val blueColor = ActionBlueDark
    val magentaColor = GradientMagenta

    val blob1Base = if (isDark) 0.08f else 0.14f
    val blob2Base = if (isDark) 0.065f else 0.12f
    val blob3Base = if (isDark) 0.05f else 0.10f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val radiusMain = maxOf(w, h) * 0.62f
        val radiusSub = maxOf(w, h) * 0.52f

        val c1 = Offset(w * (0.22f + driftX), h * (0.16f + driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    redColor.copy(alpha = blob1Base * (waveAlpha / 0.32f)),
                    Color.Transparent
                ),
                center = c1,
                radius = radiusMain
            ),
            radius = radiusMain,
            center = c1
        )

        val c2 = Offset(w * (0.82f - driftX), h * (0.34f - driftY))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    blueColor.copy(alpha = blob2Base * (waveAlpha / 0.32f)),
                    Color.Transparent
                ),
                center = c2,
                radius = radiusSub
            ),
            radius = radiusSub,
            center = c2
        )

        val c3 = Offset(w * (0.48f + driftX * 0.6f), h * (0.82f + driftY * 0.8f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    magentaColor.copy(alpha = blob3Base * (waveAlpha / 0.32f)),
                    Color.Transparent
                ),
                center = c3,
                radius = radiusSub
            ),
            radius = radiusSub,
            center = c3
        )
    }
}
