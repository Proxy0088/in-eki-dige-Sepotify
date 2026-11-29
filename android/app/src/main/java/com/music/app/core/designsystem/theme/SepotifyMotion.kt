package com.music.app.core.designsystem.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

object SepotifyMotion {
    val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val EaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val TabsSlidingEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f) // transitions.dev --tabs-ease
    val ToggleEase = CubicBezierEasing(0.34f, 1.35f, 0.64f, 1f)     // transitions.dev --toggle-ease

    const val DURATION_PRESS = 130
    const val DURATION_FAST = 160
    const val DURATION_MEDIUM = 220
    const val DURATION_TABS_SLIDE = 250 // transitions.dev --tabs-dur
    const val DURATION_MODAL = 260
    const val DURATION_TOGGLE = 350     // transitions.dev --toggle-dur

    fun <T> uiTween(durationMs: Int = DURATION_MEDIUM) = tween<T>(
        durationMillis = durationMs,
        easing = EaseOut
    )

    fun <T> tabsSlideTween() = tween<T>(
        durationMillis = DURATION_TABS_SLIDE,
        easing = TabsSlidingEase
    )

    fun <T> toggleTween() = tween<T>(
        durationMillis = DURATION_TOGGLE,
        easing = ToggleEase
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMediumLow
    )
}

fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_PRESS),
        label = "tactile_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Scroll-aware left & right fade-out:
 * - At start: only right edge fades out
 * - While scrolling in middle: both left and right edges fade out
 * - At end: only left edge fades out
 */
fun Modifier.horizontalFadingEdge(
    listState: LazyListState,
    fadeWidth: Dp = 36.dp
): Modifier = composed {
    val leftAlpha by animateFloatAsState(
        targetValue = if (listState.canScrollBackward) 1f else 0f,
        animationSpec = SepotifyMotion.uiTween(180),
        label = "left_fade_alpha"
    )
    val rightAlpha by animateFloatAsState(
        targetValue = if (listState.canScrollForward) 1f else 0f,
        animationSpec = SepotifyMotion.uiTween(180),
        label = "right_fade_alpha"
    )

    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val fadePx = fadeWidth.toPx().coerceAtMost(size.width / 3f)
            if (fadePx > 0f && size.width > 0f) {
                val f = (fadePx / size.width).coerceIn(0.02f, 0.42f)
                val l0 = Color.Black.copy(alpha = 1f - leftAlpha)
                val l1 = Color.Black.copy(alpha = 1f - leftAlpha * 0.72f)
                val l2 = Color.Black.copy(alpha = 1f - leftAlpha * 0.30f)

                val r2 = Color.Black.copy(alpha = 1f - rightAlpha * 0.30f)
                val r1 = Color.Black.copy(alpha = 1f - rightAlpha * 0.72f)
                val r0 = Color.Black.copy(alpha = 1f - rightAlpha)

                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to l0,
                        (f * 0.35f) to l1,
                        (f * 0.70f) to l2,
                        f to Color.Black,
                        (1f - f) to Color.Black,
                        (1f - f * 0.70f) to r2,
                        (1f - f * 0.35f) to r1,
                        1f to r0
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

/**
 * Custom Toggle Switch implementing transitions.dev "Toggle" (27-toggle.md):
 * - 350ms cubic-bezier(0.34, 1.35, 0.64, 1) overshoot thumb travel
 * - Runs in graphicsLayer for zero re-layout
 */
@Composable
fun SepotifyToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    checkedTrackColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = SepotifyMotion.toggleTween(),
        label = "toggle_thumb_travel"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_PRESS),
        label = "toggle_thumb_press"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) checkedTrackColor else colors.borderMedium,
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
        label = "toggle_track_color"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, if (checked) checkedTrackColor else colors.borderSubtle, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    translationX = thumbOffset.toPx()
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Wraps a horizontally scrolling row with soft frosted Haze blur fades on the left & right edges.
 */
@Composable
fun HorizontalBlurFadingBox(
    modifier: Modifier = Modifier,
    fadeWidth: Dp = 20.dp,
    blurRadius: Dp = 7.dp,
    content: @Composable BoxScope.(Modifier) -> Unit
) {
    val rowHaze = remember { HazeState() }
    val colors = LocalSepotifyColors.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(modifier = modifier.fillMaxWidth()) {
        content(Modifier.haze(state = rowHaze))

        if (isApi31Plus) {
            val edgeStyle = HazeStyle(
                backgroundColor = Color.Transparent,
                tint = HazeTint(colors.background.copy(alpha = 0.18f)),
                blurRadius = blurRadius
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(fadeWidth)
                    .fillMaxHeight()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Black,
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .hazeChild(state = rowHaze, style = edgeStyle)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(fadeWidth)
                    .fillMaxHeight()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent,
                                1f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .hazeChild(state = rowHaze, style = edgeStyle)
            )
        }
    }
}
