package com.music.app.features.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.SepotifyToggle
import com.music.app.core.designsystem.theme.UbuntuFontFamily

@Composable
fun SettingsModal(
    isOpen: Boolean,
    onClose: () -> Unit,
    isNationalNet: Boolean,
    onToggleNationalNet: (Boolean) -> Unit,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    currentLanguage: AppLanguage = LocalAppLanguage.current,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
        exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClose() },
            contentAlignment = Alignment.Center
        ) {
            val modalShape = RoundedCornerShape(30.dp)

            Column(
                modifier = Modifier
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.94f,
                            transformOrigin = TransformOrigin.Center,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)
                        ),
                        exit = scaleOut(
                            targetScale = 0.96f,
                            transformOrigin = TransformOrigin.Center,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                        )
                    )
                    .width(340.dp)
                    .shadow(elevation = 28.dp, shape = modalShape)
                    .clip(modalShape)
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.borderMedium, modalShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume click */ }
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        Column {
                            Text(
                                text = strings.settingsTitle,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.settingsSubtitleShort,
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle)
                            .border(1.dp, colors.borderSubtle, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Option 1: IR Net Shield
                val optShape = RoundedCornerShape(18.dp)
                val shieldBg by animateColorAsState(
                    targetValue = if (isNationalNet) AccentMint.copy(alpha = 0.14f) else colors.surfaceSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "shield_bg"
                )
                val shieldBorder by animateColorAsState(
                    targetValue = if (isNationalNet) AccentMint.copy(alpha = 0.42f) else colors.borderSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "shield_border"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(optShape)
                        .background(shieldBg)
                        .border(1.dp, shieldBorder, optShape)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isNationalNet) AccentMint.copy(alpha = 0.22f) else colors.surfaceCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = strings.irNetShield,
                                tint = if (isNationalNet) colors.accentMintText else colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.irNetShield,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.irNetShieldSubtitle,
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    SepotifyToggle(
                        checked = isNationalNet,
                        onCheckedChange = onToggleNationalNet,
                        checkedTrackColor = AccentMint
                    )
                }

                // Option 2: Language Dropdown (UI/UX Pro Max)
                LanguageSelectorRow(
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    subtitle = strings.languageSubtitleShort,
                    isCompactModal = true
                )

                // Option 3: Theme Switch
                val themeBg by animateColorAsState(
                    targetValue = if (!isDarkTheme) AccentGold.copy(alpha = 0.14f) else colors.surfaceSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "theme_bg"
                )
                val themeBorder by animateColorAsState(
                    targetValue = if (!isDarkTheme) AccentGold.copy(alpha = 0.42f) else colors.borderSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "theme_border"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(optShape)
                        .background(themeBg)
                        .border(1.dp, themeBorder, optShape)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AccentGold.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (!isDarkTheme) Icons.Default.WbSunny else Icons.Default.Nightlight,
                                contentDescription = strings.appearanceTitle,
                                tint = AccentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.appearanceTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (!isDarkTheme) strings.lightMode else strings.obsidianDark,
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    SepotifyToggle(
                        checked = !isDarkTheme,
                        onCheckedChange = { onToggleTheme(!it) },
                        checkedTrackColor = AccentGold
                    )
                }
            }
        }
    }
}
