package com.music.app.features.playlist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import dev.chrisbanes.haze.HazeState

@Composable
fun AddToPlaylistSheet(
    track: Track?,
    isLiked: Boolean,
    isDownloaded: Boolean,
    playlists: Set<String>,
    playlistsMap: Map<String, List<Track>>,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onTogglePlaylist: (String, Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    if (track == null) return

    val colors = LocalSepotifyColors.current
    var newPlaylistName by remember { mutableStateOf("") }
    var isCreatingInline by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.62f else 0.38f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .clip(sheetShape)
                .background(colors.surfaceCard)
                .border(1.dp, colors.borderMedium, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Track Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(track.gradientColors))
                    ) {
                        if (!track.coverUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = track.coverUrl,
                                contentDescription = track.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = LocalAppStrings.current.close,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Quick Actions: Like & Download
            val strings = LocalAppStrings.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val likeBg by animateColorAsState(
                    targetValue = if (isLiked) colors.accentPrimary.copy(alpha = 0.16f) else colors.surfaceSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "sheet_like_bg"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .tactileClickable(pressedScale = 0.96f) { onToggleLike(track) }
                        .clip(RoundedCornerShape(16.dp))
                        .background(likeBg)
                        .border(1.dp, if (isLiked) colors.accentPrimary.copy(alpha = 0.4f) else colors.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = strings.likeDesc,
                        tint = if (isLiked) colors.accentPrimary else colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isLiked) strings.liked else strings.likeDesc,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLiked) colors.accentPrimary else colors.textPrimary
                    )
                }

                val isDeviceTrack = track.id.startsWith("device-") || track.url.startsWith("content://")
                if (!isDeviceTrack) {
                    val dlBg by animateColorAsState(
                        targetValue = if (isDownloaded) AccentMint.copy(alpha = 0.16f) else colors.surfaceSubtle,
                        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                        label = "sheet_dl_bg"
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .tactileClickable(pressedScale = 0.96f) { onToggleDownload(track) }
                            .clip(RoundedCornerShape(16.dp))
                            .background(dlBg)
                            .border(1.dp, if (isDownloaded) AccentMint.copy(alpha = 0.4f) else colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDownloaded) Icons.Default.Check else Icons.Default.Download,
                            contentDescription = strings.downloadDesc,
                            tint = if (isDownloaded) colors.accentMintText else colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDownloaded) strings.savedOffline else strings.saveOffline,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDownloaded) colors.accentMintText else colors.textPrimary
                        )
                    }
                }
            }

            // Playlists Header + Inline Create
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.addToPlaylist,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { isCreatingInline = !isCreatingInline }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.newPlaylistShort,
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.newPlaylistButton,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentPrimary
                    )
                }
            }

            AnimatedVisibility(visible = isCreatingInline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle)
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (newPlaylistName.isEmpty()) {
                            Text(strings.playlistNameDots, fontSize = 13.sp, color = colors.textMuted)
                        }
                        BasicTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            textStyle = TextStyle(fontFamily = UbuntuFontFamily, color = colors.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = strings.add,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val trimmed = newPlaylistName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onCreatePlaylist(trimmed)
                                    onTogglePlaylist(trimmed, track)
                                    newPlaylistName = ""
                                    isCreatingInline = false
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Playlists List
            val displayPlaylists = playlists.toList()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayPlaylists, key = { it }) { plName ->
                    val inPlaylist = playlistsMap[plName]?.any { it.id == track.id } == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(pressedScale = 0.98f) { onTogglePlaylist(plName, track) }
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (inPlaylist) colors.accentPrimary.copy(alpha = 0.14f) else colors.surfaceSubtle)
                            .border(
                                1.dp,
                                if (inPlaylist) colors.accentPrimary.copy(alpha = 0.4f) else colors.borderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = if (inPlaylist) colors.accentPrimary else colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = plName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                        if (inPlaylist) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Added",
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
