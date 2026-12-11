package com.music.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState

enum class NavTab(val title: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library")
}

/**
 * Apple Music iOS 26 Split Liquid Glass Navigation Dock powered by `liquidglass.onemorethink.dev/r/button.json`:
 * - Left: Floating frosted glass capsule housing Home & Library with gel swell (`1.07f`), pull & internal press glow
 * - Right: Detached circular Search Liquid Glass button with full gel swell (`1.08f`), pull & touch-point radial light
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
    val colors = LocalSepotifyColors.current
    val accent = colors.accentPrimary
    val strings = LocalAppStrings.current

    val primaryTabs = listOf(NavTab.HOME, NavTab.LIBRARY)
    val isSearchActive = activeTab == NavTab.SEARCH

    val dockPressState = rememberLiquidGlassPressState()
    val dockGlowAlpha = rememberLiquidGlassGlowAlpha(dockPressState.isPressed)

    val searchPressState = rememberLiquidGlassPressState()
    val searchGlowAlpha = rememberLiquidGlassGlowAlpha(searchPressState.isPressed)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Liquid Glass Primary Tab Capsule (exact Replay button Liquid Glass optics & physics)
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(60.dp)
                .liquidGlassButtonEffect(dockPressState, pressSwellScale = 1.07f, maxPullDp = 4.dp),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.Dock,
            blurRadius = 10.dp,
            borderWidth = 1.dp,
            customBaseColor = if (isDark) Color(0x660E0E12) else Color(0x99FFFFFF),
            showTopHighlight = true,
            pressGlowAlpha = dockGlowAlpha,
            pressGlowCenter = dockPressState.pressOffset
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                primaryTabs.forEach { tab ->
                    val isActive = activeTab == tab
                    val label = when (tab) {
                        NavTab.HOME -> strings.navHome
                        NavTab.LIBRARY -> strings.navLibrary
                        NavTab.SEARCH -> strings.navSearch
                    }
                    val interactionSource = remember { MutableInteractionSource() }
                    val tabGlassState = rememberLiquidGlassPressState()
                    val tabGlowAlpha = rememberLiquidGlassGlowAlpha(tabGlassState.isPressed)

                    val contentTint by animateColorAsState(
                        targetValue = if (isActive) {
                            accent
                        } else {
                            if (isDark) Color(0xFFE5E5EA) else Color(0xFF1C1C1E)
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "tab_tint_${tab.name}"
                    )

                    val activePillShape = RoundedCornerShape(26.dp)
                    val activePillBg = if (isActive) {
                        Modifier
                            .clip(activePillShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            Color.White.copy(alpha = 0.18f),
                                            Color.White.copy(alpha = 0.08f)
                                        )
                                    } else {
                                        listOf(
                                            Color.White.copy(alpha = 0.72f),
                                            Color(0xFFF5F5F7).copy(alpha = 0.50f)
                                        )
                                    }
                                ),
                                shape = activePillShape
                            )
                            .border(
                                width = 0.85.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFFD2D2D7).copy(alpha = 0.90f),
                                shape = activePillShape
                            )
                    } else {
                        Modifier.clip(activePillShape)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .liquidGlassButtonEffect(tabGlassState, pressSwellScale = 1.07f, maxPullDp = 4.dp)
                            .then(activePillBg)
                            .drawWithContent {
                                drawContent()
                                if (tabGlowAlpha > 0.005f) {
                                    val c = tabGlassState.pressOffset ?: Offset(size.width / 2f, size.height / 2f)
                                    val r = (maxOf(size.width, size.height) * 0.9f).coerceAtLeast(1f)
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.34f * tabGlowAlpha),
                                                Color.Transparent
                                            ),
                                            center = c,
                                            radius = r
                                        ),
                                        center = c,
                                        radius = r
                                    )
                                }
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = { onTabSelected(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (tab) {
                                    NavTab.HOME -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Home,
                                            contentDescription = label,
                                            tint = contentTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (isPlaying) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 3.dp, y = (-1).dp)
                                                    .shadow(
                                                        elevation = 3.dp,
                                                        shape = CircleShape,
                                                        spotColor = accent
                                                    )
                                                    .background(accent, CircleShape)
                                            )
                                        }
                                    }
                                    NavTab.LIBRARY -> {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryMusic,
                                            contentDescription = label,
                                            tint = contentTint,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    NavTab.SEARCH -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = label,
                                            tint = contentTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentTint,
                                letterSpacing = (-0.1).sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Right: Detached Circular Liquid Glass Search Button (exact GlassButton physics & glow)
        val searchInteraction = remember { MutableInteractionSource() }
        val searchIconTint by animateColorAsState(
            targetValue = if (isSearchActive) accent else if (isDark) Color.White else Color(0xFF1C1C1E),
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "search_icon_tint"
        )

        LiquidGlassSurface(
            modifier = Modifier
                .size(60.dp)
                .liquidGlassButtonEffect(searchPressState, pressSwellScale = 1.07f, maxPullDp = 4.dp)
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null,
                    onClick = { onTabSelected(NavTab.SEARCH) }
                ),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.Dock,
            blurRadius = 10.dp,
            borderWidth = if (isSearchActive) 1.5.dp else 1.dp,
            customBaseColor = when {
                isSearchActive && isDark -> Color(0x52FA243C)
                isSearchActive -> Color(0x22FA243C)
                isDark -> Color(0x660E0E12)
                else -> Color(0x99FFFFFF)
            },
            showTopHighlight = true,
            pressGlowAlpha = searchGlowAlpha,
            pressGlowCenter = searchPressState.pressOffset
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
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

@Suppress("unused")
@Composable
private fun LucideLibraryIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.0.dp.toPx()
        val w = size.width
        val h = size.height

        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.18f),
            end = Offset(w * 0.20f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.48f, h * 0.18f),
            end = Offset(w * 0.48f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.22f),
            end = Offset(w * 0.88f, h * 0.82f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
