package com.music.app.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState

enum class NavTab(val title: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Playlists")
}

/**
 * Pixel-perfect Bottom Floating Navigation Dock with spring-based sliding active pill.
 * High-performance 120 FPS implementation matching Framer Motion's layoutId="liquid-active-pill".
 */
@Composable
fun BottomNav(
    activeTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    isPlaying: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val accent = LocalSepotifyColors.current.accentPrimary
    val strings = LocalAppStrings.current

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.height(58.dp),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.Dock,
            blurRadius = 14.dp,
            borderWidth = 1.dp,
            showTopHighlight = true
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTab.entries.forEach { tab ->
                    val isActive = activeTab == tab
                    val label = when (tab) {
                        NavTab.HOME -> strings.navHome
                        NavTab.SEARCH -> strings.navSearch
                        NavTab.LIBRARY -> strings.navLibrary
                    }
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val tabScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.65f),
                        label = "tab_scale"
                    )

                    val iconTint by animateColorAsState(
                        targetValue = if (isActive) {
                            accent
                        } else {
                            if (isDark) Color(0xFFB8B8BE) else Color(0xFF64748B)
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "iconTint"
                    )

                    val activePillModifier = if (isActive) {
                        Modifier
                            .clip(CircleShape)
                            .shadow(
                                elevation = 3.dp,
                                shape = CircleShape,
                                spotColor = Color.Black.copy(alpha = 0.25f)
                            )
                            .background(
                                brush = Brush.linearGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            accent.copy(alpha = 0.22f),
                                            accent.copy(alpha = 0.08f)
                                        )
                                    } else {
                                        listOf(
                                            accent.copy(alpha = 0.16f),
                                            accent.copy(alpha = 0.06f)
                                        )
                                    }
                                ),
                                shape = CircleShape
                            )
                            .drawBehind {
                                // Meniscus specular reflection
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    ),
                                    start = Offset(size.width * 0.15f, 1.dp.toPx()),
                                    end = Offset(size.width * 0.85f, 1.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx()
                                )
                            }
                            .border(
                                width = 1.dp,
                                color = accent.copy(alpha = 0.45f),
                                shape = CircleShape
                            )
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .defaultMinSize(minWidth = 52.dp)
                            .graphicsLayer {
                                scaleX = tabScale
                                scaleY = tabScale
                            }
                            .clip(CircleShape)
                            .then(activePillModifier)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onTabSelected(tab) }
                            )
                            .animateContentSize(
                                animationSpec = spring(
                                    stiffness = 420f,
                                    dampingRatio = 0.75f
                                )
                            )
                            .padding(
                                horizontal = if (isActive) 18.dp else 14.dp,
                                vertical = 4.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                // Icon with optional playing indicator dot
                                Box(contentAlignment = Alignment.Center) {
                                    when (tab) {
                                        NavTab.HOME -> {
                                            Icon(
                                                imageVector = Icons.Rounded.Home,
                                                contentDescription = label,
                                                tint = iconTint,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            if (isPlaying) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 2.dp, y = (-2).dp)
                                                        .shadow(
                                                            elevation = 4.dp,
                                                            shape = CircleShape,
                                                            spotColor = accent
                                                        )
                                                        .background(accent, CircleShape)
                                                )
                                            }
                                        }
                                        NavTab.SEARCH -> {
                                            Icon(
                                                imageVector = Icons.Rounded.Search,
                                                contentDescription = label,
                                                tint = iconTint,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                        NavTab.LIBRARY -> {
                                            LucideLibraryIcon(
                                                tint = iconTint,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                }

                                // Animated Label for Active Tab
                                val enterExpandFrom = if (tab == NavTab.SEARCH) Alignment.CenterHorizontally else Alignment.Start
                                val exitShrinkTowards = if (tab == NavTab.SEARCH) Alignment.CenterHorizontally else Alignment.Start

                                AnimatedVisibility(
                                    visible = isActive,
                                    enter = fadeIn(animationSpec = tween(140)) + expandHorizontally(
                                        animationSpec = spring(
                                            stiffness = 450f,
                                            dampingRatio = 0.78f
                                        ),
                                        expandFrom = enterExpandFrom
                                    ),
                                    exit = fadeOut(animationSpec = tween(100)) + shrinkHorizontally(
                                        animationSpec = spring(
                                            stiffness = 450f,
                                            dampingRatio = 0.78f
                                        ),
                                        shrinkTowards = exitShrinkTowards
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.wrapContentWidth(
                                            align = if (tab == NavTab.SEARCH) Alignment.CenterHorizontally else Alignment.Start,
                                            unbounded = true
                                        ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDark) Color.White else Color(0xFF0F172A),
                                            letterSpacing = (-0.2).sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

/**
 * Lucide Library icon composed of 3 books (2 upright, 1 leaning)
 */
@Composable
private fun LucideLibraryIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = 2.0.dp.toPx()
        val w = size.width
        val h = size.height

        // Book 1 (left vertical)
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.18f),
            end = Offset(w * 0.20f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Book 2 (middle vertical)
        drawLine(
            color = tint,
            start = Offset(w * 0.48f, h * 0.18f),
            end = Offset(w * 0.48f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        // Book 3 (right slanted book)
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.22f),
            end = Offset(w * 0.88f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
