package com.music.app.features.home

import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.music.app.core.designsystem.components.GlassDropdownMenu
import com.music.app.core.designsystem.components.GlassMenuItem
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.components.ShimmerAuroraBackground
import com.music.app.core.designsystem.components.rememberGlassMenuState
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.ActionBlueDark
import com.music.app.core.designsystem.theme.GradientAubergine
import com.music.app.core.designsystem.theme.GradientCoral
import com.music.app.core.designsystem.theme.GradientCrimson
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.GradientPink
import com.music.app.core.designsystem.theme.GradientRose
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import kotlinx.coroutines.launch

@Immutable
data class ArtistSummary(
    val name: String,
    val coverUrl: String?,
    val gradientColors: List<Color>,
    val tracks: List<Track>,
    val playCount: Int = 0
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    tracks: List<Track>,
    recentTracks: List<Track> = emptyList(),
    currentTrack: Track?,
    isPlaying: Boolean,
    onPlayTrack: (Track) -> Unit,
    onPlayQueue: (Track, List<Track>) -> Unit = { t, _ -> onPlayTrack(t) },
    onShufflePlay: () -> Unit = {},
    onOpenLiked: () -> Unit = {},
    onOpenDevice: () -> Unit = {},
    onOpenReplay: () -> Unit = {},
    onOpenArtist: ((ArtistSummary) -> Unit)? = null,
    playlistsMap: Map<String, List<Track>> = emptyMap(),
    userLibraries: Set<String> = emptySet(),
    artistPlayCounts: Map<String, Int> = emptyMap(),
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    onLocalArtistsSheetOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val isFa = LocalAppLanguage.current == AppLanguage.FA
    var sortMode by remember { mutableStateOf("recent") }
    var showAllLocalArtists by remember { mutableStateOf(false) }
    var selectedArtistPopup by remember { mutableStateOf<ArtistSummary?>(null) }

    LaunchedEffect(showAllLocalArtists) {
        onLocalArtistsSheetOpenChange(showAllLocalArtists)
    }

    val allPool = remember(recentTracks, tracks) {
        (recentTracks + tracks).distinctBy { it.id }
    }
    val featuredTrack = currentTrack ?: recentTracks.firstOrNull() ?: tracks.firstOrNull()
    val replayCover = recentTracks.drop(1).firstOrNull()?.coverUrl ?: featuredTrack?.coverUrl
    val totalMinutes = remember(allPool) {
        (allPool.sumOf { it.duration.coerceAtLeast(180) } / 60).coerceAtLeast(12)
    }

    val topArtists = remember(recentTracks, tracks, artistPlayCounts) {
        val gradients = listOf(
            listOf(GradientCoral, GradientMagenta),
            listOf(GradientCrimson, GradientAubergine),
            listOf(GradientPink, GradientRose)
        )
        allPool
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist.trim() }
            .entries
            .mapIndexed { idx, (artist, artistTracks) ->
                val plays = artistPlayCounts[artist.lowercase()] ?: artistPlayCounts[artist] ?: 0
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstNotNullOfOrNull { it.coverUrl },
                    gradientColors = gradients[idx % gradients.size],
                    tracks = artistTracks,
                    playCount = plays
                )
            }
            .sortedWith(
                compareByDescending<ArtistSummary> { it.playCount }
                    .thenByDescending { it.tracks.size }
            )
            .take(10)
    }

    val allLocalArtists = remember(tracks, artistPlayCounts) {
        val gradients = listOf(
            listOf(GradientCoral, GradientMagenta),
            listOf(GradientCrimson, GradientAubergine),
            listOf(GradientPink, GradientRose)
        )
        tracks
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist.trim() }
            .entries
            .mapIndexed { idx, (artist, artistTracks) ->
                val plays = artistPlayCounts[artist.lowercase()] ?: artistPlayCounts[artist] ?: 0
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstNotNullOfOrNull { it.coverUrl },
                    gradientColors = gradients[idx % gradients.size],
                    tracks = artistTracks,
                    playCount = plays
                )
            }
            .sortedWith(
                compareByDescending<ArtistSummary> { it.playCount }
                    .thenByDescending { it.tracks.size }
                    .thenBy { it.name.lowercase() }
            )
    }

    val filteredRecentTracks = remember(recentTracks, tracks, sortMode) {
        val base = recentTracks.ifEmpty { tracks }
        when (sortMode) {
            "popular" -> base.sortedByDescending { it.duration }
            else -> base
        }
    }

    val pinnedTracks = remember(tracks, recentTracks) {
        val liked = tracks.filter { it.isLiked }
        (liked + recentTracks + tracks).distinctBy { it.id }.take(3)
    }

    val homeTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = homeTopInset, bottom = 182.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            // ── 1. Top Picks & Replay '26 Carousel ──
            item(key = "featured_carousel") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFa) "برگزیده‌های امروز" else "Top Picks",
                            fontFamily = UbuntuFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            letterSpacing = (-0.2).sp
                        )
                        Text(
                            text = if (isFa) "سپوتیفای" else "Sepotify",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentPrimary
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card 1: Top Picks / Daily Mix
                        item(key = "card_daily_mix") {
                            Box(
                                modifier = Modifier
                                    .width(256.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF410006),
                                                Color(0xFFC40023),
                                                Color(0xFF005AB3)
                                            )
                                        )
                                    )
                                    .tactileClickable(pressedScale = 0.97f) {
                                        featuredTrack?.let { onPlayTrack(it) } ?: onShufflePlay()
                                    }
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isFa) "پیشنهاد ویژه" else "MADE FOR YOU",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.88f),
                                            letterSpacing = 0.8.sp
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(152.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!featuredTrack?.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = featuredTrack?.coverUrl,
                                                contentDescription = featuredTrack?.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isFa) "میکس روزانه شما" else "Your Daily Mix",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = featuredTrack?.artist ?: (if (isFa) "الکترونیک، تلفیقی و آرام" else "Electronic, Fusion & Chill"),
                                                fontSize = 12.5.sp,
                                                color = Color.White.copy(alpha = 0.82f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = strings.play,
                                                tint = Color(0xFFC40023),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Card 2: Replay '26
                        item(key = "card_replay") {
                            Box(
                                modifier = Modifier
                                    .width(256.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF001B3E),
                                                Color(0xFF005AB3),
                                                Color(0xFF26262C)
                                            )
                                        )
                                    )
                                    .tactileClickable(pressedScale = 0.97f) { onOpenReplay() }
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isFa) "مرور سال" else "REPLAY 2026",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.88f),
                                            letterSpacing = 0.8.sp
                                        )
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(152.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!replayCover.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = replayCover,
                                                contentDescription = "Replay 26",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isFa) "برترین‌های ۱۴۰۵" else "Replay '26",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isFa) "$totalMinutes دقیقه شنیده شده" else "$totalMinutes mins listened",
                                                fontSize = 12.5.sp,
                                                color = Color.White.copy(alpha = 0.82f),
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = strings.play,
                                                tint = Color(0xFF005AB3),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Recently Played (2-Column Grid + Compact Liquid Glass Sort Dropdown) ──
            item(key = "recent_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentlyPlayed,
                        fontFamily = UbuntuFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        letterSpacing = (-0.2).sp
                    )

                    Box {
                        val sortMenuState = rememberGlassMenuState()
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(0.75.dp, colors.borderSubtle, CircleShape)
                                .clickable { sortMenuState.toggle() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = strings.sortDesc,
                                tint = colors.actionBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (sortMode == "popular") strings.sortDuration else strings.sortRecent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.actionBlue
                            )
                        }

                        GlassDropdownMenu(
                            expanded = sortMenuState.expanded,
                            onDismissRequest = { sortMenuState.dismiss() }
                        ) {
                            GlassMenuItem(
                                text = strings.sortRecent,
                                isSelected = sortMode == "recent",
                                onClick = { sortMode = "recent"; sortMenuState.dismiss() }
                            )
                            GlassMenuItem(
                                text = strings.sortLongestDuration,
                                isSelected = sortMode == "popular",
                                onClick = { sortMode = "popular"; sortMenuState.dismiss() }
                            )
                        }
                    }
                }
            }

            if (filteredRecentTracks.isEmpty()) {
                item(key = "empty_recent") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceCard)
                            .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(vertical = 24.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.noRecentlyPlayedYet,
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                val recentRows = filteredRecentTracks.take(6).chunked(2)
                items(recentRows, key = { row -> "recent-row-${row.first().id}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { track ->
                            val isCurrent = currentTrack?.id == track.id
                            val tileShape = RoundedCornerShape(14.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(tileShape)
                                    .background(colors.surfaceCard)
                                    .border(
                                        0.75.dp,
                                        if (isCurrent) colors.accentPrimary.copy(alpha = 0.5f) else colors.borderSubtle,
                                        tileShape
                                    )
                                    .combinedClickable(
                                        onClick = { onPlayTrack(track) },
                                        onLongClick = { onAddToPlaylist?.invoke(track) }
                                    )
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(track.gradientColors)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!track.coverUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = track.coverUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrent) colors.accentPrimary else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = track.artist,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // ── 3. Pinned Quick Play (3-Column Square Artworks) ──
            if (pinnedTracks.isNotEmpty()) {
                item(key = "pinned_section") {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isFa) "پین‌شده‌ها" else "Pinned",
                                fontFamily = UbuntuFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.2).sp
                            )
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = null,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pinnedTracks.forEach { track ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactileClickable(pressedScale = 0.95f) { onPlayTrack(track) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Brush.linearGradient(track.gradientColors)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!track.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = track.coverUrl,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = track.title,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat((3 - pinnedTracks.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // ── 4. Top Artists + Local Artists Sheet Trigger ──
            if (topArtists.isNotEmpty() || allLocalArtists.isNotEmpty()) {
                item(key = "top_artists_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.topArtists,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.2).sp
                            )

                            if (allLocalArtists.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) { showAllLocalArtists = true }
                                        .clip(CircleShape)
                                        .background(colors.surfaceCard)
                                        .border(0.75.dp, colors.borderSubtle, CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Smartphone,
                                        contentDescription = strings.localArtistsButton,
                                        tint = colors.actionBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.localArtistsButton,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.actionBlue
                                    )
                                }
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(topArtists, key = { "top-art-${it.name}" }) { artist ->
                                val ringColor = if (artist.playCount > 0) AccentAppleRed.copy(alpha = 0.45f) else ActionBlueDark.copy(alpha = 0.35f)
                                Column(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .tactileClickable(pressedScale = 0.95f) {
                                            if (onOpenArtist != null) {
                                                onOpenArtist(artist)
                                            } else {
                                                selectedArtistPopup = artist
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(artist.gradientColors))
                                            .border(2.dp, ringColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        var hasImg by remember(artist.name) { mutableStateOf(false) }
                                        if (!artist.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = artist.coverUrl,
                                                contentDescription = artist.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                                onSuccess = { hasImg = true },
                                                onError = { hasImg = false }
                                            )
                                        }
                                        if (!hasImg) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = artist.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    if (artist.playCount > 0) {
                                        Text(
                                            text = strings.playsUnit(artist.playCount),
                                            fontSize = 11.sp,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 5. Mood & Genre 2x2 Cards ──
            item(key = "mood_genre_section") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isFa) "حال‌وهوا و ژانر" else "Mood & Genre",
                        fontFamily = UbuntuFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        letterSpacing = (-0.2).sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .tactileClickable(pressedScale = 0.96f) { onShufflePlay() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF410006), Color(0xFFC40023)))
                                )
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NightsStay,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isFa) "آرامش شبانه" else "Late Night Chill",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .tactileClickable(pressedScale = 0.96f) { onShufflePlay() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF001B3E), Color(0xFF005AB3)))
                                )
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isFa) "الکترونیک و تمرکز" else "Electronic Focus",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .tactileClickable(pressedScale = 0.96f) { onOpenLiked() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF00676A), Color(0xFF26262C)))
                                )
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isFa) "سنتی و اصیل" else "Persian Classical",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .tactileClickable(pressedScale = 0.96f) { onOpenDevice() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceCard)
                                .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isFa) "لو-فای و آفلاین" else "Lo-Fi & Offline",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        ArtistDetailSheetModal(
            artist = selectedArtistPopup,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            onDismiss = { selectedArtistPopup = null },
            onPlayQueue = { track, queue ->
                onPlayQueue(track, queue)
                selectedArtistPopup = null
            },
            onToggleLike = onToggleLike,
            onToggleDownload = onToggleDownload,
            onAddToPlaylist = onAddToPlaylist
        )

        AllLocalArtistsModal(
            isOpen = showAllLocalArtists,
            artists = allLocalArtists,
            onDismiss = { showAllLocalArtists = false },
            onSelectArtist = { artist ->
                showAllLocalArtists = false
                if (onOpenArtist != null) {
                    onOpenArtist(artist)
                } else {
                    selectedArtistPopup = artist
                }
            }
        )
    }
}

@Composable
fun ArtistDetailSheetModal(
    artist: ArtistSummary?,
    currentTrack: Track?,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlayQueue: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    onLocalArtistsSheetOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    AnimatedVisibility(
        visible = artist != null,
        enter = slideInVertically(
            initialOffsetY = { it / 6 },
            animationSpec = SepotifyMotion.uiTween(260)
        ) + fadeIn(SepotifyMotion.uiTween(220)),
        exit = slideOutVertically(
            targetOffsetY = { it / 8 },
            animationSpec = SepotifyMotion.uiTween(180)
        ) + fadeOut(SepotifyMotion.uiTween(160)),
        modifier = modifier
    ) {
        if (artist != null) {
            val context = LocalContext.current
            val fallbackPrimary = artist.gradientColors.firstOrNull() ?: AccentAppleRed
            var extractedDominant by remember(artist.name, artist.coverUrl) {
                mutableStateOf(fallbackPrimary)
            }
            LaunchedEffect(artist.name, artist.coverUrl) {
                extractedDominant = fallbackPrimary
                val url = artist.coverUrl
                if (!url.isNullOrEmpty()) {
                    try {
                        val req = ImageRequest.Builder(context)
                            .data(url)
                            .allowHardware(false)
                            .size(128)
                            .build()
                        val res = context.imageLoader.execute(req)
                        if (res is SuccessResult) {
                            val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                            if (bmp != null) {
                                val palette = Palette.from(bmp).generate()
                                val rgb = palette.getVibrantColor(
                                    palette.getDominantColor(
                                        palette.getMutedColor(0x3B3B3F)
                                    )
                                )
                                extractedDominant = Color(rgb)
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
            val animatedArtistColor by animateColorAsState(
                targetValue = extractedDominant,
                animationSpec = SepotifyMotion.uiTween(380),
                label = "artist_bg_dominant"
            )

            val colors = LocalSepotifyColors.current
            val heroShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            val heroShimmerTransition = rememberInfiniteTransition(label = "artist_hero_shimmer")
            val heroShimmerScale by heroShimmerTransition.animateFloat(
                initialValue = 1.1f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(5000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hero_shimmer_scale"
            )
            val heroShimmerAlpha by heroShimmerTransition.animateFloat(
                initialValue = 0.16f,
                targetValue = 0.28f,
                animationSpec = infiniteRepeatable(
                    animation = tween(5000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hero_shimmer_alpha"
            )
            val heroDarkMid = Color(
                red = animatedArtistColor.red * 0.45f,
                green = animatedArtistColor.green * 0.45f,
                blue = animatedArtistColor.blue * 0.45f,
                alpha = 1f
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ── Dominant Color Top Hero Backdrop (Stitch Artist Detail) ──
                    item(key = "artist_hero_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(elevation = 10.dp, shape = heroShape)
                                .clip(heroShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF09090B),
                                            heroDarkMid,
                                            animatedArtistColor
                                        )
                                    )
                                )
                        ) {
                            // Animated shimmering blurred artist photo ambient layer
                            if (!artist.coverUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = artist.coverUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .graphicsLayer {
                                            scaleX = heroShimmerScale
                                            scaleY = heroShimmerScale
                                            alpha = heroShimmerAlpha
                                        }
                                        .then(
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                Modifier.blur(32.dp)
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Contextual Top Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .tactileClickable(pressedScale = 0.90f) { onDismiss() }
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowBackIosNew,
                                            contentDescription = strings.back,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // Centered Large Artist Photo
                                Box(
                                    modifier = Modifier
                                        .size(160.dp)
                                        .shadow(16.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(artist.gradientColors))
                                        .border(4.dp, Color.White.copy(alpha = 0.40f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!artist.coverUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = artist.coverUrl,
                                            contentDescription = artist.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = artist.name,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 28.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                val meta = if (artist.playCount > 0) {
                                    "${strings.tracksCount(artist.tracks.size)} • ${strings.playsUnit(artist.playCount)}"
                                } else {
                                    strings.tracksCount(artist.tracks.size)
                                }
                                Text(
                                    text = meta,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.90f)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // Play & Shuffle Pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .tactileClickable(pressedScale = 0.95f) {
                                                if (artist.tracks.isNotEmpty()) {
                                                    onPlayQueue(artist.tracks.first(), artist.tracks)
                                                    onDismiss()
                                                }
                                            }
                                            .clip(CircleShape)
                                            .background(colors.accessibleRed),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = strings.playAll,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.playAll,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .tactileClickable(pressedScale = 0.95f) {
                                                if (artist.tracks.isNotEmpty()) {
                                                    val shuffled = artist.tracks.shuffled()
                                                    onPlayQueue(shuffled.first(), shuffled)
                                                    onDismiss()
                                                }
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xA61C1C21))
                                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = strings.shuffle,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.shuffle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── Songs Section Header ──
                    item(key = "artist_songs_header") {
                        Text(
                            text = if (LocalAppLanguage.current == AppLanguage.FA) "آهنگ‌ها" else "Songs",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp)
                        )
                    }

                    items(artist.tracks, key = { "art-trk-${it.id}" }) { track ->
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            MusicRow(
                                track = track,
                                isPlaying = isPlaying,
                                isCurrent = currentTrack?.id == track.id,
                                onPlay = { selected ->
                                    onPlayQueue(selected, artist.tracks)
                                    onDismiss()
                                },
                                onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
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

/**
 * iPhone-style flush Bottom Sheet listing all artists found in local device audio.
 * Top rounded corners only, centered drag handle, tap outside or swipe down to dismiss, no X button, no dark scrim.
 */
@Composable
fun AllLocalArtistsModal(
    isOpen: Boolean,
    artists: List<ArtistSummary>,
    onDismiss: () -> Unit,
    onSelectArtist: (ArtistSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isOpen) return

    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var filterQuery by remember { mutableStateOf("") }

    val initialSlidePx = remember(density) { with(density) { 460.dp.toPx() } }
    val dismissThresholdPx = remember(density) { with(density) { 96.dp.toPx() } }
    val expandThresholdPx = remember(density) { with(density) { 56.dp.toPx() } }
    var sheetHeightPx by remember { mutableFloatStateOf(initialSlidePx) }
    val offsetY = remember { Animatable(initialSlidePx) }
    var isDismissing by remember { mutableStateOf(false) }
    var isExpandedFull by remember { mutableStateOf(false) }
    var cumulativeUpDrag by remember { mutableFloatStateOf(0f) }
    var cumulativeDownDrag by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        offsetY.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
    }

    fun dismissWithSlide() {
        if (isDismissing) return
        isDismissing = true
        scope.launch {
            offsetY.animateTo(sheetHeightPx.coerceAtLeast(initialSlidePx), animationSpec = tween(220, easing = FastOutSlowInEasing))
            onDismiss()
        }
    }

    val filteredArtists = remember(artists, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) artists else artists.filter { it.name.lowercase().contains(q) }
    }

    val smoothOutEase = remember { androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val topCornerRadius by animateDpAsState(
        targetValue = if (isExpandedFull) 0.dp else 32.dp,
        animationSpec = tween(240, easing = smoothOutEase),
        label = "artists_sheet_corner"
    )
    val sheetShape = RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius, bottomStart = 0.dp, bottomEnd = 0.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { dismissWithSlide() }
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val targetMaxHeight by animateDpAsState(
            targetValue = if (isExpandedFull) maxHeight else 560.dp,
            animationSpec = tween(250, easing = smoothOutEase),
            label = "artists_sheet_height"
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = targetMaxHeight)
                .onSizeChanged { if (it.height > 0) sheetHeightPx = it.height.toFloat() }
                .graphicsLayer { translationY = offsetY.value.coerceAtLeast(0f) }
                .clip(sheetShape)
                .background(colors.surfaceCard)
                .border(if (isExpandedFull) 0.dp else 1.dp, colors.borderMedium, sheetShape)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        if (!isDismissing) {
                            if (isExpandedFull) {
                                if (delta > 0f) {
                                    cumulativeDownDrag += delta
                                    if (cumulativeDownDrag >= expandThresholdPx) {
                                        isExpandedFull = false
                                        cumulativeDownDrag = 0f
                                    }
                                } else {
                                    cumulativeDownDrag = 0f
                                }
                            } else if (delta < 0f && offsetY.value <= 1f) {
                                cumulativeUpDrag += -delta
                                if (cumulativeUpDrag >= expandThresholdPx) {
                                    isExpandedFull = true
                                    cumulativeUpDrag = 0f
                                }
                            } else {
                                cumulativeUpDrag = 0f
                                scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtLeast(0f)) }
                            }
                        }
                    },
                    onDragStopped = { velocity ->
                        if (!isDismissing) {
                            if (isExpandedFull) {
                                if (velocity > 600f || cumulativeDownDrag >= expandThresholdPx * 0.6f) {
                                    isExpandedFull = false
                                }
                            } else if (velocity < -650f) {
                                isExpandedFull = true
                            } else if (offsetY.value > dismissThresholdPx || velocity > 800f) {
                                dismissWithSlide()
                            } else {
                                scope.launch {
                                    offsetY.animateTo(0f, animationSpec = spring(0.82f, 420f))
                                }
                            }
                        }
                        cumulativeUpDrag = 0f
                        cumulativeDownDrag = 0f
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .then(if (isExpandedFull) Modifier.statusBarsPadding() else Modifier)
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.5.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.45f))
                )
            }

            Text(
                text = strings.allLocalArtistsTitle,
                fontFamily = UbuntuFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSubtle)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (filterQuery.isEmpty()) {
                        Text(
                            text = strings.searchArtistsHint,
                            fontSize = 13.5.sp,
                            color = colors.textMuted
                        )
                    }
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        textStyle = TextStyle(
                            fontFamily = UbuntuFontFamily,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.actionBlue),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredArtists, key = { "local-art-${it.name}" }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(pressedScale = 0.98f) {
                                onSelectArtist(artist)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSubtle.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(artist.gradientColors)),
                                contentAlignment = Alignment.Center
                            ) {
                                var hasArt by remember(artist.name) { mutableStateOf(false) }
                                if (!artist.coverUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = artist.coverUrl,
                                        contentDescription = artist.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        onSuccess = { hasArt = true },
                                        onError = { hasArt = false }
                                    )
                                }
                                if (!hasArt) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = if (artist.playCount > 0) {
                                    "${strings.tracksCount(artist.tracks.size)} • ${strings.playsUnit(artist.playCount)}"
                                } else {
                                    strings.tracksCount(artist.tracks.size)
                                }
                                Text(
                                    text = subtitle,
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.actionBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
