package com.music.app.core.designsystem.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Compact Liquid Glass Dropdown Menu modeled after `liquidglass.onemorethink.dev/r/menu.json`:
 * - Optical AGSL lens refraction + chromatic dispersion + Fresnel specular rim
 * - Animated spring open AND smooth animated close (keeps Popup mounted until exit finishes)
 * - Compact sizing (~152..196.dp wide, 36.dp rows)
 */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    hazeState: HazeState? = null,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    alignEnd: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    // transitions.dev 05-menu-dropdown.md tokens:
    // open: 250ms cubic-bezier(0.22, 1, 0.36, 1), scale 0.97 -> 1
    // close: 150ms cubic-bezier(0.22, 1, 0.36, 1), scale 1 -> 0.99
    var isMounted by remember { mutableStateOf(expanded) }
    val scaleAnim = remember { Animatable(0.97f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(expanded) {
        val dropdownEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        if (expanded) {
            isMounted = true
            scaleAnim.snapTo(0.97f)
            alphaAnim.snapTo(0f)
            coroutineScope {
                launch {
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 250, easing = dropdownEase)
                    )
                }
                launch {
                    alphaAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 250, easing = dropdownEase)
                    )
                }
            }
        } else if (isMounted) {
            coroutineScope {
                launch {
                    scaleAnim.animateTo(
                        targetValue = 0.99f,
                        animationSpec = tween(durationMillis = 150, easing = dropdownEase)
                    )
                }
                launch {
                    alphaAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 150, easing = dropdownEase)
                    )
                }
            }
            isMounted = false
        }
    }

    if (!isMounted) return

    val isDark = LocalIsDarkTheme.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val offsetX = with(density) { offset.x.toPx().roundToInt() }
    val offsetY = with(density) { offset.y.toPx().roundToInt() }
    val cornerPx = with(density) { 18.dp.toPx() }

    val menuShape = RoundedCornerShape(18.dp)
    val surfaceBg = if (isDark) Color(0x8814141A) else Color(0xB8FFFFFF)
    val rimBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.56f),
                Color(0x4098D4FF),
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.36f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color(0xFFD5E6FA),
                Color.White.copy(alpha = 0.55f),
                Color(0xFFC8DCF4)
            )
        )
    }

    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val agslRenderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        boxSize.width > 0 &&
        boxSize.height > 0
    ) {
        remember(boxSize, isDark, cornerPx) {
            runCatching {
                val shader = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL)
                shader.setFloatUniform("resolution", boxSize.width.toFloat(), boxSize.height.toFloat())
                shader.setFloatUniform("cornerRadius", cornerPx)
                shader.setFloatUniform("isDark", if (isDark) 1f else 0f)
                RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }.getOrNull()
        }
    } else {
        null
    }

    Popup(
        alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
        offset = IntOffset(offsetX, offsetY),
        onDismissRequest = { if (expanded) onDismissRequest() },
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            modifier = Modifier
                .padding(3.dp)
                .widthIn(min = 152.dp, max = 196.dp)
                .onSizeChanged { boxSize = it }
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    alpha = alphaAnim.value
                    transformOrigin = TransformOrigin(if (alignEnd) 1f else 0f, 0f)
                }
                .externalGlassShadow(
                    shape = menuShape,
                    elevation = 14.dp,
                    shadowColor = Color.Black.copy(alpha = if (isDark) 0.46f else 0.16f)
                )
                .clip(menuShape)
                .border(1.dp, rimBrush, menuShape)
        ) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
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
                    .graphicsLayer {
                        if (agslRenderEffect != null) {
                            renderEffect = agslRenderEffect
                        }
                    }
                    .background(surfaceBg)
            )
            Column(
                modifier = Modifier.padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
                content = content
            )
        }
    }
}

/**
 * Helper to toggle a dropdown menu cleanly so tapping the trigger while open closes it
 * without re-opening on the same touch sequence.
 */
@Composable
fun rememberGlassMenuState(initialExpanded: Boolean = false): GlassMenuState {
    return remember { GlassMenuState(initialExpanded) }
}

class GlassMenuState(initialExpanded: Boolean) {
    var expanded by mutableStateOf(initialExpanded)
        private set
    private var lastDismissedAtMs by mutableLongStateOf(0L)

    fun toggle() {
        val now = SystemClock.uptimeMillis()
        if (expanded) {
            dismiss()
        } else if (now - lastDismissedAtMs > 260L) {
            expanded = true
        }
    }

    fun dismiss() {
        if (expanded) {
            expanded = false
            lastDismissedAtMs = SystemClock.uptimeMillis()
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
    val itemShape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(itemShape)
            .background(
                if (isSelected) colors.actionBlue.copy(alpha = 0.14f) else Color.Transparent
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = 13.sp,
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
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    )
}
