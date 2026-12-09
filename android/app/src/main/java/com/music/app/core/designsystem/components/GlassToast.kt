package com.music.app.core.designsystem.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class GlassToastType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

data class GlassToastMessage(
    val id: Long,
    val title: String,
    val description: String? = null,
    val type: GlassToastType = GlassToastType.INFO,
    val durationMs: Long = 3200L,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

/**
 * Global queue manager modeled after `liquidglass.onemorethink.dev/r/toast.json`.
 */
object GlassToastManager {
    private val nextId = AtomicLong(1L)
    private val _toasts = MutableStateFlow<List<GlassToastMessage>>(emptyList())
    val toasts: StateFlow<List<GlassToastMessage>> = _toasts.asStateFlow()

    fun show(
        title: String,
        description: String? = null,
        type: GlassToastType = GlassToastType.INFO,
        durationMs: Long = 3000L,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val msg = GlassToastMessage(
            id = nextId.getAndIncrement(),
            title = trimmed,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            type = type,
            durationMs = durationMs,
            actionLabel = actionLabel,
            onAction = onAction
        )
        // Keep newest front-most and cap visible stack to 3
        _toasts.value = (listOf(msg) + _toasts.value.filterNot {
            it.title == msg.title && it.description == msg.description
        }).take(3)
    }

    fun dismiss(id: Long) {
        _toasts.value = _toasts.value.filterNot { it.id == id }
    }

    fun clear() {
        _toasts.value = emptyList()
    }
}

/**
 * Stackable Liquid Glass notification overlay aligned to `liquidglass.onemorethink.dev/r/toast.json`:
 * - ARRIVE: scale 0.8 -> 1.0 on underdamped spring (dampingRatio=0.60, stiffness=256)
 * - LEAVE: 150ms scale -> 1.03, blur 0 -> 10dp fade-out + swipe horizontal dismiss
 * - Surface: rounded 22.dp frosted crystal glass (`blur = 10.25.dp`, `tint = 0.6`), type icon, corner close badge
 */
@Composable
fun GlassToaster(
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val activeToasts by GlassToastManager.toasts.collectAsState()
    if (activeToasts.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            .zIndex(120f),
        contentAlignment = Alignment.TopCenter
    ) {
        activeToasts.asReversed().forEach { toast ->
            val stackIdx = activeToasts.indexOf(toast).coerceAtLeast(0)
            key(toast.id) {
                GlassToastItem(
                    message = toast,
                    stackIndex = stackIdx,
                    hazeState = hazeState,
                    onDismiss = { GlassToastManager.dismiss(toast.id) }
                )
            }
        }
    }
}

@Composable
private fun GlassToastItem(
    message: GlassToastMessage,
    stackIndex: Int,
    hazeState: HazeState?,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLeaving by remember(message.id) { mutableStateOf(false) }

    // ARRIVE: 0.8 -> 1.0 spring (omega=16, zeta=0.6), LEAVE: 1.0 -> 1.03
    val arriveScale = remember(message.id) { Animatable(0.80f) }
    val arriveAlpha = remember(message.id) { Animatable(0f) }
    val arriveOffsetY = remember(message.id) { Animatable(-24f) }
    val dragX = remember(message.id) { Animatable(0f) }

    val leaveProgress by animateFloatAsState(
        targetValue = if (isLeaving) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "glass_toast_leave"
    )

    val stackScale by animateFloatAsState(
        targetValue = (1f - stackIndex * 0.055f).coerceAtLeast(0.84f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "glass_toast_stack_scale"
    )
    val stackOffsetY by animateFloatAsState(
        targetValue = stackIndex * 10f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "glass_toast_stack_offset"
    )

    fun triggerDismiss() {
        if (isLeaving) return
        isLeaving = true
        scope.launch {
            delay(150)
            onDismiss()
        }
    }

    LaunchedEffect(message.id) {
        launch {
            arriveScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.60f, stiffness = 256f)
            )
        }
        launch {
            arriveAlpha.animateTo(1f, animationSpec = tween(180))
        }
        launch {
            arriveOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 280f)
            )
        }
        delay(message.durationMs)
        triggerDismiss()
    }

    val leaveScale = 1f + 0.03f * leaveProgress
    val totalScale = arriveScale.value * stackScale * leaveScale
    val totalAlpha = (arriveAlpha.value * (1f - leaveProgress) * (1f - stackIndex * 0.16f)).coerceIn(0f, 1f)
    val leaveBlurDp = (10f * leaveProgress).dp
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .zIndex((10 - stackIndex).toFloat())
            .offset { IntOffset(dragX.value.roundToInt(), (arriveOffsetY.value + stackOffsetY).roundToInt()) }
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
                alpha = totalAlpha
            }
            .then(
                if (isApi31Plus && leaveProgress > 0.02f) {
                    Modifier.blur(leaveBlurDp)
                } else {
                    Modifier
                }
            )
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragX.value) > 120f) {
                            scope.launch {
                                dragX.animateTo(
                                    targetValue = if (dragX.value > 0) 600f else -600f,
                                    animationSpec = tween(140)
                                )
                            }
                            triggerDismiss()
                        } else {
                            scope.launch {
                                dragX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 360f))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragX.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 360f))
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch { dragX.snapTo(dragX.value + dragAmount) }
                    }
                )
            }
    ) {
        GlassToastCard(
            title = message.title,
            description = message.description,
            type = message.type,
            actionLabel = message.actionLabel,
            onAction = message.onAction,
            showCloseBadge = !isLeaving && stackIndex == 0,
            onDismiss = ::triggerDismiss,
            hazeState = hazeState
        )
    }
}

@Composable
fun GlassToastCard(
    title: String,
    description: String? = null,
    type: GlassToastType = GlassToastType.INFO,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showCloseBadge: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val isDark = LocalIsDarkTheme.current
    val isApi31Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val toastShape = RoundedCornerShape(22.dp)

    val typeAccent = when (type) {
        GlassToastType.SUCCESS -> AccentMint
        GlassToastType.INFO -> colors.actionBlue
        GlassToastType.WARNING -> AccentGold
        GlassToastType.ERROR -> AccentAppleRed
    }
    val typeIcon = when (type) {
        GlassToastType.SUCCESS -> Icons.Rounded.CheckCircle
        GlassToastType.INFO -> Icons.Rounded.Info
        GlassToastType.WARNING -> Icons.Rounded.WarningAmber
        GlassToastType.ERROR -> Icons.Rounded.ErrorOutline
    }

    // Matches toast.json tint ~0.6 + blur ~10.25dp
    val frostedTint = if (isDark) Color(0xA61C1C20) else Color(0xB8FFFFFF)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isDark) 0.42f else 0.94f),
            typeAccent.copy(alpha = 0.30f),
            Color.White.copy(alpha = if (isDark) 0.16f else 0.65f)
        )
    )

    Box(modifier = modifier.widthIn(min = 210.dp, max = 360.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .externalGlassShadow(
                    shape = toastShape,
                    elevation = 10.dp,
                    shadowColor = Color.Black.copy(alpha = if (isDark) 0.42f else 0.14f)
                )
                .clip(toastShape)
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
                .background(frostedTint)
                .border(width = 1.dp, brush = rimBrush, shape = toastShape)
                .padding(horizontal = 15.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(typeAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = typeAccent,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.2).sp
                    )
                    if (!description.isNullOrEmpty()) {
                        Text(
                            text = description,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.12).sp
                        )
                    }
                }

                if (!actionLabel.isNullOrEmpty() && onAction != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.textPrimary.copy(alpha = 0.10f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onAction()
                                onDismiss?.invoke()
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Corner close badge (`ToastCorner` from toast.json)
        if (showCloseBadge && onDismiss != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-5).dp, y = (-5).dp)
                    .size(21.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF2C2C2E) else Color.White)
                    .border(
                        width = 0.75.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}
