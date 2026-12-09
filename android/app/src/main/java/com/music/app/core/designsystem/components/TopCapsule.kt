package com.music.app.core.designsystem.components

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Apple Music iOS 26 editorial large header with progressive top blur fade,
 * optional Replay stats trigger pill, and circular monogram avatar button.
 */
@Composable
fun TopCapsule(
    title: String,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onProfileClick: () -> Unit = {},
    onReplayClick: (() -> Unit)? = null
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val headerBlurModifier = if (hazeState != null && isApi31Plus) {
        Modifier.hazeChild(state = hazeState) {
            style = HazeStyle(
                backgroundColor = colors.background,
                tint = HazeTint(colors.background.copy(alpha = 0.78f)),
                blurRadius = 18.dp
            )
            progressive = HazeProgressive.verticalGradient(
                startIntensity = 1f,
                endIntensity = 0f
            )
        }
    } else {
        Modifier.background(
            Brush.verticalGradient(
                0f to colors.background.copy(alpha = 0.96f),
                0.72f to colors.background.copy(alpha = 0.85f),
                1f to Color.Transparent
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(headerBlurModifier)
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 14.dp, start = 20.dp, end = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.ifEmpty { strings.defaultTopTitle },
                fontFamily = UbuntuFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                color = colors.textPrimary,
                letterSpacing = (-0.4).sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onReplayClick != null) {
                    val replayInteraction = remember { MutableInteractionSource() }
                    val replayGlassState = rememberLiquidGlassPressState()
                    val replayGlowAlpha = rememberLiquidGlassGlowAlpha(replayGlassState.isPressed)

                    LiquidGlassSurface(
                        modifier = Modifier
                            .liquidGlassButtonEffect(replayGlassState, pressSwellScale = 1.07f, maxPullDp = 4.dp)
                            .clickable(
                                interactionSource = replayInteraction,
                                indication = null,
                                onClick = onReplayClick
                            ),
                        hazeState = hazeState,
                        shape = CircleShape,
                        variant = LiquidGlassVariant.Button,
                        blurRadius = 2.5.dp,
                        borderWidth = 1.dp,
                        showTopHighlight = true,
                        pressGlowAlpha = replayGlowAlpha,
                        pressGlowCenter = replayGlassState.pressOffset
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.replayTitle,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.replayPill,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Apple Music style circular monogram avatar button ("SP") with LiquidGlass press physics
                val profileInteraction = remember { MutableInteractionSource() }
                val profileGlassState = rememberLiquidGlassPressState()

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .liquidGlassButtonEffect(profileGlassState, pressSwellScale = 1.08f, maxPullDp = 4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF8E9BB8),
                                    Color(0xFF6B7AA1)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(
                            interactionSource = profileInteraction,
                            indication = null,
                            onClick = onProfileClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SP",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        letterSpacing = 0.3.sp
                    )
                }
            }
        }
    }
}
