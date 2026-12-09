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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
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

private val AppleRowShape = RoundedCornerShape(12.dp)
private val AppleCoverShape = RoundedCornerShape(9.dp)

/**
 * Apple Music iOS 26 Track Row:
 * - Clean borderless list layout with inset hairline bottom divider (not heavy boxed cards)
 * - 50.dp rounded-square cover artwork with subtle rim
 * - Crisp Apple Music title/subtitle hierarchy & inline More (...) menu trigger
 */
@Composable
fun MusicRow(
    track: Track,
    isPlaying: Boolean,
    isCurrent: Boolean,
    onPlay: (Track) -> Unit,
    onToggleLike: ((Track) -> Unit)? = null,
    onToggleDownload: ((Track) -> Unit)? = null,
    onMoreClick: ((Track) -> Unit)? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val activePlaying = isCurrent && isPlaying
    val coverGradient = remember(track.id) { Brush.linearGradient(track.gradientColors) }

    val rowBackground by animateColorAsState(
        targetValue = if (isCurrent) colors.accentPrimary.copy(alpha = if (colors.isDark) 0.11f else 0.08f) else Color.Transparent,
        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
        label = "apple_row_bg"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .tactileClickable(pressedScale = 0.985f) { onPlay(track) }
                .clip(AppleRowShape)
                .background(rowBackground)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Square Artwork & Metadata
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(AppleCoverShape)
                        .background(brush = coverGradient)
                        .border(0.5.dp, colors.borderSubtle, AppleCoverShape),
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
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    if (activePlaying) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.50f)),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedEqualizerBars()
                        }
                    } else if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.48f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = strings.pausedDesc,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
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
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isCurrent) colors.accentPrimary else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = (-0.2).sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (track.isNationalNet) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AccentMint.copy(alpha = 0.16f))
                                    .border(0.5.dp, AccentMint.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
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
                        text = buildString {
                            append(track.artist)
                            if (track.duration > 0) {
                                append(" • ")
                                append(track.durationFormatted)
                            }
                        },
                        fontSize = 13.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Apple Music compact actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                if (onToggleLike != null && track.isLiked) {
                    IconButton(
                        onClick = { onToggleLike(track) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = strings.likeDesc,
                            tint = colors.accentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else if (onToggleLike != null && onMoreClick == null) {
                    IconButton(
                        onClick = { onToggleLike(track) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = strings.likeDesc,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                val isDeviceTrack = track.id.startsWith("device-") || track.url.startsWith("content://")
                if (onToggleDownload != null && !isDeviceTrack && track.isDownloaded) {
                    IconButton(
                        onClick = { onToggleDownload(track) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = strings.downloadedDesc,
                            tint = colors.accentMintText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else if (onToggleDownload != null && !isDeviceTrack && onMoreClick == null) {
                    IconButton(
                        onClick = { onToggleDownload(track) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = strings.downloadDesc,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (onMoreClick != null) {
                    IconButton(
                        onClick = { onMoreClick(track) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = strings.more,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp, end = 8.dp),
                thickness = 0.5.dp,
                color = colors.borderSubtle
            )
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
