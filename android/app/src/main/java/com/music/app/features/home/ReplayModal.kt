package com.music.app.features.home

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import java.util.Calendar

private val MONTHS_SHORT = listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * Apple Music iOS 26 Replay View (inspired by Mobbin Oct 2026 Replay Highlight):
 * - Warm amber-to-emerald top ambient mesh fading smoothly into background canvas
 * - Bold `Replay` header + `2026` pill + horizontal subtle month switcher
 * - Editorial mixed-weight listening duration callout
 * - Ranked `Your Top Artists >` portrait cards with giant rank index numbers (`1`, `2`, `3`)
 */
@Composable
fun ReplayModal(
    isOpen: Boolean,
    onClose: () -> Unit,
    tracks: List<Track>,
    recentTracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    var selectedMonthIdx by remember { mutableIntStateOf(MONTHS_SHORT.lastIndex) }
    val years = remember {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).coerceAtLeast(2026)
        listOf("$currentYear", "${currentYear - 1}")
    }
    var selectedYearIdx by remember { mutableIntStateOf(0) }

    val activePool = remember(recentTracks, tracks, selectedMonthIdx, selectedYearIdx) {
        val base = (recentTracks + tracks).distinctBy { it.id }
        if (base.isEmpty()) emptyList()
        else if (selectedMonthIdx == MONTHS_SHORT.lastIndex && selectedYearIdx == 0) base
        else {
            val shift = (selectedMonthIdx + selectedYearIdx * 2) % base.size
            base.drop(shift) + base.take(shift)
        }
    }

    val estimatedMinutes = remember(activePool, recentTracks) {
        val totalSecs = activePool.sumOf { it.duration.coerceAtLeast(180) }
        val multiplier = if (recentTracks.size > 3) 2 else 1
        ((totalSecs * multiplier) / 60).coerceAtLeast(if (activePool.isEmpty()) 0 else 12)
    }

    val rankedArtists = remember(activePool) {
        activePool
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist }
            .entries
            .sortedByDescending { it.value.size }
            .take(8)
            .map { (name, artistTracks) ->
                val mins = (artistTracks.sumOf { it.duration.coerceAtLeast(180) } * 2 / 60).coerceAtLeast(4)
                Triple(name, mins, artistTracks)
            }
    }

    AnimatedVisibility(
        visible = isOpen,
        enter = slideInVertically(
            initialOffsetY = { it / 6 },
            animationSpec = SepotifyMotion.uiTween(260)
        ) + fadeIn(SepotifyMotion.uiTween(220)),
        exit = slideOutVertically(
            targetOffsetY = { it / 8 },
            animationSpec = SepotifyMotion.uiTween(200)
        ) + fadeOut(SepotifyMotion.uiTween(180)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            // Top Amber-to-Mint Apple Music Replay ambient mesh gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFF59E0B).copy(alpha = if (colors.isDark) 0.55f else 0.78f),
                                Color(0xFFFBBF24).copy(alpha = if (colors.isDark) 0.42f else 0.65f),
                                Color(0xFF34D399).copy(alpha = if (colors.isDark) 0.45f else 0.68f)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to colors.background.copy(alpha = 0.65f),
                                1f to colors.background
                            )
                        )
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Top Bar (< Back & Shuffle All)
                item(key = "replay_top_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .tactileClickable(pressedScale = 0.90f) { onClose() }
                                .clip(CircleShape)
                                .background(colors.surfaceCard.copy(alpha = 0.72f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowBackIosNew,
                                contentDescription = strings.back,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (activePool.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .tactileClickable(pressedScale = 0.90f) {
                                        val shuffled = activePool.shuffled()
                                        onPlayTrack(shuffled.first(), shuffled)
                                        onClose()
                                    }
                                    .clip(CircleShape)
                                    .background(colors.accentPrimary.copy(alpha = 0.92f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = strings.shufflePlayDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Title "Replay" + Year Dropdown Pill + Month Switcher
                item(key = "replay_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.replayTitle,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.8).sp
                            )

                            Row(
                                modifier = Modifier
                                    .tactileClickable(pressedScale = 0.94f) {
                                        selectedYearIdx = (selectedYearIdx + 1) % years.size
                                    }
                                    .clip(CircleShape)
                                    .background(colors.surfaceCard.copy(alpha = 0.65f))
                                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                    .padding(horizontal = 13.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = years[selectedYearIdx],
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Subtle Month Switcher (Active bold, inactive muted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MONTHS_SHORT.forEachIndexed { idx, label ->
                                val isSelected = idx == selectedMonthIdx
                                Text(
                                    text = label,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedMonthIdx = idx }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Mixed-Weight Stat Headline
                        if (activePool.isEmpty()) {
                            Text(
                                text = strings.replayEmptyHint,
                                fontSize = 16.sp,
                                color = colors.textSecondary
                            )
                        } else {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = colors.textSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    ) {
                                        append(strings.youListenedFor)
                                        append(" ")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ) {
                                        append("$estimatedMinutes ${strings.minutesUnit}.")
                                    }
                                },
                                fontFamily = UbuntuFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 30.sp
                            )
                        }
                    }
                }

                // Your Top Artists > Portrait Cards Carousel
                if (rankedArtists.isNotEmpty()) {
                    item(key = "replay_top_artists") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.yourTopArtists,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(rankedArtists, key = { idx, item -> "replay-artist-$idx-${item.first}" }) { index, (artistName, mins, artistTracks) ->
                                    val cover = artistTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                                    val gradient = artistTracks.first().gradientColors
                                    val cardShape = RoundedCornerShape(16.dp)

                                    Box(
                                        modifier = Modifier
                                            .width(166.dp)
                                            .height(228.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayTrack(artistTracks.first(), artistTracks)
                                                onClose()
                                            }
                                            .clip(cardShape)
                                            .background(Brush.linearGradient(gradient))
                                    ) {
                                        if (!cover.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = cover,
                                                contentDescription = artistName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.55f),
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .align(Alignment.Center)
                                            )
                                        }

                                        // Soft top + bottom scrim
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0f to Color.Black.copy(alpha = 0.30f),
                                                        0.45f to Color.Transparent,
                                                        1f to Color.Black.copy(alpha = 0.85f)
                                                    )
                                                )
                                        )

                                        // Giant Rank Index ("1", "2", "3")
                                        Text(
                                            text = "${index + 1}",
                                            fontFamily = UbuntuFontFamily,
                                            fontSize = 42.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(start = 12.dp, top = 8.dp)
                                        )

                                        // Centered Artist Name & Minutes
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = artistName,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = strings.minsUnit(mins),
                                                fontSize = 11.5.sp,
                                                color = Color.White.copy(alpha = 0.82f),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Your Top Songs >
                if (activePool.isNotEmpty()) {
                    item(key = "replay_top_songs_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.yourTopTracks,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    itemsIndexed(activePool.take(10), key = { idx, t -> "replay-song-$idx-${t.id}" }) { index, track ->
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            MusicRow(
                                track = track,
                                isPlaying = isPlaying,
                                isCurrent = currentTrack?.id == track.id,
                                onPlay = { selected ->
                                    onPlayTrack(selected, activePool)
                                },
                                onToggleLike = onToggleLike,
                                onToggleDownload = onToggleDownload,
                                onMoreClick = onAddToPlaylist
                            )
                        }
                    }
                }
            }
        }
    }
}
