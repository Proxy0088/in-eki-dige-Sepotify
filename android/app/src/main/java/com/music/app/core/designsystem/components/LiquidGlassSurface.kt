package com.music.app.core.designsystem.components

import android.graphics.BlurMaskFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.music.app.core.designsystem.theme.GlassActivePillDark
import com.music.app.core.designsystem.theme.GlassActivePillLight
import com.music.app.core.designsystem.theme.GlassBorderDark
import com.music.app.core.designsystem.theme.GlassBorderLight
import com.music.app.core.designsystem.theme.GlassButtonDark
import com.music.app.core.designsystem.theme.GlassButtonLight
import com.music.app.core.designsystem.theme.GlassDockDark
import com.music.app.core.designsystem.theme.GlassDockLight
import com.music.app.core.designsystem.theme.GlassHighlightDark
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

enum class LiquidGlassVariant {
    Dock,
    Button,
    ActivePill,
    Card,
    ClearGlass
}

/**
 * Casts an ambient drop shadow strictly OUTSIDE [shape] via `ClipOp.Difference` + `BlurMaskFilter.OUTER`,
 * preventing any dark gray elevation shadow fill from bleeding through transparent glass interiors.
 */
internal fun Modifier.externalGlassShadow(
    shape: Shape,
    elevation: Dp,
    shadowColor: Color
): Modifier = if (elevation <= 0.dp) this else this.drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val blurPx = elevation.toPx().coerceAtLeast(1f)
    drawIntoCanvas { canvas ->
        canvas.save()
        canvas.clipPath(path, ClipOp.Difference)
        val frameworkPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = shadowColor.toArgb()
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.OUTER)
        }
        canvas.nativeCanvas.drawPath(path.asAndroidPath(), frameworkPaint)
        canvas.restore()
    }
}

/**
 * Real-time AGSL optical crystal lens shader (API 33+):
 * - Clear optical interior with subtle 1.03x convex lens magnification
 * - Curved rounded-box SDF meniscus bevel along the rim bending background pixels
 * - Optical chromatic dispersion (R/G/B split along bezel normal)
 * - Crisp Fresnel rim catchlight on both Dark and Light Parchment surfaces
 */
internal const val LIQUID_GLASS_REFRACTION_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float isDark;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = resolution * 0.5;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;

    float d = sdRoundedBox(p, halfSize, r);

    float eps = 1.5;
    float2 n = float2(
        sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r),
        sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r)
    );
    float nLen = length(n);
    n = (nLen > 0.0001) ? (n / nLen) : float2(0.0, 0.0);

    float bezel = clamp(min(halfSize.x, halfSize.y) * 0.44, 12.0, 34.0);
    float rimT = clamp(1.0 - (-d / bezel), 0.0, 1.0);
    float lensCurve = rimT * rimT * (3.0 - 2.0 * rimT);

    float2 magOffset = -p * 0.03 * (1.0 - rimT * 0.45);
    float bendMag = lensCurve * (bezel * 0.85);
    float2 baseSample = fragCoord + magOffset - n * bendMag;

    float dispMag = lensCurve * 6.2;
    float2 maxCoord = max(resolution - float2(1.0), float2(1.0));
    float2 uvR = clamp(baseSample + n * dispMag, float2(0.5), maxCoord);
    float2 uvG = clamp(baseSample, float2(0.5), maxCoord);
    float2 uvB = clamp(baseSample - n * dispMag, float2(0.5), maxCoord);

    half4 colR = content.eval(uvR);
    half4 colG = content.eval(uvG);
    half4 colB = content.eval(uvB);

    half outA = max(colG.a, max(colR.a, colB.a));
    half4 refracted = half4(colR.r, colG.g, colB.b, outA);

    float specTop = clamp(dot(-n, float2(0.0, 1.0)), 0.0, 1.0);
    float fresnel = pow(rimT, 2.4);

    if (isDark > 0.5) {
        float rimGlow = fresnel * (0.14 + 0.14 * specTop);
        refracted.rgb += half3(rimGlow * refracted.a);
    } else {
        // Light Parchment mode: cool crystal Fresnel sheen + specular top catchlight so edges stay crisp on #FFFFFF
        half3 coolRim = half3(0.76, 0.85, 0.96) * refracted.a;
        refracted.rgb = mix(refracted.rgb, coolRim, half(fresnel * 0.18 * (1.0 - specTop)));
        refracted.rgb = mix(refracted.rgb, half3(refracted.a), half(fresnel * 0.30 * specTop));
    }

    refracted.rgb = clamp(refracted.rgb, half3(0.0), half3(refracted.a));
    return refracted;
}
"""

/**
 * Native Clear Liquid Glass Surface calibrated to `liquidglass.onemorethink.dev` optical presets:
 * - Zero internal shadow bleed (external halo only)
 * - API 31+: Transparent Haze backdrop capture with balanced subtle blur
 * - API 33+: Live AGSL RenderEffect rounded-bezel refraction + RGB chromatic dispersion on the glass lens only
 * - Fresnel multi-stop rim highlight, specular catchlight, and optional touch-point internal light glow
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(percent = 50),
    variant: LiquidGlassVariant = LiquidGlassVariant.Dock,
    borderWidth: Dp = 1.dp,
    blurRadius: Dp = 5.dp,
    customBaseColor: Color? = null,
    showTopHighlight: Boolean = true,
    pressGlowAlpha: Float = 0f,
    pressGlowCenter: Offset? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isClearOpticVariant = variant != LiquidGlassVariant.Card

    val baseColor = customBaseColor ?: when (variant) {
        LiquidGlassVariant.Dock -> if (isDark) {
            if (isApi31Plus) GlassDockDark else Color(0x8818181E)
        } else {
            if (isApi31Plus) GlassDockLight else Color(0x88FFFFFF)
        }
        LiquidGlassVariant.Button -> if (isDark) {
            if (isApi31Plus) GlassButtonDark else Color(0x8224242A)
        } else {
            if (isApi31Plus) GlassButtonLight else Color(0x80FFFFFF)
        }
        LiquidGlassVariant.ActivePill -> if (isDark) GlassActivePillDark else GlassActivePillLight
        LiquidGlassVariant.Card -> if (isDark) {
            if (isApi31Plus) Color(0xCC1C1C1E) else Color(0xF51C1C1E)
        } else {
            if (isApi31Plus) Color(0xB8FFFFFF) else Color(0xF8FFFFFF)
        }
        LiquidGlassVariant.ClearGlass -> if (isDark) {
            Color.White.copy(alpha = 0.03f)
        } else {
            Color.White.copy(alpha = 0.06f)
        }
    }

    val borderColor = when {
        variant == LiquidGlassVariant.ClearGlass -> Color.White.copy(alpha = 0.38f)
        isDark -> GlassBorderDark
        else -> GlassBorderLight
    }

    val highlightColor = when {
        variant == LiquidGlassVariant.ClearGlass -> Color.White.copy(alpha = 0.60f)
        isDark -> GlassHighlightDark
        else -> Color.White.copy(alpha = 0.94f)
    }

    val shadowElevation = when (variant) {
        LiquidGlassVariant.Dock -> if (isDark) 10.dp else 7.dp
        LiquidGlassVariant.Button -> if (isDark) 7.dp else 4.dp
        LiquidGlassVariant.ActivePill -> 0.dp
        LiquidGlassVariant.Card -> 14.dp
        LiquidGlassVariant.ClearGlass -> 0.dp
    }

    val shadowModifier = if (shadowElevation > 0.dp) {
        Modifier.externalGlassShadow(
            shape = shape,
            elevation = shadowElevation,
            shadowColor = Color.Black.copy(alpha = if (isDark) 0.38f else 0.11f)
        )
    } else {
        Modifier
    }

    val effectiveBlur = when (variant) {
        LiquidGlassVariant.ClearGlass -> minOf(blurRadius, 1.5.dp)
        LiquidGlassVariant.Card -> blurRadius
        else -> minOf(blurRadius, 9.dp)
    }

    val hazeModifier = if (hazeState != null && isApi31Plus) {
        Modifier.hazeChild(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = if (isClearOpticVariant) Color.Transparent else if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF),
                tint = null,
                blurRadius = effectiveBlur
            )
        )
    } else {
        Modifier
    }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val agslRenderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        isClearOpticVariant &&
        boxSize.width > 0 &&
        boxSize.height > 0
    ) {
        remember(boxSize, isDark) {
            runCatching {
                val shader = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL)
                val w = boxSize.width.toFloat()
                val h = boxSize.height.toFloat()
                shader.setFloatUniform("resolution", w, h)
                shader.setFloatUniform("cornerRadius", minOf(w, h) * 0.5f)
                shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }.getOrNull()
        }
    } else {
        null
    }

    val rimBrush = if (isClearOpticVariant) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.56f),
                    Color(0x4098D4FF),
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.36f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0x66B6D8FF),
                    Color(0xFFD2D2D7).copy(alpha = 0.85f),
                    Color.White.copy(alpha = 0.88f)
                )
            )
        }
    } else {
        Brush.verticalGradient(
            colors = listOf(
                borderColor.copy(alpha = (borderColor.alpha * 1.38f).coerceAtMost(1f)),
                borderColor.copy(alpha = (borderColor.alpha * 0.72f).coerceAtMost(1f)),
                borderColor.copy(alpha = (borderColor.alpha * 1.05f).coerceAtMost(1f))
            )
        )
    }

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .then(shadowModifier)
            .clip(shape)
            .border(
                width = borderWidth,
                brush = rimBrush,
                shape = shape
            )
    ) {
        // Layer 1: Optical backdrop lens (Haze capture -> AGSL bevel refraction & chromatic dispersion -> subtle clear tint)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (agslRenderEffect != null) {
                        Modifier.graphicsLayer {
                            renderEffect = agslRenderEffect
                        }
                    } else {
                        Modifier
                    }
                )
                .then(hazeModifier)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            baseColor.copy(alpha = (baseColor.alpha * 1.16f).coerceAtMost(1f)),
                            baseColor,
                            baseColor.copy(alpha = (baseColor.alpha * 0.86f).coerceAtMost(1f))
                        )
                    )
                )
        )

        // Layer 2: Surface optical catchlights + press-point glow (kept behind sharp icons/text)
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    if (showTopHighlight) {
                        val strokeW = 1.dp.toPx()
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    highlightColor,
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.10f, strokeW),
                            end = Offset(size.width * 0.90f, strokeW),
                            strokeWidth = strokeW
                        )
                        if (isClearOpticVariant) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0x4480D8FF),
                                        Color.White.copy(alpha = if (isDark) 0.24f else 0.56f),
                                        Color(0x44FFBA80),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.14f, size.height - strokeW),
                                end = Offset(size.width * 0.86f, size.height - strokeW),
                                strokeWidth = strokeW * 0.9f
                            )
                        }
                    }
                    if (pressGlowAlpha > 0.005f) {
                        val center = pressGlowCenter ?: Offset(size.width / 2f, size.height / 2f)
                        val radius = (maxOf(size.width, size.height) * 0.95f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = (0.38f * pressGlowAlpha).coerceIn(0f, 0.45f)),
                                    Color.White.copy(alpha = (0.14f * pressGlowAlpha).coerceIn(0f, 0.20f)),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = radius
                            ),
                            center = center,
                            radius = radius
                        )
                    }
                }
        )

        // Layer 3: Razor-sharp foreground icons & labels
        content()
    }
}
