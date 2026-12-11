package com.music.app.features.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.music.app.core.designsystem.components.liquidGlassButtonEffect
import com.music.app.core.designsystem.components.rememberLiquidGlassGlowAlpha
import com.music.app.core.designsystem.components.rememberLiquidGlassPressState
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.model.Track
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.StateFlow

/**
 * Apple Music iOS 26 Floating Liquid Glass Mini-Player Pill:
 * - Compact floating frosted capsule directly above BottomNav
 * - Compact rounded square artwork thumbnail + single-line Title & Artist
 * - Crisp unboxed Play/Pause & FastForward controls matching iOS 26 mini-player
 */
@Composable
fun WhenPlayingWidget(
    currentTrack: Track?,
    isPlaying: Boolean,
    progressFlow: StateFlow<Float>,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (currentTrack == null) return

    val interactionSource = remember { MutableInteractionSource() }
    val pillGlassState = rememberLiquidGlassPressState()
    val pillGlowAlpha = rememberLiquidGlassGlowAlpha(pillGlassState.isPressed)

    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()
    val playScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.84f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.65f),
        label = "playScale"
    )

    val nextInteraction = remember { MutableInteractionSource() }
    val isNextPressed by nextInteraction.collectIsPressedAsState()
    val nextScale by animateFloatAsState(
        targetValue = if (isNextPressed) 0.84f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.65f),
        label = "nextScale"
    )

    val themeColors = LocalSepotifyColors.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .liquidGlassButtonEffect(pillGlassState, pressSwellScale = 1.07f, maxPullDp = 4.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onOpenPlayer
                ),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.Dock,
            blurRadius = 10.dp,
            borderWidth = 1.dp,
            customBaseColor = if (LocalIsDarkTheme.current) Color(0x660E0E12) else Color(0x99FFFFFF),
            showTopHighlight = true,
            pressGlowAlpha = pillGlowAlpha,
            pressGlowCenter = pillGlassState.pressOffset
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 9.dp, end = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Artwork (Stitch Apple Music Pill)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(currentTrack.gradientColors)
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    var hasImage by remember(currentTrack.id) { mutableStateOf(false) }

                    if (!currentTrack.coverUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = currentTrack.coverUrl,
                            contentDescription = currentTrack.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            onSuccess = { hasImage = true },
                            onError = { hasImage = false }
                        )
                    }

                    if (isPlaying) {
                        AnimatedEqualizerBars(
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                // Title & Artist
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 11.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = currentTrack.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = currentTrack.artist,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Tactile Apple Music iOS 26 Play & FastForward controls with Liquid Glass gel swell
                val playGlassState = rememberLiquidGlassPressState()
                val nextGlassState = rememberLiquidGlassPressState()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlassButtonEffect(playGlassState, pressSwellScale = 1.12f, maxPullDp = 3.dp)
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
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .liquidGlassButtonEffect(nextGlassState, pressSwellScale = 1.12f, maxPullDp = 3.dp)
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
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Hairline Progress Indicator along bottom edge
            MiniProgressBar(
                progressFlow = progressFlow,
                accentColor = themeColors.accentPrimary,
                isDark = themeColors.isDark,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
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
            .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = progress.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(if (isRtl) 1f else 0f, 0.5f)
                }
                .background(Brush.horizontalGradient(listOf(accentColor, GradientMagenta)))
        )
    }
}
