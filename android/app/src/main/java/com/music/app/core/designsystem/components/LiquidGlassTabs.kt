package com.music.app.core.designsystem.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.theme.DispersionAmber
import com.music.app.core.designsystem.theme.DispersionCyan
import com.music.app.core.designsystem.theme.DispersionRose
import com.music.app.core.designsystem.theme.DispersionViolet
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class LiquidGlassTabItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color
)

/**
 * Liquid Glass Segmented Tabs faithfully modeled after liquidglass.onemorethink.dev/r/tabs.json:
 * - Preserves each tab's distinct highlight accent color (Online / IR Net / Local)
 * - Tap OR press-and-drag: the active selection lifts into a crystal-clear magnifying Liquid Glass lens
 *   that swells while traveling (TRAVEL_W = +12%, TRAVEL_H = +35%, matching glass-lens.tsx!)
 * - Slides with SPRINGS.slide (omega=14, zeta=0.75) or tracks the dragged finger directly (SPRINGS.drag)
 * - Displays chromatic RGB bezel dispersion and specular Fresnel reflection while in glass state,
 *   then settles cleanly into the colored frosted highlight pill on arrival.
 */
@Composable
fun <T> LiquidGlassTabs(
    items: List<LiquidGlassTabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (items.isEmpty()) return

    val colors = LocalSepotifyColors.current
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val selectedIndex = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val activeAccent = items[selectedIndex].accentColor

    var isDragging by remember { mutableStateOf(false) }
    var isHolding by remember { mutableStateOf(false) }
    var isTraveling by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    // Trigger magnifying glass lens swell whenever selected index changes via tap
    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            isTraveling = true
            dragIndexFloat = selectedIndex.toFloat()
            delay(280)
            isTraveling = false
        }
    }

    val lensActive = isDragging || isHolding || isTraveling

    // Smooth lens position: SPRINGS.drag when dragging, SPRINGS.slide (zeta=0.75) when tapping
    val animatedIndex by animateFloatAsState(
        targetValue = if (isDragging) dragIndexFloat else selectedIndex.toFloat(),
        animationSpec = if (isDragging) {
            spring(dampingRatio = 0.99f, stiffness = 1400f)
        } else {
            spring(dampingRatio = 0.75f, stiffness = 210f)
        },
        label = "glass_lens_index"
    )

    // TRAVEL_W = +12%, TRAVEL_H = +35% swell from glass-lens.tsx!
    val lensScaleX by animateFloatAsState(
        targetValue = if (lensActive) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 280f),
        label = "glass_lens_scale_x"
    )
    val lensScaleY by animateFloatAsState(
        targetValue = if (lensActive) 1.32f else 1.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 280f),
        label = "glass_lens_scale_y"
    )
    // Clear glass optical intensity (0 = resting colored pill, 1 = crystal-clear magnifying lens)
    val glassClarity by animateFloatAsState(
        targetValue = if (lensActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 300f),
        label = "glass_lens_clarity"
    )

    // Interpolated accent color follows the lens across tabs seamlessly
    val nearestIndex = animatedIndex.roundToInt().coerceIn(0, items.lastIndex)
    val lensAccent by animateColorAsState(
        targetValue = items[nearestIndex].accentColor,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "glass_lens_accent"
    )

    // Outer segmented track
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .then(
                if (hazeState != null && isApi31Plus) {
                    Modifier.hazeChild(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tint = HazeTint(if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f)),
                            blurRadius = 10.dp
                        )
                    )
                } else {
                    Modifier
                }
            )
            .background(
                if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.055f),
                CircleShape
            )
            .border(
                width = 0.8.dp,
                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f),
                shape = CircleShape
            )
            .padding(4.dp)
    ) {
        val count = items.size
        val innerWidthPx = with(density) { maxWidth.toPx() }
        val tabWidthDp = maxWidth / count
        val tabWidthPx = innerWidthPx / count.coerceAtLeast(1)

        // Gesture layer supporting both instant tap and Apple-style press-and-slide lens dragging
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items, selected) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downIdx = (down.position.x / tabWidthPx).toInt().coerceIn(0, items.lastIndex)
                        isHolding = true
                        var movedFar = false
                        val startX = down.position.x
                        var lastHapticIdx = downIdx

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                val finalIdx = if (movedFar) {
                                    dragIndexFloat.roundToInt().coerceIn(0, items.lastIndex)
                                } else {
                                    (change.position.x / tabWidthPx).toInt().coerceIn(0, items.lastIndex)
                                }
                                isDragging = false
                                isHolding = false
                                if (items[finalIdx].value != selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(items[finalIdx].value)
                                }
                                break
                            }
                            if (abs(change.position.x - startX) > 10f) {
                                movedFar = true
                                isDragging = true
                                change.consume()
                                val frac = ((change.position.x - tabWidthPx * 0.5f) / tabWidthPx)
                                    .coerceIn(0f, items.lastIndex.toFloat())
                                dragIndexFloat = frac
                                val hoverIdx = frac.roundToInt().coerceIn(0, items.lastIndex)
                                if (hoverIdx != lastHapticIdx) {
                                    lastHapticIdx = hoverIdx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                }
        ) {
            // 1. Traveling Liquid Glass Lens (behind text when settled, luminous refractive glass when traveling)
            val lensOffsetX = (animatedIndex * tabWidthPx).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(lensOffsetX, 0) }
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                        shadowElevation = (4.dp + 8.dp * glassClarity).toPx()
                        shape = CircleShape
                        clip = false
                    }
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                // Resting: rich tinted tab color (preserved!); Traveling: crystal-clear lens with color aura!
                                lensAccent.copy(alpha = (0.26f * (1f - glassClarity * 0.58f)).coerceIn(0.09f, 0.30f)),
                                lensAccent.copy(alpha = (0.18f * (1f - glassClarity * 0.65f)).coerceIn(0.05f, 0.22f))
                            )
                        ),
                        shape = CircleShape
                    )
                    .drawWithContent {
                        drawContent()
                        val outline = CircleShape.createOutline(size, layoutDirection, this)

                        // Clear glass convex meniscus highlight
                        drawOutline(
                            outline = outline,
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.22f + 0.34f * glassClarity),
                                0.38f to Color.Transparent,
                                0.80f to Color.Transparent,
                                1.0f to Color.White.copy(alpha = 0.08f + 0.16f * glassClarity)
                            )
                        )

                        // Chromatic RGB refraction rim that intensifies as the lens swells & travels
                        val dispAlpha = 0.22f + 0.42f * glassClarity
                        drawOutline(
                            outline = outline,
                            brush = Brush.sweepGradient(
                                0.00f to DispersionCyan.copy(alpha = dispAlpha),
                                0.25f to lensAccent.copy(alpha = dispAlpha + 0.18f),
                                0.50f to DispersionRose.copy(alpha = dispAlpha * 0.9f),
                                0.72f to DispersionAmber.copy(alpha = dispAlpha * 0.8f),
                                0.88f to DispersionViolet.copy(alpha = dispAlpha * 0.9f),
                                1.00f to DispersionCyan.copy(alpha = dispAlpha)
                            ),
                            style = Stroke(width = (1.1.dp + 0.7.dp * glassClarity).toPx())
                        )

                        // Sharp top specular rim
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.45f + 0.40f * glassClarity),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.width * 0.14f, 1.dp.toPx()),
                            end = Offset(size.width * 0.86f, 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    .border(
                        width = 0.9.dp,
                        color = lensAccent.copy(alpha = 0.48f - 0.12f * glassClarity),
                        shape = CircleShape
                    )
            )

            // 2. Tab Labels & Icons (brightened smoothly where the lens passes over them)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val distance = abs(animatedIndex - idx.toFloat())
                    val coverage = (1f - distance).coerceIn(0f, 1f)
                    val isSelected = idx == nearestIndex

                    val contentColor by animateColorAsState(
                        targetValue = if (coverage > 0.45f) item.accentColor else colors.textSecondary,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                        label = "glass_tab_item_color"
                    )

                    // Subtle magnification directly under the traveling lens
                    val itemMagnify = 1f + (coverage * glassClarity * 0.07f)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = itemMagnify
                                scaleY = itemMagnify
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
