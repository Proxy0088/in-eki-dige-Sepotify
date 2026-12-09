package com.music.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track

private val MusicRowShape = RoundedCornerShape(10.dp)
private val MusicCoverShape = RoundedCornerShape(8.dp)

@Composable
fun MusicRow(
    track: Track,
    isPlaying: Boolean,
    isCurrent: Boolean,
    onPlay: (Track) -> Unit,
    onToggleLike: ((Track) -> Unit)? = null,
    onToggleDownload: ((Track) -> Unit)? = null,
    onMoreClick: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val activePlaying = isCurrent && isPlaying
    val rowShape = MusicRowShape
    val coverGradient = remember(track.id) { Brush.linearGradient(track.gradientColors) }

    val rowBackground by animateColorAsState(
        targetValue = if (isCurrent) colors.surfaceSubtle else colors.surfaceCard.copy(alpha = if (colors.isDark) 0.9f else 0.96f),
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
        label = "row_bg"
    )
    val rowBorderColor by animateColorAsState(
        targetValue = if (isCurrent) colors.accentPrimary.copy(alpha = 0.45f) else colors.borderSubtle,
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
        label = "row_border"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .tactileClickable(pressedScale = 0.98f) { onPlay(track) }
            .clip(rowShape)
            .background(rowBackground)
            .border(1.dp, rowBorderColor, rowShape)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Artwork & Metadata
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(MusicCoverShape)
                    .background(brush = coverGradient),
                contentAlignment = Alignment.Center
            ) {
                var hasValidImage by remember(track.id) { mutableStateOf(false) }

                if (!track.coverUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onSuccess = { hasValidImage = true },
                        onError = { hasValidImage = false }
                    )
                }

                if (!hasValidImage) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (activePlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedEqualizerBars()
                    }
                } else if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = strings.pausedDesc,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isCurrent) colors.accentPrimary else colors.textPrimary,
                        letterSpacing = (-0.25).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (track.isNationalNet) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AccentMint.copy(alpha = 0.16f))
                                .border(0.5.dp, AccentMint.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = strings.irBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.accentMintText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = track.artist,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right: Duration + Actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.durationFormatted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = colors.textMuted,
                modifier = Modifier.padding(end = 4.dp)
            )

            if (onToggleLike != null) {
                IconButton(
                    onClick = { onToggleLike(track) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (track.isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = strings.likeDesc,
                        tint = if (track.isLiked) colors.accentPrimary else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val isDeviceTrack = track.id.startsWith("device-") || track.url.startsWith("content://")
            if (onToggleDownload != null && !isDeviceTrack) {
                IconButton(
                    onClick = { onToggleDownload(track) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (track.isDownloaded) Icons.Default.Check else Icons.Outlined.Download,
                        contentDescription = if (track.isDownloaded) strings.downloadedDesc else strings.downloadDesc,
                        tint = if (track.isDownloaded) colors.accentMintText else colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (onMoreClick != null) {
                val moreMenuState = remember(track.id) { GlassMenuState(false) }
                Box {
                    IconButton(
                        onClick = { moreMenuState.toggle() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strings.more,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    GlassDropdownMenu(
                        expanded = moreMenuState.expanded,
                        onDismissRequest = { moreMenuState.dismiss() }
                    ) {
                        GlassMenuItem(
                            text = if (activePlaying) strings.pause else strings.play,
                            icon = if (activePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            onClick = {
                                moreMenuState.dismiss()
                                onPlay(track)
                            }
                        )
                        GlassMenuItem(
                            text = strings.addToPlaylist,
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            onClick = {
                                moreMenuState.dismiss()
                                onMoreClick(track)
                            }
                        )
                        if (onToggleLike != null) {
                            GlassMenuItem(
                                text = if (track.isLiked) strings.toastRemovedLiked else strings.likeDesc,
                                icon = if (track.isLiked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                tint = if (track.isLiked) colors.accentPrimary else null,
                                onClick = {
                                    moreMenuState.dismiss()
                                    onToggleLike(track)
                                }
                            )
                        }
                        if (onToggleDownload != null && !isDeviceTrack) {
                            GlassMenuItem(
                                text = if (track.isDownloaded) strings.savedOffline else strings.saveOffline,
                                icon = if (track.isDownloaded) Icons.Default.Check else Icons.Outlined.Download,
                                tint = if (track.isDownloaded) colors.accentMintText else null,
                                onClick = {
                                    moreMenuState.dismiss()
                                    onToggleDownload(track)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * High-performance Canvas Equalizer Bars.
 * Runs strictly in Compose draw phase - ZERO re-measurement, ZERO re-layout.
 */
@Composable
fun AnimatedEqualizerBars(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "row_equalizer")

    val h1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar1"
    )

    val h2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar2"
    )

    val h3 by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar3"
    )

    val eqColor = LocalSepotifyColors.current.accentPrimary

    Canvas(
        modifier = modifier.size(width = 15.dp, height = 14.dp)
    ) {
        val barW = 2.5.dp.toPx()
        val corner = CornerRadius(barW / 2f, barW / 2f)
        val maxH = size.height
        val color = eqColor
        val spacing = 2.dp.toPx()

        val h1Px = maxH * h1
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, maxH - h1Px),
            size = Size(barW, h1Px),
            cornerRadius = corner
        )

        val h2Px = maxH * h2
        drawRoundRect(
            color = color,
            topLeft = Offset(barW + spacing, maxH - h2Px),
            size = Size(barW, h2Px),
            cornerRadius = corner
        )

        val h3Px = maxH * h3
        drawRoundRect(
            color = color,
            topLeft = Offset((barW + spacing) * 2f, maxH - h3Px),
            size = Size(barW, h3Px),
            cornerRadius = corner
        )
    }
}
