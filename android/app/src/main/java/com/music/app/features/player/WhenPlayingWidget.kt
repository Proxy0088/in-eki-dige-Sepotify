package com.music.app.features.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.music.app.core.designsystem.components.AnimatedEqualizerBars
import com.music.app.core.designsystem.components.LiquidGlassSurface
import com.music.app.core.designsystem.components.LiquidGlassVariant
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.DispersionCyan
import com.music.app.core.designsystem.theme.DispersionRose
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.model.Track
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.sqrt

// Exact GOOEY spring tuning from liquidglass.onemorethink.dev/r/select.json (engine.ts & glass-popup.tsx)
private const val GOOEY_WEIGHT = 6f
private const val GOOEY_OPEN_SPEED = 11f
private const val GOOEY_OPEN_DAMPING = 1.0f
private const val GOOEY_CLOSE_SPEED = 26f
private const val GOOEY_CLOSE_DAMPING = 0.7f
private const val GOOEY_DETACH_AT = 0.10f
private const val GOOEY_SNAP_SPEED = 5.6f
private const val GOOEY_KICK = 6f / GOOEY_WEIGHT
private const val GOOEY_RECOIL_SPEED = 4f
private const val GOOEY_RECOIL_DAMPING = 0.999f

private class Spring1D(var x: Float = 0f, var v: Float = 0f)

private fun stepSpring1D(s: Spring1D, target: Float, omega: Float, zeta: Float, dt: Float): Boolean {
    val subSteps = 2
    val h = (dt / subSteps).coerceAtMost(0.016f)
    repeat(subSteps) {
        val acc = omega * omega * (target - s.x) - 2f * zeta * omega * s.v
        s.v += acc * h
        s.x += s.v * h
    }
    return abs(target - s.x) > 0.0005f || abs(s.v) > 0.002f
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Gooey Liquid Glass Rise-Up Container for the Mini Player, implementing ONLY the opening/closing
 * animation from liquidglass.onemorethink.dev/r/select.json (GlassPopup GOOEY physics):
 * - Swells upward out of the BottomNav dock as one liquid glass body
 * - Forms a stretching clear-glass neck between dock and mini player that thins and snaps at detachAt
 * - Fires the snap recoil jolt into BOTH the rising mini player and the BottomNav (via onNavbarRecoilPx)
 * - Plays the exact same motion in reverse when hiding
 */
@Composable
fun GooeyMiniPlayerHost(
    visible: Boolean,
    currentTrack: Track?,
    isPlaying: Boolean,
    progressFlow: StateFlow<Float>,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit = {},
    onOpenPlayer: () -> Unit,
    onNavbarRecoilPx: (Float) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    val travelDistancePx = with(density) { 78.dp.toPx() }
    val recoilScalePx = with(density) { 14.dp.toPx() }

    val openSpring = remember { Spring1D(0f, 0f) }
    val bridgeSpring = remember { Spring1D(0f, 0f) }
    val recoilSpring = remember { Spring1D(0f, 0f) }

    var openVal by remember { mutableFloatStateOf(0f) }
    var bridgeVal by remember { mutableFloatStateOf(0f) }
    var recoilVal by remember { mutableFloatStateOf(0f) }

    val shouldBeOpen = visible && currentTrack != null

    LaunchedEffect(shouldBeOpen) {
        var pushed = false
        var snapped = false
        var wasJoined = bridgeSpring.x > 0.25f
        var lastNanos = 0L
        val goal = if (shouldBeOpen) 1f else 0f

        while (true) {
            var keepRunning = true
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)

                    val m1 = stepSpring1D(
                        openSpring,
                        goal,
                        if (shouldBeOpen) GOOEY_OPEN_SPEED else GOOEY_CLOSE_SPEED,
                        if (shouldBeOpen) GOOEY_OPEN_DAMPING else GOOEY_CLOSE_DAMPING,
                        dt
                    )

                    val live = openSpring.x > 0.005f
                    val attached = live && (if (shouldBeOpen) openSpring.x < GOOEY_DETACH_AT else openSpring.x < 0.45f)
                    val bridgeOmega = when {
                        attached -> 18f
                        snapped -> 12f
                        else -> GOOEY_SNAP_SPEED
                    }
                    val m2 = stepSpring1D(
                        bridgeSpring,
                        if (attached) 1f else 0f,
                        bridgeOmega,
                        1f,
                        dt
                    )

                    val joined = bridgeSpring.x > 0.22f
                    // Initial emergence push jolt
                    if (shouldBeOpen && !pushed && openSpring.x > 0.02f) {
                        pushed = true
                        recoilSpring.v += GOOEY_KICK * 0.5f
                    }
                    if (!shouldBeOpen) {
                        pushed = false
                        snapped = false
                    }
                    // Neck snap jolt when the mini player detaches from the bottom navbar
                    if (wasJoined && !joined && shouldBeOpen && !snapped) {
                        snapped = true
                        recoilSpring.v += GOOEY_KICK
                    }
                    // Re-merge bump jolt when closing back into the navbar
                    if (!wasJoined && joined && !shouldBeOpen) {
                        recoilSpring.v += GOOEY_KICK * 0.5f
                    }
                    wasJoined = joined

                    var m3 = stepSpring1D(
                        recoilSpring,
                        0f,
                        GOOEY_RECOIL_SPEED / sqrt(GOOEY_WEIGHT),
                        GOOEY_RECOIL_DAMPING,
                        dt
                    )
                    if (m3 && abs(recoilSpring.x) < 0.004f && abs(recoilSpring.v) < 0.015f) {
                        recoilSpring.x = 0f
                        recoilSpring.v = 0f
                        m3 = false
                    }

                    openVal = openSpring.x
                    bridgeVal = bridgeSpring.x.coerceIn(0f, 1f)
                    recoilVal = recoilSpring.x

                    // Pass subtle counter-recoil to the BottomNav below
                    onNavbarRecoilPx(recoilVal * recoilScalePx * 0.35f)

                    if (!m1 && !m2 && !m3) {
                        openSpring.x = goal
                        openSpring.v = 0f
                        openVal = goal
                        bridgeVal = 0f
                        recoilVal = 0f
                        onNavbarRecoilPx(0f)
                        keepRunning = false
                    }
                }
                lastNanos = now
            }
            if (!keepRunning) break
        }
    }

    if (currentTrack == null || openVal <= 0.004f) return

    val clampedOpen = openVal.coerceIn(0f, 1.08f)
    val widgetAlpha = smoothstep(0.01f, 0.28f, clampedOpen)
    val scaleXVal = 0.72f + 0.28f * clampedOpen + recoilVal * 0.028f
    val scaleYVal = 0.52f + 0.48f * clampedOpen - recoilVal * 0.042f
    val translateYVal = (1f - clampedOpen) * travelDistancePx - recoilVal * recoilScalePx

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Liquid Glass Neck Bridge stretching between BottomNav and rising Mini Player before snap
        val neckStrength = bridgeVal * smoothstep(0.02f, 0.14f, clampedOpen)
        if (neckStrength > 0.01f) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .graphicsLayer {
                        translationY = 26.dp.toPx() + translateYVal * 0.35f
                    }
            ) {
                val cx = size.width * 0.42f
                val topW = (size.width * 0.34f * neckStrength).coerceAtLeast(8.dp.toPx())
                val waistW = (topW * (0.32f + 0.35f * neckStrength))
                val h = size.height

                val neckPath = Path().apply {
                    moveTo(cx - topW, 0f)
                    cubicTo(
                        cx - waistW, h * 0.42f,
                        cx - waistW, h * 0.58f,
                        cx - topW * 0.85f, h
                    )
                    lineTo(cx + topW * 0.85f, h)
                    cubicTo(
                        cx + waistW, h * 0.58f,
                        cx + waistW, h * 0.42f,
                        cx + topW, 0f
                    )
                    close()
                }

                drawPath(
                    path = neckPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (isDark) 0.14f else 0.36f) * neckStrength),
                            Color.White.copy(alpha = (if (isDark) 0.07f else 0.22f) * neckStrength),
                            Color.White.copy(alpha = (if (isDark) 0.12f else 0.30f) * neckStrength)
                        )
                    )
                )
                drawPath(
                    path = neckPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            DispersionCyan.copy(alpha = 0.32f * neckStrength),
                            Color.White.copy(alpha = 0.45f * neckStrength),
                            DispersionRose.copy(alpha = 0.30f * neckStrength)
                        )
                    ),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // The Apple Music Clear Liquid Glass Mini Player itself
        Box(
            modifier = Modifier.graphicsLayer {
                alpha = widgetAlpha
                scaleX = scaleXVal
                scaleY = scaleYVal
                translationY = translateYVal
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
        ) {
            WhenPlayingWidget(
                currentTrack = currentTrack,
                isPlaying = isPlaying,
                progressFlow = progressFlow,
                onTogglePlay = onTogglePlay,
                onNextTrack = onNextTrack,
                onPreviousTrack = onPreviousTrack,
                onOpenPlayer = onOpenPlayer,
                hazeState = hazeState
            )
        }
    }
}

/**
 * Apple Music iOS 26 Clear Liquid Glass Mini Player Widget:
 * - Floating crystal-clear refractive capsule docked directly above BottomNav
 * - Swipe left/right to skip track (Apple Music iOS 26 gesture)
 * - Rounded square artwork + crisp title/artist + Play/Pause & Fast-Forward controls
 */
@Composable
fun WhenPlayingWidget(
    currentTrack: Track?,
    isPlaying: Boolean,
    progressFlow: StateFlow<Float>,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit = {},
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (currentTrack == null) return

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val widgetScale by animateFloatAsState(
        targetValue = if (isPressed) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "whenPlayingScale"
    )

    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.60f),
        label = "playScale"
    )

    val nextInteraction = remember { MutableInteractionSource() }
    val isNextPressed by nextInteraction.collectIsPressedAsState()
    val nextScale by animateFloatAsState(
        targetValue = if (isNextPressed) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.60f),
        label = "nextScale"
    )

    var swipeAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .graphicsLayer {
                    scaleX = widgetScale
                    scaleY = widgetScale
                }
                .pointerInput(currentTrack.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { swipeAccum = 0f },
                        onDragEnd = {
                            if (swipeAccum < -75f) {
                                onNextTrack()
                            } else if (swipeAccum > 75f) {
                                onPreviousTrack()
                            }
                            swipeAccum = 0f
                        },
                        onDragCancel = { swipeAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            swipeAccum += dragAmount
                        }
                    )
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpenPlayer
                ),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.ClearGlass,
            blurRadius = 14.dp,
            borderWidth = 1.15.dp,
            showTopHighlight = true,
            showChromaticRefraction = true
        ) {
            val themeColors = LocalSepotifyColors.current

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rounded-square album artwork (Apple Music signature)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(currentTrack.gradientColors))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (!currentTrack.coverUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = currentTrack.coverUrl,
                            contentDescription = currentTrack.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (isPlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.30f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedEqualizerBars()
                        }
                    }
                }

                // Track Title & Artist
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentTrack.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = currentTrack.artist,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Apple Music clean inline Play/Pause + Fast Forward controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .graphicsLayer {
                                scaleX = playScale
                                scaleY = playScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                                onClick = onTogglePlay
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) LocalAppStrings.current.pause else LocalAppStrings.current.play,
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = nextScale
                                scaleY = nextScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = nextInteraction,
                                indication = null,
                                onClick = onNextTrack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = LocalAppStrings.current.nextTrack,
                            tint = themeColors.textPrimary.copy(alpha = 0.88f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // Ultra-thin bottom progress indicator
            MiniProgressBar(
                progressFlow = progressFlow,
                accentColor = themeColors.accentPrimary,
                isDark = themeColors.isDark,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(2.dp)
            )
        }
    }
}

@Composable
private fun MiniProgressBar(
    progressFlow: StateFlow<Float>,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val progress by progressFlow.collectAsStateWithLifecycle()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(1.dp))
            .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = progress.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(if (isRtl) 1f else 0f, 0.5f)
                }
                .background(accentColor)
        )
    }
}
