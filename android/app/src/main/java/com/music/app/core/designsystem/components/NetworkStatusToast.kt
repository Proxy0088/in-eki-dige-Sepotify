package com.music.app.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.music.app.core.designsystem.localization.LocalAppStrings
import dev.chrisbanes.haze.HazeState

enum class NetworkStatus {
    IDLE,
    OFFLINE,
    RESTORED
}

/**
 * Bridges connectivity and playback notices into the `toast.json` Liquid Glass toast queue.
 */
@Composable
fun NetworkStatusToast(
    status: NetworkStatus = NetworkStatus.IDLE,
    message: String? = null,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            GlassToastManager.show(
                title = message,
                type = GlassToastType.WARNING,
                durationMs = 3200L
            )
        }
    }

    LaunchedEffect(status) {
        when (status) {
            NetworkStatus.OFFLINE -> GlassToastManager.show(
                title = strings.networkOfflineDesc,
                description = strings.networkLostMessage,
                type = GlassToastType.ERROR,
                durationMs = 4000L
            )
            NetworkStatus.RESTORED -> GlassToastManager.show(
                title = strings.networkOnlineDesc,
                description = strings.networkRestoredMessage,
                type = GlassToastType.SUCCESS,
                durationMs = 2800L
            )
            NetworkStatus.IDLE -> Unit
        }
    }
}
