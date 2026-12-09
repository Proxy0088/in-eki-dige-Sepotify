package com.music.app.core.designsystem.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Calibration matching `liquidglass.onemorethink.dev/r/tabs.json` (`glass-lens.tsx`):
 * - Swell on travel/press/drag: width +12%, height +35%
 * - Resting flat colored highlight cross-fades cleanly into clear refracting glass lens
 */
private const val LENS_TRAVEL_W = 0.12f
private const val LENS_TRAVEL_H = 0.35f
private const val LENS_HOLD_MS = 100L

private const val GLASS_TAB_LENS_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float openAmount;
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

    float bezel = clamp(min(halfSize.x, halfSize.y) * 0.48, 12.0, 32.0);
    float rimT = clamp(1.0 - (-d / bezel), 0.0, 1.0);
    float lensCurve = rimT * rimT * (3.0 - 2.0 * rimT);

    // Magnifies underlying tab icon & text when swollen + bends along curved bezel
    float2 magOffset = -p * (0.11 * openAmount) * (1.0 - rimT * 0.35);
    float bendMag = lensCurve * (bezel * 0.85 * openAmount);
    float2 baseSample = fragCoord + magOffset - n * bendMag;

    float dispMag = lensCurve * (5.8 * openAmount);
    float2 maxCoord = max(resolution - float2(1.0), float2(1.0));
    float2 uvR = clamp(baseSample + n * dispMag, float2(0.5), maxCoord);
    float2 uvG = clamp(baseSample, float2(0.5), maxCoord);
    float2 uvB = clamp(baseSample - n * dispMag, float2(0.5), maxCoord);

    half4 colR = content.eval(uvR);
    half4 colG = content.eval(uvG);
    half4 colB = content.eval(uvB);

    half4 refracted = half4(colR.r, colG.g, colB.b, colG.a);

    float specTop = clamp(dot(-n, float2(0.0, 1.0)), 0.0, 1.0);
    float fresnel = pow(rimT, 2.4) * openAmount;
    float rimGlow = fresnel * (0.14 + 0.16 * specTop);

    if (isDark > 0.5) {
        refracted.rgb += half3(rimGlow * refracted.a);
    } else {
        refracted.rgb = mix(refracted.rgb, half3(refracted.a), half(rimGlow * 0.72));
    }

    refracted.rgb = clamp(refracted.rgb, half3(0.0), half3(refracted.a));
    return refracted;
}
"""

data class GlassTabItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val pillColor: Color
)

/**
 * Segmented Control with `liquidglass.onemorethink.dev/r/tabs.json` (`GlassTabs` + `GlassLens`) behavior:
 * - Preserves each tab's semantic color (`accentColor` & `pillColor`) in both resting and sliding states
 * - Resting: clean tinted pill inside the track
 * - Press / Hold (100ms) / Drag / Selection switch: swells (+12% W, +35% H) into clear optical crystal glass
 *   that magnifies & bends the underlying options via AGSL refraction + dispersion, then settles back into the pill.
 */
@Composable
fun <T> GlassTabs(
    items: List<GlassTabItem<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    trackHeight: Dp = 44.dp
) {
    if (items.isEmpty()) return

    val colors = LocalSepotifyColors.current
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val paddingPx = with(density) { 4.dp.toPx() }
    val count = items.size
    val selectedIndex = items.indexOfFirst { it.value == selectedValue }.coerceAtLeast(0)
    val visualSelectedIndex = if (isRtl) (count - 1 - selectedIndex) else selectedIndex
    val selectedItem = items[selectedIndex]

    val currentItems by rememberUpdatedState(items)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentIsRtl by rememberUpdatedState(isRtl)
    val currentOnSelect by rememberUpdatedState(onSelect)

    var trackSize by remember { mutableStateOf(IntSize.Zero) }
    val innerWidthPx = (trackSize.width.toFloat() - paddingPx * 2f).coerceAtLeast(1f)
    val innerHeightPx = (trackSize.height.toFloat() - paddingPx * 2f).coerceAtLeast(1f)
    val tabWidthPx = innerWidthPx / count.toFloat()
    val targetCenterX = paddingPx + tabWidthPx * (visualSelectedIndex + 0.5f)

    val lensCenterX = remember { Animatable(0f) }
    var initializedCenter by remember { mutableStateOf(false) }

    var isPressed by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragCenterX by remember { mutableFloatStateOf(targetCenterX) }
    var touchOffsetInLens by remember { mutableStateOf<Offset?>(null) }
    var isTraveling by remember { mutableStateOf(false) }

    // Synchronize lens center X with active tab OR live finger drag
    LaunchedEffect(trackSize, visualSelectedIndex, isDragging, dragCenterX) {
        if (trackSize.width <= 0) return@LaunchedEffect
        if (!initializedCenter) {
            lensCenterX.snapTo(targetCenterX)
            initializedCenter = true
            isTraveling = false
            return@LaunchedEffect
        }
        if (isDragging) {
            val minCenter = paddingPx + tabWidthPx * 0.5f
            val maxCenter = trackSize.width - paddingPx - tabWidthPx * 0.5f
            val clamped = dragCenterX.coerceIn(minCenter, maxCenter)
            isTraveling = abs(lensCenterX.value - targetCenterX) > tabWidthPx * 0.06f
            lensCenterX.animateTo(
                targetValue = clamped,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 620f)
            )
        } else {
            isTraveling = abs(lensCenterX.value - targetCenterX) > tabWidthPx * 0.06f
            lensCenterX.animateTo(
                targetValue = targetCenterX,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
            )
            isTraveling = false
        }
    }

    val distanceTraveling = trackSize.width > 0 && abs(lensCenterX.value - targetCenterX) > tabWidthPx * 0.06f
    val lensOpenTarget = if (isPressed || isDragging || isTraveling || distanceTraveling) 1f else 0f

    val openProgress by animateFloatAsState(
        targetValue = lensOpenTarget,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 320f),
        label = "glass_tabs_open"
    )

    // Preview whichever tab the lens is currently passing over during drag, otherwise selected tab color
    val activeLensTab = remember(lensCenterX.value, tabWidthPx, trackSize.width, selectedIndex, isDragging, isRtl) {
        if (trackSize.width > 0 && isDragging) {
            val relX = (lensCenterX.value - paddingPx).coerceIn(0f, innerWidthPx - 1f)
            val visIdx = (relX / tabWidthPx).toInt().coerceIn(0, count - 1)
            val dataIdx = if (isRtl) (count - 1 - visIdx) else visIdx
            items[dataIdx]
        } else {
            selectedItem
        }
    }

    val animatedPillColor by animateColorAsState(
        targetValue = activeLensTab.pillColor,
        animationSpec = SepotifyMotion.tabsSlideTween(),
        label = "glass_tabs_pill_color"
    )
    val animatedAccentColor by animateColorAsState(
        targetValue = activeLensTab.accentColor,
        animationSpec = SepotifyMotion.tabsSlideTween(),
        label = "glass_tabs_accent_color"
    )

    val tabHazeState = remember { HazeState() }
    val trackShape = RoundedCornerShape(16.dp)
    val restPillShape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(trackHeight)
            .onSizeChanged { trackSize = it }
            .pointerInput(count) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (size.width <= 0) return@awaitEachGesture

                    val localTabW = ((size.width - paddingPx * 2f) / count.toFloat()).coerceAtLeast(1f)
                    val downVisIdx = (((down.position.x - paddingPx) / localTabW).toInt()).coerceIn(0, count - 1)
                    val downIdx = if (currentIsRtl) (count - 1 - downVisIdx) else downVisIdx
                    val isSameAsSelected = downIdx == currentSelectedIndex

                    touchOffsetInLens = down.position
                    if (isSameAsSelected) {
                        isPressed = true
                    }

                    var dragStarted = false
                    var holdOpened = isSameAsSelected
                    val touchSlop = viewConfiguration.touchSlop
                    val holdStartTime = down.uptimeMillis

                    while (true) {
                        val remainingWait = if (!holdOpened) {
                            (LENS_HOLD_MS - (System.currentTimeMillis() - holdStartTime)).coerceAtLeast(1L)
                        } else {
                            50L
                        }

                        val event = withTimeoutOrNull(remainingWait) {
                            awaitPointerEvent(PointerEventPass.Main)
                        }

                        if (event == null) {
                            // Hold threshold (100ms) reached without lifting -> pop glass open at touch spot
                            if (!holdOpened) {
                                holdOpened = true
                                isPressed = true
                                isDragging = true
                                dragCenterX = down.position.x
                            }
                            continue
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            // Released!
                            if (dragStarted || holdOpened) {
                                val releaseX = change?.position?.x ?: down.position.x
                                val relVis = (((releaseX - paddingPx) / localTabW).toInt()).coerceIn(0, count - 1)
                                val targetIdx = if (currentIsRtl) (count - 1 - relVis) else relVis
                                val chosen = currentItems.getOrNull(targetIdx)
                                if (chosen != null) {
                                    currentOnSelect(chosen.value)
                                }
                            } else {
                                // Quick tap before 100ms -> select tapped tab and let lens glide over!
                                val tapItem = currentItems.getOrNull(downIdx)
                                if (tapItem != null) {
                                    currentOnSelect(tapItem.value)
                                }
                            }
                            isPressed = false
                            isDragging = false
                            touchOffsetInLens = null
                            break
                        }

                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (!dragStarted) {
                            if (abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.15f && !isSameAsSelected && !holdOpened) {
                                // User is scrolling Vertically -> bail cleanly
                                isPressed = false
                                isDragging = false
                                touchOffsetInLens = null
                                break
                            }
                            if (abs(dx) > touchSlop || holdOpened) {
                                dragStarted = true
                                holdOpened = true
                                isPressed = true
                                isDragging = true
                                change.consume()
                            }
                        } else {
                            change.consume()
                        }

                        if (dragStarted || holdOpened) {
                            dragCenterX = change.position.x
                            touchOffsetInLens = change.position
                        }
                    }
                }
            }
    ) {
        // 1. Segmented Track + Option Labels (captured into tabHazeState for live lens refraction)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = tabHazeState)
                .clip(trackShape)
                .background(colors.surfaceCard)
                .border(1.dp, colors.borderSubtle, trackShape)
                .padding(4.dp)
        ) {
            // Resting semantic colored highlight pill (fades out cleanly while glass lens travels/opens)
            if (trackSize.width > 0) {
                val restAlpha = (1f - openProgress * 1.35f).coerceIn(0f, 1f)
                if (restAlpha > 0.01f) {
                    val pillLeftPx = (lensCenterX.value - paddingPx - tabWidthPx * 0.5f)
                        .coerceIn(0f, (innerWidthPx - tabWidthPx).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .absoluteOffset { IntOffset(pillLeftPx.roundToInt(), 0) }
                            .width(with(density) { tabWidthPx.toDp() })
                            .fillMaxHeight()
                            .graphicsLayer { alpha = restAlpha }
                            .clip(restPillShape)
                            .background(animatedPillColor)
                            .border(
                                width = 0.85.dp,
                                color = animatedAccentColor.copy(alpha = if (isDark) 0.36f else 0.28f),
                                shape = restPillShape
                            )
                    )
                }
            }

            // Tab options Row (stays razor sharp in both states)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.value == selectedValue
                    val tintColor by animateColorAsState(
                        targetValue = if (isSelected) item.accentColor else colors.textSecondary,
                        animationSpec = SepotifyMotion.tabsSlideTween(),
                        label = "glass_tab_item_tint"
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tintColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tintColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Floating Swelling Liquid Glass Lens Overlay (active on press, hold, drag, or slide)
        if (trackSize.width > 0 && openProgress > 0.015f) {
            val openClamped = openProgress.coerceIn(0f, 1.15f)
            val lensWpx = tabWidthPx * (1f + LENS_TRAVEL_W * openClamped)
            val lensHpx = innerHeightPx * (1f + LENS_TRAVEL_H * openClamped)
            val lensCenterY = trackSize.height * 0.5f

            val lensLeftPx = (lensCenterX.value - lensWpx * 0.5f)
                .coerceIn(-paddingPx * 1.5f, trackSize.width - lensWpx + paddingPx * 1.5f)
            val lensTopPx = lensCenterY - lensHpx * 0.5f

            val lensWInt = lensWpx.roundToInt().coerceAtLeast(2)
            val lensHInt = lensHpx.roundToInt().coerceAtLeast(2)

            val agslLensEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val bucketedOpen = (openClamped.coerceIn(0f, 1f) * 20f).roundToInt() / 20f
                remember(lensWInt, lensHInt, bucketedOpen, isDark) {
                    runCatching {
                        val shader = RuntimeShader(GLASS_TAB_LENS_AGSL)
                        shader.setFloatUniform("resolution", lensWInt.toFloat(), lensHInt.toFloat())
                        shader.setFloatUniform("cornerRadius", minOf(lensWInt, lensHInt) * 0.5f)
                        shader.setFloatUniform("openAmount", bucketedOpen)
                        shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                        RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
                    }.getOrNull()
                }
            } else {
                null
            }

            val lensAlpha = (openClamped * 2.2f).coerceIn(0f, 1f)
            val lensRimBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.72f else 0.96f),
                    animatedAccentColor.copy(alpha = 0.44f),
                    Color.White.copy(alpha = if (isDark) 0.28f else 0.76f)
                )
            )

            Box(
                modifier = Modifier
                    .zIndex(2f)
                    .absoluteOffset { IntOffset(lensLeftPx.roundToInt(), lensTopPx.roundToInt()) }
                    .width(with(density) { lensWpx.toDp() })
                    .height(with(density) { lensHpx.toDp() })
                    .graphicsLayer { alpha = lensAlpha }
                    .externalGlassShadow(
                        shape = CircleShape,
                        elevation = (7f * lensAlpha).dp,
                        shadowColor = animatedAccentColor.copy(alpha = 0.22f)
                    )
                    .clip(CircleShape)
                    .border(width = 1.dp, brush = lensRimBrush, shape = CircleShape)
            ) {
                // Optical refracting lens layer sampling tabHazeState cleanly
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (agslLensEffect != null) {
                                Modifier.graphicsLayer { renderEffect = agslLensEffect }
                            } else {
                                Modifier
                            }
                        )
                        .then(
                            if (isApi31Plus) {
                                Modifier.hazeChild(
                                    state = tabHazeState,
                                    style = HazeStyle(
                                        backgroundColor = colors.background,
                                        tint = null,
                                        blurRadius = 0.dp
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    animatedAccentColor.copy(alpha = if (isDark) 0.16f else 0.13f),
                                    animatedAccentColor.copy(alpha = if (isDark) 0.10f else 0.08f)
                                )
                            )
                        )
                )

                // Top specular catchlight + touch-point glow inside traveling glass lens
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val strokeW = 1.dp.toPx()
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.65f else 0.92f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(size.width * 0.12f, strokeW),
                                end = Offset(size.width * 0.88f, strokeW),
                                strokeWidth = strokeW
                            )
                            val localTouch = touchOffsetInLens?.let {
                                Offset(
                                    x = (it.x - lensLeftPx).coerceIn(0f, size.width),
                                    y = (it.y - lensTopPx).coerceIn(0f, size.height)
                                )
                            } ?: Offset(size.width * 0.5f, size.height * 0.5f)
                            if (isPressed || isDragging) {
                                val r = (maxOf(size.width, size.height) * 0.75f).coerceAtLeast(1f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.28f * lensAlpha),
                                            Color.Transparent
                                        ),
                                        center = localTouch,
                                        radius = r
                                    ),
                                    center = localTouch,
                                    radius = r
                                )
                            }
                        }
                )
            }
        }
    }
}
