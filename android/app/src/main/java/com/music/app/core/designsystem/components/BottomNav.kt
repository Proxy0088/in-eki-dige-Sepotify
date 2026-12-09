package com.music.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.DispersionCyan
import com.music.app.core.designsystem.theme.DispersionRose
import com.music.app.core.designsystem.theme.DispersionViolet
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

enum class NavTab(val title: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library")
}

/**
 * Apple Music iOS 26 Split Liquid Glass Navigation Dock:
 * - Main Clear Liquid Glass Tab Capsule (Home & Library) with crystal-clear refractive backdrop,
 *   gel swell + pull physics (liquidglass.onemorethink.dev/r/button.json), and sliding clear lens pill
 * - Isolated Circular Clear Liquid Glass Search Button beside the dock (iOS 26 .search tab role)
 * - Reacts with subtle recoil when the gooey mini player separates from or merges into the dock
 */
@Composable
fun BottomNav(
    activeTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isPlaying: Boolean = false,
    recoilOffsetPx: Float = 0f
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalSepotifyColors.current
    val accent = colors.accentPrimary
    val strings = LocalAppStrings.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val primaryTabs = remember { listOf(NavTab.HOME, NavTab.LIBRARY) }
    val activePrimaryIdx = primaryTabs.indexOf(activeTab)
    val isSearchActive = activeTab == NavTab.SEARCH

    // Interactive gel swell & pull for the main navbar capsule (button.json physics)
    var dockPressed by remember { mutableStateOf(false) }
    var dockPressOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var dockPullTargetX by remember { mutableStateOf(0f) }
    var dockPullTargetY by remember { mutableStateOf(0f) }
    val maxPullPx = with(density) { 5.dp.toPx() }

    val dockScale by animateFloatAsState(
        targetValue = if (dockPressed) 1.032f else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 260f),
        label = "dock_swell"
    )
    val dockPullX by animateFloatAsState(
        targetValue = dockPullTargetX,
        animationSpec = if (dockPressed) spring(0.92f, 480f) else spring(0.56f, 260f),
        label = "dock_pull_x"
    )
    val dockPullY by animateFloatAsState(
        targetValue = dockPullTargetY,
        animationSpec = if (dockPressed) spring(0.92f, 480f) else spring(0.56f, 260f),
        label = "dock_pull_y"
    )
    val dockLight by animateFloatAsState(
        targetValue = if (dockPressed) 1f else 0f,
        animationSpec = if (dockPressed) spring(0.85f, 620f) else spring(0.92f, 180f),
        label = "dock_press_light"
    )

    // Sliding selection lens inside the main dock (0 = Home, 1 = Library)
    val pillIndex by animateFloatAsState(
        targetValue = if (activePrimaryIdx >= 0) activePrimaryIdx.toFloat() else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 240f),
        label = "dock_pill_index"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (activePrimaryIdx >= 0) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "dock_pill_alpha"
    )

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 18.dp, start = 22.dp, end = 22.dp)
            .graphicsLayer {
                translationY = recoilOffsetPx
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ── 1. Main Clear Liquid Glass Tab Capsule (Home | Library) ──
        LiquidGlassSurface(
            modifier = Modifier
                .width(222.dp)
                .height(60.dp)
                .graphicsLayer {
                    translationX = dockPullX
                    translationY = dockPullY
                    scaleX = dockScale
                    scaleY = dockScale
                },
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.ClearGlass,
            blurRadius = 14.dp,
            borderWidth = 1.15.dp,
            showTopHighlight = true,
            showChromaticRefraction = true,
            pressLightOrigin = dockPressOrigin,
            pressLightStrength = dockLight
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .pointerInput(activeTab) {
                        val slop = with(density) { 24.dp.toPx() }
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            dockPressed = true
                            dockPressOrigin = down.position
                            val startPos = down.position
                            var releasedInside = false
                            var releaseX = down.position.x

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    releasedInside =
                                        change.position.x >= -slop &&
                                            change.position.x <= size.width + slop &&
                                            change.position.y >= -slop &&
                                            change.position.y <= size.height + slop &&
                                            !change.isConsumed
                                    releaseX = change.position.x
                                    if (releasedInside) change.consume()
                                    break
                                }
                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                dockPullTargetX = navRubberBand(dx, maxPullPx)
                                dockPullTargetY = navRubberBand(dy, maxPullPx)
                            }

                            dockPressed = false
                            dockPullTargetX = 0f
                            dockPullTargetY = 0f
                            if (releasedInside) {
                                val chosenIdx = if (releaseX < size.width / 2f) 0 else 1
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(primaryTabs[chosenIdx])
                            }
                        }
                    }
            ) {
                val slotWidthDp = maxWidth / 2
                val slotWidthPx = with(density) { slotWidthDp.toPx() }

                // Sliding clear glass inner selection pill
                if (pillAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((pillIndex * slotWidthPx).roundToInt(), 0) }
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = pillAlpha }
                            .clip(CircleShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            Color.White.copy(alpha = 0.20f),
                                            Color.White.copy(alpha = 0.09f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.80f),
                                            Color.White.copy(alpha = 0.56f)
                                        )
                                    }
                                ),
                                shape = CircleShape
                            )
                            .drawWithContent {
                                drawContent()
                                val outline = CircleShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    brush = Brush.sweepGradient(
                                        0.0f to DispersionCyan.copy(alpha = 0.30f),
                                        0.35f to DispersionRose.copy(alpha = 0.26f),
                                        0.72f to DispersionViolet.copy(alpha = 0.28f),
                                        1.0f to DispersionCyan.copy(alpha = 0.30f)
                                    ),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                            }
                            .border(
                                width = 0.8.dp,
                                color = Color.White.copy(alpha = if (isDark) 0.30f else 0.72f),
                                shape = CircleShape
                            )
                    )
                }

                // Tab icons + Apple Music compact stacked labels
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryTabs.forEach { tab ->
                        val isActive = activeTab == tab
                        val label = when (tab) {
                            NavTab.HOME -> strings.navHome
                            NavTab.LIBRARY -> strings.navLibrary
                            NavTab.SEARCH -> strings.navSearch
                        }
                        val tint by animateColorAsState(
                            targetValue = if (isActive) {
                                accent
                            } else {
                                if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF3A3A3C)
                            },
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                            label = "nav_tab_tint"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (tab) {
                                    NavTab.HOME -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = label,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (isPlaying) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 3.dp, y = (-1).dp)
                                                    .background(accent, CircleShape)
                                            )
                                        }
                                    }
                                    NavTab.LIBRARY -> {
                                        AppleMusicLibraryIcon(
                                            tint = tint,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    NavTab.SEARCH -> Unit
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                letterSpacing = (-0.1).sp
                            )
                        }
                    }
                }
            }
        }

        // ── 2. Isolated Floating Clear Liquid Glass Search Button (iOS 26 .search button) ──
        val searchIconTint by animateColorAsState(
            targetValue = if (isSearchActive) {
                accent
            } else {
                if (isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF1C1C1E)
            },
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
            label = "search_btn_tint"
        )

        LiquidGlassButton(
            onClick = { onTabSelected(NavTab.SEARCH) },
            size = 60.dp,
            shape = CircleShape,
            hazeState = hazeState,
            variant = LiquidGlassVariant.ClearGlass,
            pullEnabled = true,
            contentDescription = strings.navSearch
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .then(
                        if (isSearchActive) {
                            Modifier
                                .clip(CircleShape)
                                .background(
                                    accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    CircleShape
                                )
                                .border(
                                    0.9.dp,
                                    accent.copy(alpha = 0.45f),
                                    CircleShape
                                )
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.navSearch,
                    tint = searchIconTint,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}

private fun navRubberBand(distance: Float, maxReach: Float): Float {
    if (maxReach <= 0f) return 0f
    val absD = abs(distance)
    val resisted = (absD * 0.55f * maxReach) / (absD * 0.55f + maxReach)
    return sign(distance) * resisted
}

/**
 * Clean Apple Music Library stack icon (3 upright/slanted collection spines)
 */
@Composable
private fun AppleMusicLibraryIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.0.dp.toPx()
        val w = size.width
        val h = size.height

        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.16f),
            end = Offset(w * 0.20f, h * 0.84f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.48f, h * 0.16f),
            end = Offset(w * 0.48f, h * 0.84f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.20f),
            end = Offset(w * 0.88f, h * 0.84f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
