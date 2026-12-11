package com.music.app.features.home

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.GradientAubergine
import com.music.app.core.designsystem.theme.GradientBurgundy
import com.music.app.core.designsystem.theme.GradientCoral
import com.music.app.core.designsystem.theme.GradientCrimson
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.GradientPink
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.SurfaceNearBlack
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.horizontalFadingEdge
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.SAMPLE_PLAYLISTS
import com.music.app.core.model.Track
import java.util.Calendar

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
    recentTracks: List<Track>,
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
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    var sortMode by remember { mutableStateOf("recent") }
    var showSortMenu by remember { mutableStateOf(false) }
    var pinnedPlaylistName by remember { mutableStateOf<String?>(null) }
    var showPinModal by remember { mutableStateOf(false) }
    var showAllLocalArtists by remember { mutableStateOf(false) }
    var selectedArtistPopup by remember { mutableStateOf<ArtistSummary?>(null) }
    var quickPickSeed by remember { mutableIntStateOf(0) }

    val greetingText = remember(strings) {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> strings.goodMorning
            in 12..16 -> strings.goodAfternoon
            in 17..21 -> strings.goodEvening
            else -> strings.lateNight
        }
    }

    val featuredTrack = currentTrack ?: recentTracks.firstOrNull() ?: tracks.firstOrNull()
    val likedTracks = remember(tracks) { tracks.filter { it.isLiked } }
    val likedCount = likedTracks.size
    val deviceCount = remember(tracks) {
        tracks.count { it.id.startsWith("device-") || it.url.startsWith("content://") }
    }

    val topArtists = remember(recentTracks, tracks, artistPlayCounts) {
        val combined = (recentTracks + tracks).distinctBy { it.id }
        combined
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist.trim() }
            .entries
            .map { (artist, artistTracks) ->
                val plays = artistPlayCounts[artist.lowercase()] ?: 0
                val sample = artistTracks.first()
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl,
                    gradientColors = sample.gradientColors,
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
        tracks
            .filter {
                (it.id.startsWith("device-") || it.url.startsWith("content://") || it.isDownloaded) &&
                    it.artist.isNotBlank() &&
                    !it.artist.equals("Local Device", ignoreCase = true)
            }
            .groupBy { it.artist.trim() }
            .entries
            .map { (artist, artistTracks) ->
                val plays = artistPlayCounts[artist.lowercase()] ?: 0
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl,
                    gradientColors = artistTracks.first().gradientColors,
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

    val quickPicks = remember(tracks, recentTracks, quickPickSeed) {
        val recentIds = recentTracks.take(4).map { it.id }.toSet()
        val pool = tracks.filterNot { recentIds.contains(it.id) }.ifEmpty { tracks }
        if (pool.isEmpty()) emptyList()
        else {
            val offset = (quickPickSeed * 4) % pool.size
            (pool.drop(offset) + pool.take(offset)).take(4)
        }
    }

    val availablePlaylists = remember(userLibraries) {
        if (userLibraries.isEmpty()) SAMPLE_PLAYLISTS.map { it.name } else userLibraries.toList()
    }
    val pinnedTracks = remember(pinnedPlaylistName, playlistsMap, tracks) {
        val name = pinnedPlaylistName ?: return@remember emptyList()
        val fromMap = playlistsMap[name].orEmpty()
        if (fromMap.isNotEmpty()) fromMap
        else tracks.filter { it.collection.equals(name, ignoreCase = true) }
    }

    val filteredRecentTracks = remember(recentTracks, sortMode) {
        val source = if (sortMode == "popular") {
            recentTracks.sortedByDescending { it.duration }
        } else {
            recentTracks
        }
        source.take(4)
    }

    val homeListState = rememberLazyListState()
    val topPicksListState = rememberLazyListState()
    val recentlyTilesListState = rememberLazyListState()
    val artistsListState = rememberLazyListState()

    val topContentInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp

    androidx.compose.runtime.LaunchedEffect(Unit) {
        homeListState.scrollToItem(0, 0)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = homeListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topContentInset, bottom = 182.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ── 0. Chromatic Radial Hero Band (`hero-gradient-band` from apple-music.design.md) ──
            item(key = "apple_hero_band") {
                val heroShape = RoundedCornerShape(18.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(heroShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    AccentAppleRed,
                                    GradientCrimson,
                                    GradientPink,
                                    GradientMagenta,
                                    GradientAubergine
                                ),
                                center = Offset(140f, 110f),
                                radius = 980f
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.heroBandEyebrow,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.84f),
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = strings.heroBandHeadline,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 32.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    letterSpacing = (-0.6).sp
                                )
                                Text(
                                    text = if (featuredTrack != null) {
                                        "${featuredTrack.title} • ${featuredTrack.artist}"
                                    } else {
                                        strings.heroBandSubcopy
                                    },
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (featuredTrack != null) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .tactileClickable(pressedScale = 0.95f) {
                                            onPlayTrack(featuredTrack)
                                        }
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(featuredTrack.gradientColors)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    var hasHeroArt by remember(featuredTrack.id) { mutableStateOf(false) }
                                    if (!featuredTrack.coverUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = featuredTrack.coverUrl,
                                            contentDescription = featuredTrack.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            onSuccess = { hasHeroArt = true },
                                            onError = { hasHeroArt = false }
                                        )
                                    }
                                    if (!hasHeroArt) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Action Blue Primary Pill CTA (`#0066cc`)
                            Row(
                                modifier = Modifier
                                    .tactileClickable(pressedScale = 0.95f) {
                                        if (featuredTrack != null) onPlayTrack(featuredTrack) else onShufflePlay()
                                    }
                                    .clip(CircleShape)
                                    .background(Color(0xFF0066CC))
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = strings.listenNowCta,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.listenNowCta,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    letterSpacing = (-0.2).sp
                                )
                            }

                            // Ghost Secondary Pill CTA
                            Row(
                                modifier = Modifier
                                    .tactileClickable(pressedScale = 0.95f) { onShufflePlay() }
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = strings.shufflePlayDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.shuffle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // ── 1. Top Picks for You (Apple Music iOS 26 Portrait Highlight Cards) ──
            item(key = "top_picks_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.topPicksForYou,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.3).sp
                            )
                            Text(
                                text = "$greetingText • ${strings.tracksInLibrary(tracks.size)}",
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .tactileClickable(pressedScale = 0.94f) { onShufflePlay() }
                                .clip(CircleShape)
                                .background(colors.accentPrimary.copy(alpha = 0.14f))
                                .border(1.dp, colors.accentPrimary.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = strings.shufflePlayDesc,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.shuffle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentPrimary
                            )
                        }
                    }

                    val heroCardShape = RoundedCornerShape(18.dp)
                    LazyRow(
                        state = topPicksListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(topPicksListState, fadeWidth = 20.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Card A: Framed Charcoal "Favourite Songs" Card (Mobbin Highlight #1 Left Card)
                        item(key = "pick_favourite_songs") {
                            Column(
                                modifier = Modifier
                                    .width(216.dp)
                                    .height(296.dp)
                                    .tactileClickable(pressedScale = 0.97f) {
                                        if (likedTracks.isNotEmpty()) {
                                            onPlayQueue(likedTracks.first(), likedTracks)
                                        } else {
                                            onOpenLiked()
                                        }
                                    }
                                    .clip(heroCardShape)
                                    .background(Color(0xFF1D1D1F))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), heroCardShape)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Inset parchment square with Music Red star (`apple-music.design.md`)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF5F5F7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = strings.favouriteSongsCardTitle,
                                        tint = AccentAppleRed,
                                        modifier = Modifier.size(92.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = strings.madeByYou,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.62f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = strings.favouriteSongsCardTitle,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.favouriteSongsCardDesc,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        color = Color.White.copy(alpha = 0.72f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Card B: Full-Bleed Vibrant Warm Gradient Featured Card (Mobbin Highlight #1 Right Card)
                        item(key = "pick_discovery_station") {
                            Box(
                                modifier = Modifier
                                    .width(216.dp)
                                    .height(296.dp)
                                    .tactileClickable(pressedScale = 0.97f) {
                                        if (featuredTrack != null) {
                                            onPlayTrack(featuredTrack)
                                        } else {
                                            onShufflePlay()
                                        }
                                    }
                                    .clip(heroCardShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                AccentAppleRed,
                                                GradientCrimson,
                                                GradientPink,
                                                GradientMagenta,
                                                GradientAubergine
                                            ),
                                            center = Offset(110f, 90f),
                                            radius = 820f
                                        )
                                    )
                            ) {
                                if (!featuredTrack?.coverUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = featuredTrack?.coverUrl,
                                        contentDescription = featuredTrack?.title,
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.55f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color.Transparent,
                                                0.45f to Color.Black.copy(alpha = 0.15f),
                                                1f to Color.Black.copy(alpha = 0.80f)
                                            )
                                        )
                                )

                                // Top status badge
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(14.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isPlaying) AccentMint else AccentGold)
                                    )
                                    Text(
                                        text = if (isPlaying && currentTrack != null) strings.nowPlayingBadge else strings.onRotationBadge,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }

                                // Bottom editorial caption
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = strings.madeForYou,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = featuredTrack?.title ?: strings.discoveryMixTitle,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = featuredTrack?.artist ?: strings.discoveryMixDesc,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        color = Color.White.copy(alpha = 0.80f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Card C: Replay Highlights Ambient Card (leads straight to Apple Music Replay screen)
                        item(key = "pick_replay_card") {
                            Box(
                                modifier = Modifier
                                    .width(216.dp)
                                    .height(296.dp)
                                    .tactileClickable(pressedScale = 0.97f) { onOpenReplay() }
                                    .clip(heroCardShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                SurfaceNearBlack,
                                                GradientAubergine,
                                                GradientBurgundy,
                                                GradientCoral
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
                                                1f to Color.Black.copy(alpha = 0.72f)
                                            )
                                        )
                                )

                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.replayTitle,
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .align(Alignment.Center)
                                        .offset(y = (-24).dp)
                                )

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = strings.replayPill,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White.copy(alpha = 0.80f)
                                    )
                                    Text(
                                        text = strings.replayTitle,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = strings.recentMixDesc,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        color = Color.White.copy(alpha = 0.80f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Recently Played > Horizontal Square Artwork Strip (Mobbin Highlight #1 Bottom Row) ──
            if (tracks.isNotEmpty() || recentTracks.isNotEmpty()) {
                item(key = "recently_played_tiles") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentlyPlayed,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val stripTracks = remember(recentTracks, tracks) {
                            (if (recentTracks.isNotEmpty()) recentTracks else tracks).take(10)
                        }
                        val tileShape = remember { RoundedCornerShape(10.dp) }
                        LazyRow(
                            state = recentlyTilesListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(recentlyTilesListState, fadeWidth = 20.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(stripTracks, key = { "tile-${it.id}" }, contentType = { "tile" }) { track ->
                                val isCurrentTile = currentTrack?.id == track.id
                                Column(
                                    modifier = Modifier
                                        .width(132.dp)
                                        .tactileClickable(pressedScale = 0.96f) {
                                            onPlayQueue(track, stripTracks)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(132.dp)
                                            .clip(tileShape)
                                            .background(Brush.linearGradient(track.gradientColors))
                                            .border(
                                                width = if (isCurrentTile) 2.dp else 0.5.dp,
                                                color = if (isCurrentTile) colors.accentPrimary else colors.borderSubtle,
                                                shape = tileShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        var hasImg by remember(track.id) { mutableStateOf(false) }

                                        if (!track.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = track.coverUrl,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                                onSuccess = { hasImg = true },
                                                onError = { hasImg = false }
                                            )
                                        }

                                        if (!hasImg) {
                                            Icon(
                                                imageVector = Icons.Outlined.Album,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(7.dp))

                                    Text(
                                        text = track.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isCurrentTile) colors.accentPrimary else colors.textPrimary,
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
                        }
                    }
                }
            }

            // ── 3. Parchment Plan-Card Quick Access Row (10dp Hairline Cards + Action Blue Pill CTAs) ──
            item(key = "quick_access_and_pin") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (colors.isDark) Color(0xFF0A0A0C) else Color(0xFFF5F5F7))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cardBg = if (colors.isDark) Color(0xFF1D1D1F) else Color.White
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(pressedScale = 0.96f) { onOpenLiked() }
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardBg)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.favouritesEyebrow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    letterSpacing = 0.5.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = strings.likedSongsDesc,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = strings.liked,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1
                            )
                            Text(
                                text = strings.songsCount(likedCount),
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, colors.actionBlue, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = strings.openLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.actionBlue
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(pressedScale = 0.96f) { onOpenDevice() }
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardBg)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.deviceEyebrow,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    letterSpacing = 0.5.sp
                                )
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = strings.deviceAudioDesc,
                                    tint = colors.accentMintText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = strings.device,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1
                            )
                            Text(
                                text = strings.filesCount(deviceCount),
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, colors.actionBlue, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = strings.openLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.actionBlue
                                )
                            }
                        }
                    }

                    // Pin Playlist Selector Card
                    Box {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = pinnedPlaylistName == null,
                            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)),
                            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_PRESS))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClickable(pressedScale = 0.98f) { showPinModal = true }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cardBg)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = strings.pinPlaylistTitle,
                                        tint = AccentGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.pinPlaylistToHome,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = strings.choose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.actionBlue
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = pinnedPlaylistName != null,
                            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)) +
                                expandVertically(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
                            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)) +
                                shrinkVertically(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClickable(pressedScale = 0.98f) {
                                        val first = pinnedTracks.firstOrNull() ?: tracks.firstOrNull()
                                        if (first != null) onPlayQueue(first, pinnedTracks.ifEmpty { tracks })
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceSubtle)
                                    .border(1.dp, colors.accentPrimary.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(AccentGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PushPin,
                                            contentDescription = strings.pinnedDesc,
                                            tint = AccentGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = pinnedPlaylistName ?: "",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(pinnedTracks.size),
                                            fontSize = 11.5.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { pinnedPlaylistName = null },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.unpinDesc,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(colors.accentPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = strings.playPinnedDesc,
                                            tint = colors.onAccentPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 4. Your Top Artists > (Opens Apple Music Artist Sheet!) ──
            if (topArtists.isNotEmpty()) {
                item(key = "top_artists_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = strings.topArtists,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 20.sp,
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

                            if (allLocalArtists.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) { showAllLocalArtists = true }
                                        .clip(CircleShape)
                                        .border(1.dp, colors.actionBlue.copy(alpha = 0.7f), CircleShape)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${strings.localArtistsButton} (${allLocalArtists.size})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.actionBlue
                                    )
                                }
                            }
                        }

                        LazyRow(
                            state = artistsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(artistsListState, fadeWidth = 20.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(topArtists, key = { "artist-${it.name}" }, contentType = { "artist" }) { artist ->
                                Column(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .tactileClickable(pressedScale = 0.94f) {
                                            if (onOpenArtist != null) {
                                                onOpenArtist(artist)
                                            } else {
                                                selectedArtistPopup = artist
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(artist.gradientColors))
                                            .border(0.5.dp, colors.borderMedium, CircleShape),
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
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = artist.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    if (artist.playCount > 0) {
                                        Text(
                                            text = strings.playsUnit(artist.playCount),
                                            fontSize = 10.5.sp,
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

            // ── 5. Recently Played Track Rows (Max 4) ──
            item(key = "songs_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.recentlyPlayed,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${filteredRecentTracks.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Box {
                        val sortMenuState = rememberGlassMenuState()
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(0.5.dp, colors.borderSubtle, CircleShape)
                                .clickable { sortMenuState.toggle() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = strings.sortDesc,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (sortMode == "popular") strings.sortDuration else strings.sortRecent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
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
                item(key = "empty_tracks") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceCard)
                            .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.noRecentlyPlayedYet,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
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
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .size(46.dp)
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
                                        fontSize = 13.sp,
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

            // ── 6. Quick Picks (4 Tracks + Mix Refresh) ──
            if (quickPicks.isNotEmpty()) {
                item(key = "quick_picks_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.quickPicks,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        Row(
                            modifier = Modifier
                                .tactileClickable(pressedScale = 0.94f) { quickPickSeed++ }
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(0.5.dp, colors.borderSubtle, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.refreshPicksDesc,
                                tint = colors.accentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.mix,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                items(quickPicks, key = { "pick-${it.id}" }, contentType = { "music_row" }) { track ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        MusicRow(
                            track = track,
                            isPlaying = isPlaying,
                            isCurrent = currentTrack?.id == track.id,
                            onPlay = { selected -> onPlayQueue(selected, quickPicks) },
                            onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                            onToggleDownload = onToggleDownload,
                            onMoreClick = onAddToPlaylist,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }

            // ── 7. Chromatic Editorial Discovery & Replay Bands (`discovery-panel` & `karaoke-band`) ──
            item(key = "apple_editorial_panels") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Rose Pink Discovery Panel (#E83273) with 4-tile rounded artwork mosaic
                    val mosaicTracks = remember(quickPicks, tracks) {
                        (quickPicks + tracks).distinctBy { it.id }.take(4)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(pressedScale = 0.98f) {
                                if (mosaicTracks.isNotEmpty()) onPlayQueue(mosaicTracks.first(), mosaicTracks)
                                else onShufflePlay()
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .background(GradientPink)
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.discoveryPanelHeadline,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1D1D1F),
                            letterSpacing = (-0.4).sp
                        )

                        if (mosaicTracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                mosaicTracks.forEach { t ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Brush.linearGradient(t.gradientColors)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        var hasThumb by remember(t.id) { mutableStateOf(false) }
                                        if (!t.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = t.coverUrl,
                                                contentDescription = t.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                                onSuccess = { hasThumb = true },
                                                onError = { hasThumb = false }
                                            )
                                        }
                                        if (!hasThumb) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.88f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1D1D1F))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = strings.playAll,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = strings.playAll,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    // Music Red Highlights Band (#FA243C -> Replay)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(pressedScale = 0.98f) { onOpenReplay() }
                            .clip(RoundedCornerShape(18.dp))
                            .background(AccentAppleRed)
                            .padding(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.singBandEyebrow,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = strings.singBandHeadline,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                letterSpacing = (-0.3).sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = strings.replayPill,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1D1D1F)
                            )
                        }
                    }
                }
            }
        }

        // ── Custom Pin Playlist Modal ──
        AnimatedVisibility(
            visible = showPinModal,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.38f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showPinModal = false },
                contentAlignment = Alignment.Center
            ) {
                val modalShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.94f,
                                transformOrigin = TransformOrigin.Center,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)
                            ),
                            exit = scaleOut(
                                targetScale = 0.96f,
                                transformOrigin = TransformOrigin.Center,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                            )
                        )
                        .width(320.dp)
                        .shadow(24.dp, modalShape)
                        .clip(modalShape)
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderMedium, modalShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = strings.pinPlaylistTitle,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = strings.pinPlaylistSubtitle,
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = { showPinModal = false },
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    availablePlaylists.forEach { name ->
                        val isSelected = pinnedPlaylistName == name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileClickable(pressedScale = 0.97f) {
                                    pinnedPlaylistName = name
                                    showPinModal = false
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.accentPrimary.copy(alpha = 0.14f) else colors.surfaceSubtle)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.accentPrimary.copy(alpha = 0.45f) else colors.borderSubtle,
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.accentPrimary else colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = strings.selectedDesc,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Apple Music Artist / Set List Frosted Dark Sheet (fallback if not hoisted) ──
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
                val totalMinutes = remember(artist) {
                    (artist.tracks.sumOf { it.duration.coerceAtLeast(180) } / 60).coerceAtLeast(1)
                }

                // Extract dominant color from artist's profile photo (`artist.coverUrl`)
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    animatedArtistColor.copy(alpha = 0.94f),
                                    Color(
                                        red = animatedArtistColor.red * 0.42f,
                                        green = animatedArtistColor.green * 0.42f,
                                        blue = animatedArtistColor.blue * 0.42f,
                                        alpha = 0.98f
                                    ),
                                    Color(0xFF101014)
                                )
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    ShimmerAuroraBackground(primaryTint = animatedArtistColor)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp, start = 20.dp, end = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // Top Back Circle & Shuffle Circle
                        item(key = "artist_sheet_topbar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .tactileClickable(pressedScale = 0.90f) { onDismiss() }
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBackIosNew,
                                        contentDescription = strings.back,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .tactileClickable(pressedScale = 0.90f) {
                                            val shuffled = artist.tracks.shuffled()
                                            onPlayQueue(shuffled.first(), shuffled)
                                            onDismiss()
                                        }
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = strings.shuffle,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Centered Artist Portrait + Overlapping Badge + Bold Artist Heading + Pill CTAs
                        item(key = "artist_sheet_hero") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    Box(
                                        modifier = Modifier
                                            .size(134.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(artist.gradientColors))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.24f), CircleShape),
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
                                                modifier = Modifier.size(48.dp)
                                            )
                                        }
                                    }

                                    // Overlapping dark pill badge (mirrors Sep 30 badge on Mobbin Highlight #2)
                                    Column(
                                        modifier = Modifier
                                            .offset(x = 4.dp, y = 4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF141416))
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${artist.tracks.size}",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Text(
                                    text = artist.name,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Side-by-side Pill CTAs (Play All & Shuffle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayQueue(artist.tracks.first(), artist.tracks)
                                                onDismiss()
                                            }
                                            .clip(CircleShape)
                                            .background(LocalSepotifyColors.current.accessibleRed),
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
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                val shuffled = artist.tracks.shuffled()
                                                onPlayQueue(shuffled.first(), shuffled)
                                                onDismiss()
                                            }
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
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
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // Grouped Glass Metadata Card (with hairline divider matching Highlight #2)
                        item(key = "artist_metadata_card") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = strings.artistCollectionSubtitle(artist.tracks.size),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = strings.artistSetList,
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.65f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryMusic,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = Color.White.copy(alpha = 0.14f)
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = strings.minsUnit(totalMinutes),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = artist.tracks.firstOrNull()?.album?.ifEmpty { artist.name } ?: artist.name,
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Artist Set List Header
                        item(key = "artist_setlist_header") {
                            Text(
                                text = strings.artistSetList,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        items(artist.tracks, key = { "popup-${it.id}" }) { track ->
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

@Composable
fun AllLocalArtistsModal(
    isOpen: Boolean,
    artists: List<ArtistSummary>,
    onDismiss: () -> Unit,
    onSelectArtist: (ArtistSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    var filterQuery by remember { mutableStateOf("") }

    val filteredArtists = remember(artists, filterQuery) {
        if (filterQuery.isBlank()) artists
        else {
            val q = filterQuery.trim().lowercase()
            artists.filter { it.name.lowercase().contains(q) }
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
            animationSpec = SepotifyMotion.uiTween(180)
        ) + fadeOut(SepotifyMotion.uiTween(160)),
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp, start = 20.dp, end = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "local_artists_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .tactileClickable(pressedScale = 0.90f) { onDismiss() }
                                        .clip(CircleShape)
                                        .background(colors.surfaceCard)
                                        .border(1.dp, colors.borderSubtle, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowBackIosNew,
                                        contentDescription = strings.back,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = strings.allLocalArtistsTitle,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Text(
                                        text = "${filteredArtists.size} / ${artists.size}",
                                        fontSize = 12.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        // Filter artists input
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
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
                            if (filterQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { filterQuery = "" },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.clearDesc,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                items(filteredArtists, key = { "local-art-${it.name}" }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactileClickable(pressedScale = 0.98f) { onSelectArtist(artist) }
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (colors.isDark) Color(0xFF1D1D1F) else Color.White)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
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
                                    .size(48.dp)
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
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    fontSize = 15.sp,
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
