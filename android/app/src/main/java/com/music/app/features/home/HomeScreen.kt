package com.music.app.features.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.music.app.core.designsystem.components.LiquidGlassButton
import com.music.app.core.designsystem.components.LiquidGlassPillButton
import com.music.app.core.designsystem.components.LiquidGlassVariant
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.horizontalFadingEdge
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import dev.chrisbanes.haze.HazeState

private data class ArtistSummary(
    val name: String,
    val coverUrl: String?,
    val gradientColors: List<Color>,
    val tracks: List<Track>
)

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
    playlistsMap: Map<String, List<Track>> = emptyMap(),
    userLibraries: Set<String> = emptySet(),
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    var pinnedPlaylistName by remember { mutableStateOf<String?>(null) }
    var showPinModal by remember { mutableStateOf(false) }
    var selectedArtistPopup by remember { mutableStateOf<ArtistSummary?>(null) }
    var quickPickSeed by remember { mutableIntStateOf(0) }

    val likedCount = remember(tracks) { tracks.count { it.isLiked } }
    val deviceCount = remember(tracks) {
        tracks.count { it.id.startsWith("device-") || it.url.startsWith("content://") }
    }

    // Editorial Top Picks cards (Apple Music tall showcase carousel)
    val topPicks = remember(currentTrack, recentTracks, tracks) {
        val list = mutableListOf<Track>()
        if (currentTrack != null) list.add(currentTrack)
        recentTracks.forEach { t -> if (list.none { it.id == t.id }) list.add(t) }
        tracks.forEach { t -> if (list.none { it.id == t.id }) list.add(t) }
        list.take(6)
    }

    val topArtists = remember(recentTracks, tracks) {
        val combined = (recentTracks + tracks).distinctBy { it.id }
        combined
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist }
            .entries
            .sortedByDescending { it.value.size }
            .take(10)
            .map { (artist, artistTracks) ->
                val sample = artistTracks.first()
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl,
                    gradientColors = sample.gradientColors,
                    tracks = artistTracks
                )
            }
    }

    val recentlyPlayedShelf = remember(recentTracks, tracks) {
        (if (recentTracks.isNotEmpty()) recentTracks else tracks).take(10)
    }

    val quickPicks = remember(tracks, recentTracks, quickPickSeed) {
        val recentIds = recentTracks.take(4).map { it.id }.toSet()
        val pool = tracks.filterNot { recentIds.contains(it.id) }.ifEmpty { tracks }
        if (pool.isEmpty()) emptyList()
        else {
            val offset = (quickPickSeed * 5) % pool.size
            (pool.drop(offset) + pool.take(offset)).take(5)
        }
    }

    val availablePlaylists = remember(userLibraries) { userLibraries.toList() }
    val pinnedTracks = remember(pinnedPlaylistName, playlistsMap, tracks) {
        val name = pinnedPlaylistName ?: return@remember emptyList()
        val fromMap = playlistsMap[name].orEmpty()
        if (fromMap.isNotEmpty()) fromMap
        else tracks.filter { it.collection.equals(name, ignoreCase = true) }
    }

    val topPicksState = rememberLazyListState()
    val recentlyPlayedState = rememberLazyListState()
    val artistsListState = rememberLazyListState()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 114.dp, bottom = 180.dp, start = 20.dp, end = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ── 1. Apple Music "Top Picks for You" Editorial Large Cards Carousel ──
            if (topPicks.isNotEmpty()) {
                item(key = "top_picks_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.topPicksForYou,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.4).sp
                            )

                            // Clear Liquid Glass Shuffle Button
                            LiquidGlassPillButton(
                                onClick = onShufflePlay,
                                hazeState = hazeState,
                                variant = LiquidGlassVariant.ClearGlass,
                                modifier = Modifier.height(34.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = strings.shufflePlayDesc,
                                        tint = colors.accentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.shuffle,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        LazyRow(
                            state = topPicksState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(topPicksState, fadeWidth = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(topPicks, key = { "pick-${it.id}" }, contentType = { "top_pick" }) { track ->
                                val isThisPlaying = isPlaying && currentTrack?.id == track.id
                                val cardShape = RoundedCornerShape(18.dp)
                                val topTint = track.gradientColors.firstOrNull() ?: colors.accentPrimary
                                val bottomTint = track.gradientColors.lastOrNull() ?: Color(0xFF141418)

                                Box(
                                    modifier = Modifier
                                        .width(246.dp)
                                        .height(292.dp)
                                        .tactileClickable(pressedScale = 0.975f) {
                                            onPlayQueue(track, topPicks)
                                        }
                                        .clip(cardShape)
                                        .background(Brush.verticalGradient(listOf(topTint, bottomTint)))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), cardShape)
                                ) {
                                    if (!track.coverUrl.isNullOrEmpty()) {
                                        AsyncImage(
                                            model = track.coverUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    // Apple Music editorial scrim: crisp top eyebrow + rich tinted lower plate
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.0f to Color.Black.copy(alpha = 0.42f),
                                                    0.26f to Color.Transparent,
                                                    0.56f to Color.Black.copy(alpha = 0.28f),
                                                    0.82f to Color.Black.copy(alpha = 0.78f),
                                                    1.0f to Color.Black.copy(alpha = 0.92f)
                                                )
                                            )
                                    )

                                    // Top badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(14.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isThisPlaying) strings.nowPlayingBadge else strings.onRotationBadge,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            letterSpacing = 0.3.sp
                                        )
                                    }

                                    // Clear Liquid Glass Play Button in corner
                                    LiquidGlassButton(
                                        onClick = { onPlayQueue(track, topPicks) },
                                        size = 42.dp,
                                        hazeState = null,
                                        variant = LiquidGlassVariant.ClearGlass,
                                        icon = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        iconSize = 22.dp,
                                        tint = Color.White,
                                        contentDescription = strings.playFeaturedDesc,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(14.dp)
                                    )

                                    // Editorial bottom caption
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 16.dp, bottom = 16.dp, end = 66.dp)
                                    ) {
                                        Text(
                                            text = track.title,
                                            fontFamily = UbuntuFontFamily,
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            lineHeight = 22.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = track.artist,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. Quick Access Bento (Favorites & Device Music) + Pinned Playlist ──
            item(key = "quick_access_and_pin") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val cardShape = RoundedCornerShape(16.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(pressedScale = 0.965f) { onOpenLiked() }
                                .clip(cardShape)
                                .background(colors.surfaceCard)
                                .border(0.6.dp, colors.borderSubtle, cardShape)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = strings.likedSongsDesc,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.liked,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = strings.songsCount(likedCount),
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(pressedScale = 0.965f) { onOpenDevice() }
                                .clip(cardShape)
                                .background(colors.surfaceCard)
                                .border(0.6.dp, colors.borderSubtle, cardShape)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentMint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = strings.deviceAudioDesc,
                                    tint = colors.accentMintText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.device,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = strings.filesCount(deviceCount),
                                    fontSize = 11.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    // Pin Playlist to Home (Apple Music iOS 26 Pinning)
                    Box {
                        AnimatedVisibility(
                            visible = pinnedPlaylistName == null,
                            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)),
                            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_PRESS))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClickable(pressedScale = 0.98f) { showPinModal = true }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceCard)
                                    .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                        tint = colors.accentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.pinPlaylistToHome,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = strings.choose,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accentPrimary
                                )
                            }
                        }

                        AnimatedVisibility(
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
                                    .background(colors.surfaceCard)
                                    .border(0.8.dp, AccentGold.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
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
                                            .size(34.dp)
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
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(pinnedTracks.size),
                                            fontSize = 11.sp,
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
                                            modifier = Modifier.size(16.dp)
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

            // ── 3. Apple Music "Recently Played" Square Album Carousel ──
            if (recentlyPlayedShelf.isNotEmpty()) {
                item(key = "recently_played_shelf") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.recentlyPlayed,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.4).sp
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        val albumShape = remember { RoundedCornerShape(14.dp) }
                        LazyRow(
                            state = recentlyPlayedState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(recentlyPlayedState, fadeWidth = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recentlyPlayedShelf, key = { "recent-card-${it.id}" }, contentType = { "recent_album" }) { track ->
                                val isCurrentAlbum = currentTrack?.id == track.id
                                Column(
                                    modifier = Modifier
                                        .width(152.dp)
                                        .tactileClickable(pressedScale = 0.96f) {
                                            onPlayQueue(track, recentlyPlayedShelf)
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(152.dp)
                                            .clip(albumShape)
                                            .background(Brush.linearGradient(track.gradientColors))
                                            .border(
                                                width = if (isCurrentAlbum) 1.5.dp else 0.5.dp,
                                                color = if (isCurrentAlbum) colors.accentPrimary else colors.borderSubtle,
                                                shape = albumShape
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
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = track.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isCurrentAlbum) colors.accentPrimary else colors.textPrimary,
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

            // ── 4. Top Artists Circular Portrait Carousel ──
            if (topArtists.isNotEmpty()) {
                item(key = "top_artists_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.topArtists,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            letterSpacing = (-0.4).sp
                        )

                        LazyRow(
                            state = artistsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(artistsListState, fadeWidth = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(topArtists, key = { "artist-${it.name}" }, contentType = { "artist" }) { artist ->
                                Column(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .tactileClickable(pressedScale = 0.94f) {
                                            selectedArtistPopup = artist
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(artist.gradientColors))
                                            .border(0.6.dp, colors.borderMedium, CircleShape),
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
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    Text(
                                        text = artist.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 5. Quick Picks List (Clean Apple Music Track List) ──
            if (quickPicks.isNotEmpty()) {
                item(key = "quick_picks_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.quickPicks,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            letterSpacing = (-0.4).sp
                        )

                        LiquidGlassPillButton(
                            onClick = { quickPickSeed++ },
                            hazeState = hazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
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
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }

                items(quickPicks, key = { "pick-row-${it.id}" }, contentType = { "music_row" }) { track ->
                    MusicRow(
                        track = track,
                        isPlaying = isPlaying,
                        isCurrent = currentTrack?.id == track.id,
                        onPlay = { onPlayQueue(it, quickPicks) },
                        onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                        onToggleDownload = onToggleDownload,
                        onMoreClick = onAddToPlaylist,
                        modifier = Modifier.animateItem()
                    )
                }
            } else if (tracks.isEmpty()) {
                item(key = "empty_home") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceCard)
                            .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.noRecentlyPlayedYet,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        // ── Pin Playlist Modal ──
        AnimatedVisibility(
            visible = showPinModal,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showPinModal = false },
                contentAlignment = Alignment.Center
            ) {
                val modalShape = RoundedCornerShape(26.dp)
                Column(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = scaleIn(0.94f, TransformOrigin.Center, SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)),
                            exit = scaleOut(0.96f, TransformOrigin.Center, SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
                        )
                        .width(320.dp)
                        .shadow(24.dp, modalShape)
                        .clip(modalShape)
                        .background(colors.surfaceCard)
                        .border(0.8.dp, colors.borderMedium, modalShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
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
                                .size(30.dp)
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

                    if (availablePlaylists.isEmpty()) {
                        Text(
                            text = strings.noPlaylistsSubtitle,
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(availablePlaylists, key = { it }) { plName ->
                                val isPicked = pinnedPlaylistName == plName
                                val count = playlistsMap[plName]?.size ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tactileClickable(pressedScale = 0.97f) {
                                            pinnedPlaylistName = plName
                                            showPinModal = false
                                        }
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isPicked) colors.accentPrimary.copy(alpha = 0.16f) else colors.surfaceSubtle)
                                        .border(
                                            0.8.dp,
                                            if (isPicked) colors.accentPrimary.copy(alpha = 0.45f) else colors.borderSubtle,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = plName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(count),
                                            fontSize = 11.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                    if (isPicked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = strings.selectedDesc,
                                            tint = colors.accentPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Artist Quick Sheet Modal ──
        AnimatedVisibility(
            visible = selectedArtistPopup != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val artist = selectedArtistPopup
            if (artist != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.70f else 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedArtistPopup = null },
                    contentAlignment = Alignment.Center
                ) {
                    val modalShape = RoundedCornerShape(26.dp)
                    Column(
                        modifier = Modifier
                            .animateEnterExit(
                                enter = scaleIn(0.94f, TransformOrigin.Center, SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)),
                                exit = scaleOut(0.96f, TransformOrigin.Center, SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
                            )
                            .width(340.dp)
                            .shadow(28.dp, modalShape)
                            .clip(modalShape)
                            .background(colors.surfaceCard)
                            .border(0.8.dp, colors.borderMedium, modalShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(artist.gradientColors)),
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
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.tracksCount(artist.tracks.size),
                                        fontSize = 12.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { selectedArtistPopup = null },
                                modifier = Modifier
                                    .size(30.dp)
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactileClickable(pressedScale = 0.96f) {
                                    val first = artist.tracks.firstOrNull()
                                    if (first != null) {
                                        onPlayQueue(first, artist.tracks)
                                        selectedArtistPopup = null
                                    }
                                }
                                .clip(CircleShape)
                                .background(colors.accentPrimary)
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = strings.playAll,
                                tint = colors.onAccentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.playAll,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onAccentPrimary
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.heightIn(max = 260.dp)
                        ) {
                            items(artist.tracks, key = { "artist-track-${it.id}" }) { trk ->
                                MusicRow(
                                    track = trk,
                                    isPlaying = isPlaying,
                                    isCurrent = currentTrack?.id == trk.id,
                                    onPlay = {
                                        onPlayQueue(it, artist.tracks)
                                        selectedArtistPopup = null
                                    },
                                    onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                                    onMoreClick = onAddToPlaylist
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
