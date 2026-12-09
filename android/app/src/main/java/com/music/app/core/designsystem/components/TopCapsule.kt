package com.music.app.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import dev.chrisbanes.haze.HazeState

/**
 * Apple Music iOS 26 Top Header:
 * - Sits directly over the top progressive blur (no heavy dark floating bar)
 * - Bold Apple Music large navigation title on start
 * - Crystal-clear Liquid Glass circular Profile button (with swell + pull + refraction) on end
 */
@Composable
fun TopCapsule(
    title: String,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onProfileClick: () -> Unit = {}
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 8.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.ifEmpty { strings.defaultTopTitle },
                fontFamily = UbuntuFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = colors.textPrimary,
                letterSpacing = (-0.8).sp
            )

            // Clear Liquid Glass Profile Button (liquidglass.onemorethink.dev/r/button.json)
            LiquidGlassButton(
                onClick = onProfileClick,
                size = 42.dp,
                shape = CircleShape,
                hazeState = hazeState,
                variant = LiquidGlassVariant.ClearGlass,
                pullEnabled = true,
                contentDescription = strings.profileAndSettingsDesc
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = strings.profileAndSettingsDesc,
                    tint = colors.accentPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
