package com.music.app.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.sign

/**
 * Liquid Glass Button faithfully modeled after liquidglass.onemorethink.dev/r/button.json:
 * - Swells gently under the pointer (scale -> 1.055f, SPRINGS.press: omega=16, zeta=0.6)
 * - Follows a held/dragged pointer through soft rubber-band resistance (PULL) and springs back like gel
 * - Illuminates from within at the exact touch coordinates (GLOW / LIGHT)
 * - Crystal-clear refractive glass with chromatic dispersion bevel
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    hazeState: HazeState? = null,
    variant: LiquidGlassVariant = LiquidGlassVariant.ClearGlass,
    icon: ImageVector? = null,
    iconSize: Dp = 20.dp,
    tint: Color = Color.White,
    pullEnabled: Boolean = true,
    contentDescription: String? = null,
    content: (@Composable () -> Unit)? = null
) {
    LiquidGlassInteractiveShell(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = shape,
        hazeState = hazeState,
        variant = variant,
        pullEnabled = pullEnabled,
        swellScale = 1.06f
    ) {
        Box(
            modifier = Modifier.matchParentSize(),
            contentAlignment = Alignment.Center
        ) {
            if (content != null) {
                content()
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Capsule / Pill / Custom-sized Clear Liquid Glass Button with the exact same
 * swell + rubber-band pull + internal touch light physics as [LiquidGlassButton].
 */
@Composable
fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    hazeState: HazeState? = null,
    variant: LiquidGlassVariant = LiquidGlassVariant.ClearGlass,
    blurRadius: Dp = 12.dp,
    pullEnabled: Boolean = true,
    swellScale: Float = 1.045f,
    customBaseColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassInteractiveShell(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        hazeState = hazeState,
        variant = variant,
        blurRadius = blurRadius,
        pullEnabled = pullEnabled,
        swellScale = swellScale,
        customBaseColor = customBaseColor,
        content = content
    )
}

@Composable
private fun LiquidGlassInteractiveShell(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    hazeState: HazeState? = null,
    variant: LiquidGlassVariant = LiquidGlassVariant.ClearGlass,
    blurRadius: Dp = 12.dp,
    pullEnabled: Boolean = true,
    swellScale: Float = 1.055f,
    customBaseColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val maxReachPx = with(density) { 6.dp.toPx() }
    val slopPx = with(density) { 26.dp.toPx() }

    var isPressed by remember { mutableStateOf(false) }
    var pressOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var targetPullX by remember { mutableStateOf(0f) }
    var targetPullY by remember { mutableStateOf(0f) }

    // SPRINGS.press (omega=16, zeta=0.6) -> lively gel swell under the finger
    val scale by animateFloatAsState(
        targetValue = if (isPressed) swellScale else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 260f),
        label = "glass_btn_swell"
    )
    // Rubber-band pull along pointer movement, springing back like liquid gel on release
    val pullX by animateFloatAsState(
        targetValue = targetPullX,
        animationSpec = if (isPressed) {
            spring(dampingRatio = 0.92f, stiffness = 480f)
        } else {
            spring(dampingRatio = 0.56f, stiffness = 260f)
        },
        label = "glass_pull_x"
    )
    val pullY by animateFloatAsState(
        targetValue = targetPullY,
        animationSpec = if (isPressed) {
            spring(dampingRatio = 0.92f, stiffness = 480f)
        } else {
            spring(dampingRatio = 0.56f, stiffness = 260f)
        },
        label = "glass_pull_y"
    )
    // Internal light flash blooming from the touch point (GLOW / LIGHT)
    val lightStrength by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (isPressed) {
            spring(dampingRatio = 0.85f, stiffness = 620f)
        } else {
            spring(dampingRatio = 0.92f, stiffness = 180f)
        },
        label = "glass_press_light"
    )

    // Subtle directional stretch along the pull vector (rubber-band liquid elasticity)
    val stretchX = 1f + (abs(pullX) / maxReachPx.coerceAtLeast(1f)) * 0.045f
    val stretchY = 1f + (abs(pullY) / maxReachPx.coerceAtLeast(1f)) * 0.045f

    LiquidGlassSurface(
        modifier = modifier
            .graphicsLayer {
                translationX = pullX
                translationY = pullY
                scaleX = scale * stretchX
                scaleY = scale * stretchY
            }
            .pointerInput(onClick, pullEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    pressOrigin = down.position
                    val startPos = down.position
                    var releasedInside = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            break
                        }
                        if (!change.pressed) {
                            val insideBounds =
                                change.position.x >= -slopPx &&
                                    change.position.x <= size.width + slopPx &&
                                    change.position.y >= -slopPx &&
                                    change.position.y <= size.height + slopPx
                            releasedInside = insideBounds && !change.isConsumed
                            if (releasedInside) {
                                change.consume()
                            }
                            break
                        }
                        if (pullEnabled) {
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            // Rubber-band resistance curve (PULL.resistance = 0.55)
                            targetPullX = rubberBand(dx, maxReachPx)
                            targetPullY = rubberBand(dy, maxReachPx)
                        }
                    }

                    isPressed = false
                    targetPullX = 0f
                    targetPullY = 0f
                    if (releasedInside) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                }
            },
        hazeState = hazeState,
        shape = shape,
        variant = variant,
        blurRadius = blurRadius,
        borderWidth = 1.1.dp,
        customBaseColor = customBaseColor,
        showTopHighlight = true,
        showChromaticRefraction = true,
        pressLightOrigin = pressOrigin,
        pressLightStrength = lightStrength,
        content = content
    )
}

private fun rubberBand(distance: Float, maxReach: Float): Float {
    if (maxReach <= 0f) return 0f
    val absD = abs(distance)
    val resisted = (absD * 0.55f * maxReach) / (absD * 0.55f + maxReach)
    return sign(distance) * resisted
}
