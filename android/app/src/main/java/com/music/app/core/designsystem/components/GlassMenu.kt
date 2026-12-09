package com.music.app.core.designsystem.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Floating Liquid Glass Dropdown Menu modeled after `liquidglass.onemorethink.dev/r/menu.json`:
 * - `opening: 'grow'` spring expansion out of trigger corner with subtle overshoot + unblur settle
 * - Rounded 22.dp frosted glass surface (`blur = 10.25.dp`), Fresnel rim, and 12.dp rounded rows
 */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    hazeState: HazeState? = null,
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    alignEnd: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return

    val isDark = LocalIsDarkTheme.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val offsetX = with(density) { offset.x.toPx().roundToInt() }
    val offsetY = with(density) { offset.y.toPx().roundToInt() }

    val scaleAnim = remember { Animatable(0.72f) }
    val alphaAnim = remember { Animatable(0f) }
    val blurAnim = remember { Animatable(8f) }

    LaunchedEffect(Unit) {
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f)
            )
        }
        launch {
            alphaAnim.animateTo(1f, animationSpec = tween(160))
        }
        launch {
            blurAnim.animateTo(0f, animationSpec = tween(190))
        }
    }

    val menuShape = RoundedCornerShape(22.dp)
    val surfaceBg = if (isDark) Color(0xC218181E) else Color(0xDCFFFFFF)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.44f else 0.96f),
            Color.White.copy(alpha = if (isDark) 0.16f else 0.60f),
            Color.White.copy(alpha = if (isDark) 0.28f else 0.80f)
        )
    )

    Popup(
        alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
        offset = IntOffset(offsetX, offsetY),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .padding(4.dp)
                .widthIn(min = 186.dp, max = 248.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = alphaAnim.value
                    transformOrigin = TransformOrigin(if (alignEnd) 0.92f else 0.08f, 0f)
                }
                .then(
                    if (isApi31Plus && blurAnim.value > 0.25f) {
                        Modifier.blur(blurAnim.value.dp)
                    } else {
                        Modifier
                    }
                )
                .externalGlassShadow(
                    shape = menuShape,
                    elevation = 16.dp,
                    shadowColor = Color.Black.copy(alpha = if (isDark) 0.52f else 0.18f)
                )
                .clip(menuShape)
                .then(
                    if (hazeState != null && isApi31Plus) {
                        Modifier.hazeChild(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = Color.Transparent,
                                tint = null,
                                blurRadius = 10.25.dp
                            )
                        )
                    } else {
                        Modifier
                    }
                )
                .background(surfaceBg)
                .border(1.dp, rimBrush, menuShape)
                .padding(6.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content
            )
        }
    }
}

@Composable
fun GlassMenuItem(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    tint: Color? = null,
    isDestructive: Boolean = false,
    isSelected: Boolean = false
) {
    val colors = LocalSepotifyColors.current
    val resolvedTint = when {
        isDestructive -> AccentAppleRed
        tint != null -> tint
        isSelected -> colors.actionBlue
        else -> colors.textPrimary
    }
    val itemShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(itemShape)
            .background(
                if (isSelected) colors.actionBlue.copy(alpha = 0.12f) else Color.Transparent
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = resolvedTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = (-0.15).sp
        )
    }
}

@Composable
fun GlassMenuDivider() {
    val colors = LocalSepotifyColors.current
    HorizontalDivider(
        color = colors.borderSubtle,
        thickness = 0.75.dp,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
    )
}
