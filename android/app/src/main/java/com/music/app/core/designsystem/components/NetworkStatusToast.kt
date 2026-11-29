package com.music.app.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.localization.LocalAppStrings

enum class NetworkStatus {
    IDLE,
    OFFLINE,
    RESTORED
}

@Composable
fun NetworkStatusToast(
    status: NetworkStatus = NetworkStatus.IDLE,
    message: String? = null,
    modifier: Modifier = Modifier
) {
    val isVisible = status != NetworkStatus.IDLE || !message.isNullOrEmpty()

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        val isError = status == NetworkStatus.OFFLINE || message != null
        val bgColor = if (isError) Color(0xFF450A0A).copy(alpha = 0.92f) else Color(0xFF064E3B).copy(alpha = 0.92f)
        val borderColor = if (isError) Color(0xFFDC2626).copy(alpha = 0.4f) else Color(0xFF10B981).copy(alpha = 0.4f)
        val textColor = if (isError) Color(0xFFFECACA) else Color(0xFFA7F3D0)

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(bgColor)
                .border(1.dp, borderColor, CircleShape)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!message.isNullOrEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor
                    )
                } else if (status == NetworkStatus.OFFLINE) {
                    val strings = LocalAppStrings.current
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = strings.networkOfflineDesc,
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.networkLostMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor
                    )
                } else {
                    val strings = LocalAppStrings.current
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = strings.networkOnlineDesc,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.networkRestoredMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor
                    )
                }
            }
        }
    }
}
