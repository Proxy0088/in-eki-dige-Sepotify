package com.music.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import dev.chrisbanes.haze.HazeState

/**
 * Stitch Apple Music iOS 26 Floating Liquid Glass Top Capsule Header:
 * - Full-pill translucent optical glass capsule floating at top
 * - Left: Apple Music Red indicator dot + bold page title (tap for profile/settings)
 * - Right: optional Replay shortcut, FA/EN language pill, and Light/Dark theme icon button
 */
@Composable
fun TopCapsule(
    title: String,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onProfileClick: () -> Unit = {},
    onReplayClick: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val currentLang = LocalAppLanguage.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            hazeState = hazeState,
            shape = CircleShape,
            variant = LiquidGlassVariant.Dock,
            blurRadius = 10.dp,
            borderWidth = 1.dp,
            showTopHighlight = true,
            customBaseColor = if (isDark) Color(0x660E0E12) else Color(0x99FFFFFF)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onProfileClick
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AccentAppleRed)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title.ifEmpty { strings.defaultTopTitle },
                        fontFamily = UbuntuFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = colors.textPrimary,
                        letterSpacing = (-0.25).sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onReplayClick != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactileClickable(pressedScale = 0.92f) { onReplayClick() }
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle.copy(alpha = if (isDark) 0.72f else 0.80f))
                                .border(0.75.dp, colors.borderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.replayTitle,
                                tint = AccentAppleRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (onToggleLanguage != null) {
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .tactileClickable(pressedScale = 0.92f) { onToggleLanguage() }
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle.copy(alpha = if (isDark) 0.72f else 0.80f))
                                .border(0.75.dp, colors.borderSubtle, CircleShape)
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (currentLang == AppLanguage.FA) "EN" else "FA",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                    }

                    if (onToggleTheme != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .tactileClickable(pressedScale = 0.92f) { onToggleTheme() }
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle.copy(alpha = if (isDark) 0.72f else 0.80f))
                                .border(0.75.dp, colors.borderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Theme",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
