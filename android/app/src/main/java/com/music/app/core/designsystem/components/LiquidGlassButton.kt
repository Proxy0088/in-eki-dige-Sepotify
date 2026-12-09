package com.music.app.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs

/**
 * Physical animation state matching `liquidglass.onemorethink.dev/r/button.json`:
 * - Press swells the glass (`PRESS_SCALE = 1.08f`) on `SPRINGS.press` (`zeta = 0.60`, `stiffness = 280f`)
 * - Dragging while held pulls & stretches the gel gently (`PULL` physics) and snaps back on release
 * - Internal radial white light emanates from the touch point (`pressOffset`, `glowAlpha`)
 */
@Stable
class LiquidGlassPressState internal constructor() {
    var isPressed by mutableStateOf(false)
        internal set
    var pressOffset by mutableStateOf<Offset?>(null)
        internal set
    var pullTarget by mutableStateOf(Offset.Zero)
        internal set
    var boxSize by mutableStateOf(IntSize.Zero)
        internal set
}

@Composable
fun rememberLiquidGlassPressState(): LiquidGlassPressState = remember { LiquidGlassPressState() }

@Composable
fun Modifier.liquidGlassButtonEffect(
    state: LiquidGlassPressState,
    pressSwellScale: Float = 1.08f,
    enablePull: Boolean = true,
    maxPullDp: Dp = 6.dp
): Modifier {
    val maxPullPx = with(LocalDensity.current) { maxPullDp.toPx() }

    val scale by animateFloatAsState(
        targetValue = if (state.isPressed) pressSwellScale else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 280f),
        label = "lg_press_swell"
    )
    val pull by animateOffsetAsState(
        targetValue = if (state.isPressed && enablePull) state.pullTarget else Offset.Zero,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 280f),
        label = "lg_pull"
    )

    val stretchX = if (maxPullPx > 0f) {
        1f + (abs(pull.x) / maxPullPx) * 0.045f - (abs(pull.y) / maxPullPx) * 0.02f
    } else 1f
    val stretchY = if (maxPullPx > 0f) {
        1f + (abs(pull.y) / maxPullPx) * 0.045f - (abs(pull.x) / maxPullPx) * 0.02f
    } else 1f

    return this
        .pointerInput(enablePull, maxPullPx) {
            state.boxSize = size
            awaitPointerEventScope {
                var startPos: Offset? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    state.boxSize = size
                    val pressedChange = event.changes.firstOrNull { it.pressed }
                    if (pressedChange != null) {
                        if (!state.isPressed) {
                            state.isPressed = true
                            startPos = pressedChange.position
                        }
                        state.pressOffset = pressedChange.position
                        if (enablePull && startPos != null) {
                            val delta = pressedChange.position - startPos!!
                            // Rubber damping (matches engine.ts PULL curve)
                            val rx = (delta.x * 0.28f).coerceIn(-maxPullPx, maxPullPx)
                            val ry = (delta.y * 0.28f).coerceIn(-maxPullPx, maxPullPx)
                            state.pullTarget = Offset(rx, ry)
                        }
                    } else if (state.isPressed) {
                        state.isPressed = false
                        state.pullTarget = Offset.Zero
                        startPos = null
                    }
                }
            }
        }
        .graphicsLayer {
            translationX = pull.x
            translationY = pull.y
            scaleX = scale * stretchX
            scaleY = scale * stretchY
        }
}

@Composable
fun rememberLiquidGlassGlowAlpha(isPressed: Boolean): Float {
    val alpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (isPressed) tween(90) else tween(220),
        label = "lg_glow_alpha"
    )
    return alpha
}

/**
 * Reusable Liquid Glass Button modeled on `liquidglass.onemorethink.dev/r/button.json`:
 * - Swells (`1.08f`) on press with elastic gel spring (`dampingRatio = 0.60f`)
 * - Slight rubber gel pull following held pointer
 * - Touch-point internal radial white glow + Fresnel specular rim
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    hazeState: HazeState? = null,
    variant: LiquidGlassVariant = LiquidGlassVariant.Button,
    icon: ImageVector? = null,
    iconSize: Dp = 20.dp,
    tint: Color = Color.White,
    contentDescription: String? = null,
    content: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glassState = rememberLiquidGlassPressState()
    val glowAlpha = rememberLiquidGlassGlowAlpha(glassState.isPressed)

    LiquidGlassSurface(
        modifier = modifier
            .size(size)
            .liquidGlassButtonEffect(glassState, pressSwellScale = 1.08f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        hazeState = hazeState,
        shape = shape,
        variant = variant,
        borderWidth = 1.dp,
        blurRadius = 2.5.dp,
        showTopHighlight = true,
        pressGlowAlpha = glowAlpha,
        pressGlowCenter = glassState.pressOffset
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
