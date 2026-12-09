package com.music.app.core.designsystem.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.app.core.designsystem.theme.DispersionAmber
import com.music.app.core.designsystem.theme.DispersionCyan
import com.music.app.core.designsystem.theme.DispersionRose
import com.music.app.core.designsystem.theme.DispersionViolet
import com.music.app.core.designsystem.theme.GlassActivePillDark
import com.music.app.core.designsystem.theme.GlassActivePillLight
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

enum class LiquidGlassVariant {
    Dock,
    Button,
    ActivePill,
    Card,
    ClearGlass // Crystal-clear refractive glass with chromatic dispersion bevel
}

/**
 * True Clear Liquid Glass Surface modeled after liquidglass.onemorethink.dev optics:
 * - Crystal-clear backdrop (no muddy dark fill) so colors underneath shine vividly through
 * - Hardware-accelerated Haze optical blur on API 31+ (with crisp clear fallback on API 24-30)
 * - Prismatic RGB chromatic dispersion rim along curved bezel edges
 * - 45-degree Fresnel diagonal catch-light + internal bottom caustic bounce
 * - Optional touch-point internal press light (GLOW/LIGHT from liquidglass engine)
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(percent = 50),
    variant: LiquidGlassVariant = LiquidGlassVariant.ClearGlass,
    borderWidth: Dp = 1.1.dp,
    blurRadius: Dp = 12.dp,
    customBaseColor: Color? = null,
    showTopHighlight: Boolean = true,
    showChromaticRefraction: Boolean = true,
    pressLightOrigin: Offset = Offset.Unspecified,
    pressLightStrength: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // Crystal-clear base veil (extremely low alpha so real background colors refract clearly)
    val baseColor = customBaseColor ?: when (variant) {
        LiquidGlassVariant.Dock -> if (isDark) {
            if (isApi31Plus) Color.White.copy(alpha = 0.06f) else Color(0xA61A1A20)
        } else {
            if (isApi31Plus) Color.White.copy(alpha = 0.24f) else Color(0xDCFFFFFF)
        }
        LiquidGlassVariant.Button -> if (isDark) {
            if (isApi31Plus) Color.White.copy(alpha = 0.07f) else Color(0x991C1C22)
        } else {
            if (isApi31Plus) Color.White.copy(alpha = 0.26f) else Color(0xD8FFFFFF)
        }
        LiquidGlassVariant.ActivePill -> if (isDark) GlassActivePillDark else GlassActivePillLight
        LiquidGlassVariant.Card -> if (isDark) {
            if (isApi31Plus) Color(0x38121216) else Color(0xE616161C)
        } else {
            if (isApi31Plus) Color(0x78FFFFFF) else Color(0xF2FFFFFF)
        }
        LiquidGlassVariant.ClearGlass -> if (isDark) {
            if (isApi31Plus) Color.White.copy(alpha = 0.055f) else Color(0x731C1C22)
        } else {
            if (isApi31Plus) Color.White.copy(alpha = 0.20f) else Color(0xCCFFFFFF)
        }
    }

    // Haze live backdrop blur with pure transparent background so colors are never greyed out
    val hazeModifier = if (hazeState != null && isApi31Plus) {
        val subtleTint = when (variant) {
            LiquidGlassVariant.Card -> if (isDark) Color(0x26000000) else Color(0x38FFFFFF)
            else -> if (isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.14f)
        }
        Modifier.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = Color.Transparent,
                tint = HazeTint(subtleTint),
                blurRadius = blurRadius
            )
        )
    } else {
        Modifier
    }

    // Crisp Fresnel specular edge gradient (45-deg light source: bright top-left + opposite bounce)
    val rimAlphaHigh = if (isDark) 0.58f else 0.85f
    val rimAlphaMid = if (isDark) 0.14f else 0.26f
    val rimAlphaBounce = if (isDark) 0.34f else 0.52f

    Box(
        modifier = modifier
            .clip(shape)
            .then(hazeModifier)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = (baseColor.alpha * 1.45f).coerceAtMost(0.95f)),
                        baseColor.copy(alpha = (baseColor.alpha * 0.72f).coerceAtMost(0.95f)),
                        baseColor.copy(alpha = (baseColor.alpha * 1.15f).coerceAtMost(0.95f))
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                val outline = shape.createOutline(size, layoutDirection, this)

                // 1. Subtle convex optical lens sheen (bright glass crown + caustic bottom bounce)
                drawOutline(
                    outline = outline,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (isDark) 0.16f else 0.36f),
                        0.28f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = if (isDark) 0.08f else 0.20f)
                    )
                )

                // 2. Chromatic Dispersion Inner Bezel (visible RGB light refraction along glass edge)
                if (showChromaticRefraction) {
                    val dispAlpha = if (isDark) 0.34f else 0.28f
                    drawOutline(
                        outline = outline,
                        brush = Brush.sweepGradient(
                            0.00f to DispersionCyan.copy(alpha = dispAlpha),
                            0.18f to Color.White.copy(alpha = dispAlpha * 0.45f),
                            0.34f to DispersionRose.copy(alpha = dispAlpha * 0.88f),
                            0.52f to DispersionAmber.copy(alpha = dispAlpha * 0.72f),
                            0.70f to Color.White.copy(alpha = dispAlpha * 0.40f),
                            0.86f to DispersionViolet.copy(alpha = dispAlpha * 0.90f),
                            1.00f to DispersionCyan.copy(alpha = dispAlpha)
                        ),
                        style = Stroke(width = (borderWidth + 1.1.dp).toPx())
                    )
                }

                // 3. Draw child content cleanly inside the refractive glass
                drawContent()

                // 4. Internal Press Flash Light (GLOW / LIGHT from liquidglass engine)
                if (pressLightStrength > 0.005f) {
                    val center = if (pressLightOrigin != Offset.Unspecified) {
                        pressLightOrigin
                    } else {
                        Offset(size.width / 2f, size.height / 2f)
                    }
                    val radius = (maxOf(size.width, size.height) * (0.85f + (1f - pressLightStrength) * 0.45f))
                        .coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color.White.copy(alpha = (0.42f * pressLightStrength).coerceIn(0f, 0.55f)),
                            0.45f to Color.White.copy(alpha = (0.16f * pressLightStrength).coerceIn(0f, 0.25f)),
                            1.0f to Color.Transparent,
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Plus
                    )
                }

                // 5. Sharp Top Specular Meniscus Catch-Light
                if (showTopHighlight && size.width > 12f) {
                    val strokeW = 1.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.55f else 0.82f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.14f, strokeW * 0.8f),
                        end = Offset(size.width * 0.86f, strokeW * 0.8f),
                        strokeWidth = strokeW
                    )
                }
            }
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = rimAlphaHigh),
                        Color.White.copy(alpha = rimAlphaMid),
                        Color.White.copy(alpha = rimAlphaMid * 0.6f),
                        Color.White.copy(alpha = rimAlphaBounce)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}
