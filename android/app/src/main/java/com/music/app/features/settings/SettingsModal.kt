package com.music.app.features.settings

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.network.vpn.SpiderVpnManager
import com.music.app.core.network.vpn.SpiderVpnStatus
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

                // Option 1b: Built-in Spider Proxy (Firefox VPN)
                val vpnState by SpiderVpnManager.state.collectAsStateWithLifecycle()
                var showFirefoxLogin by remember { mutableStateOf(false) }
                var fxEmail by remember { mutableStateOf("") }
                var fxPassword by remember { mutableStateOf("") }
                var showFxPassword by remember { mutableStateOf(false) }
                var fxOtp by remember { mutableStateOf("") }

                val vpnActive = vpnState.status == SpiderVpnStatus.CONNECTED || vpnState.status == SpiderVpnStatus.CONNECTING
                val vpnTint = when (vpnState.status) {
                    SpiderVpnStatus.CONNECTED -> AccentMint
                    SpiderVpnStatus.CONNECTING -> AccentGold
                    SpiderVpnStatus.ERROR -> AccentAppleRed
                    else -> colors.actionBlue
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(optShape)
                        .background(colors.surfaceSubtle)
                        .border(1.dp, if (vpnActive) vpnTint.copy(alpha = 0.45f) else colors.borderSubtle, optShape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showFirefoxLogin = !showFirefoxLogin },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(vpnTint.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (vpnState.status == SpiderVpnStatus.CONNECTING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = vpnTint
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.VpnKey,
                                        contentDescription = "Spider Proxy",
                                        tint = vpnTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Spider Proxy (Firefox)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                val statusLine = when (vpnState.status) {
                                    SpiderVpnStatus.CONNECTED -> "Connected • ${vpnState.exitCountry.ifBlank { "VPN" }} (${vpnState.proxyAddress})"
                                    SpiderVpnStatus.CONNECTING -> "Connecting to Mozilla..."
                                    SpiderVpnStatus.NEEDS_LOGIN -> "Tap to sign in with Firefox"
                                    SpiderVpnStatus.ERROR -> vpnState.errorMessage ?: "Connection error"
                                    SpiderVpnStatus.OFF -> if (vpnState.accountEmail.isNotBlank()) "Off • ${vpnState.accountEmail}" else "Tap to sign in with Firefox"
                                }
                                Text(
                                    text = statusLine,
                                    fontSize = 11.sp,
                                    color = if (vpnState.status == SpiderVpnStatus.ERROR) AccentAppleRed else colors.textSecondary
                                )
                            }
                        }

                        SepotifyToggle(
                            checked = vpnActive,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    if (vpnState.accountEmail.isBlank() && vpnState.status == SpiderVpnStatus.NEEDS_LOGIN) {
                                        showFirefoxLogin = true
                                    } else {
                                        SpiderVpnManager.startAndConnect(autoConnect = true)
                                    }
                                } else {
                                    SpiderVpnManager.disconnect()
                                }
                            },
                            checkedTrackColor = AccentMint
                        )
                    }

                    if ((showFirefoxLogin || vpnState.status == SpiderVpnStatus.NEEDS_LOGIN || vpnState.challengeId != null) && vpnState.status != SpiderVpnStatus.CONNECTED) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (vpnState.challengeId == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceCard)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (fxEmail.isEmpty()) Text("Firefox email", fontSize = 13.sp, color = colors.textMuted)
                                    BasicTextField(
                                        value = fxEmail,
                                        onValueChange = { fxEmail = it },
                                        textStyle = TextStyle(fontFamily = UbuntuFontFamily, color = colors.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(colors.actionBlue),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceCard)
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (fxPassword.isEmpty()) Text("Password", fontSize = 13.sp, color = colors.textMuted)
                                        BasicTextField(
                                            value = fxPassword,
                                            onValueChange = { fxPassword = it },
                                            visualTransformation = if (showFxPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            textStyle = TextStyle(fontFamily = UbuntuFontFamily, color = colors.textPrimary, fontSize = 13.sp),
                                            cursorBrush = SolidColor(colors.actionBlue),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    IconButton(
                                        onClick = { showFxPassword = !showFxPassword },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showFxPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showFxPassword) "Hide password" else "Show password",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (!vpnState.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = vpnState.errorMessage!!,
                                        fontSize = 11.5.sp,
                                        color = AccentAppleRed
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(colors.accessibleBlue)
                                        .tactileClickable(pressedScale = 0.97f) {
                                            if (!vpnState.isSigningIn) {
                                                SpiderVpnManager.signIn(fxEmail, fxPassword)
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (vpnState.isSigningIn) "Signing in..." else "Sign in & Connect",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Text(
                                    text = vpnState.challengePrompt ?: "Enter verification code",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                                val captchaBitmap = remember(vpnState.captchaImageBase64) {
                                    val raw = vpnState.captchaImageBase64 ?: return@remember null
                                    runCatching {
                                        val clean = raw.substringAfter("base64,", raw)
                                        val bytes = Base64.decode(clean, Base64.DEFAULT)
                                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                    }.getOrNull()
                                }
                                if (captchaBitmap != null) {
                                    Image(
                                        bitmap = captchaBitmap,
                                        contentDescription = "Captcha",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White)
                                            .padding(6.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceCard)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (fxOtp.isEmpty()) Text(if (captchaBitmap != null) "Type captcha characters" else "Verification code", fontSize = 13.sp, color = colors.textMuted)
                                    BasicTextField(
                                        value = fxOtp,
                                        onValueChange = { fxOtp = it },
                                        textStyle = TextStyle(fontFamily = UbuntuFontFamily, color = colors.textPrimary, fontSize = 13.sp),
                                        cursorBrush = SolidColor(colors.actionBlue),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (!vpnState.errorMessage.isNullOrBlank()) {
                                    Text(
                                        text = vpnState.errorMessage!!,
                                        fontSize = 11.5.sp,
                                        color = AccentAppleRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(CircleShape)
                                            .background(colors.surfaceCard)
                                            .tactileClickable(pressedScale = 0.97f) {
                                                fxOtp = ""
                                                SpiderVpnManager.cancelSignIn()
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(2f)
                                            .clip(CircleShape)
                                            .background(colors.accessibleBlue)
                                            .tactileClickable(pressedScale = 0.97f) {
                                                if (!vpnState.isSigningIn && fxOtp.isNotBlank()) {
                                                    val code = fxOtp
                                                    fxOtp = ""
                                                    SpiderVpnManager.submitVerificationCode(code)
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (vpnState.isSigningIn) "Verifying..." else "Verify",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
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
