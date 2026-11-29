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
import androidx.compose.material.icons.automirrored.filled.Sort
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.horizontalFadingEdge
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.SAMPLE_PLAYLISTS
import com.music.app.core.model.Track
import java.util.Calendar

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
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    var sortMode by remember { mutableStateOf("recent") }
    var showSortMenu by remember { mutableStateOf(false) }
    var pinnedPlaylistName by remember { mutableStateOf<String?>(null) }
    var showPinModal by remember { mutableStateOf(false) }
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
    val likedCount = remember(tracks) { tracks.count { it.isLiked } }
    val deviceCount = remember(tracks) {
        tracks.count { it.id.startsWith("device-") || it.url.startsWith("content://") }
    }

    val topArtists = remember(recentTracks, tracks) {
        val combined = (recentTracks + tracks).distinctBy { it.id }
        combined
            .filter { it.artist.isNotBlank() && !it.artist.equals("Local Device", ignoreCase = true) }
            .groupBy { it.artist }
            .entries
            .sortedByDescending { it.value.size }
            .take(8)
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
        userLibraries.toList()
    }
    val pinnedTracks = remember(pinnedPlaylistName, playlistsMap, tracks) {
        val name = pinnedPlaylistName ?: return@remember emptyList()
        val fromMap = playlistsMap[name].orEmpty()
        if (fromMap.isNotEmpty()) fromMap
        else tracks.filter { it.collection.equals(name, ignoreCase = true) }
    }

    val filteredRecentTracks = remember(recentTracks, sortMode) {
        val list = if (sortMode == "popular") {
            recentTracks.sortedByDescending { it.duration }
        } else {
            recentTracks
        }
        list.take(4)
    }

    val artistsListState = rememberLazyListState()
    val albumsListState = rememberLazyListState()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 128.dp, bottom = 184.dp, start = 16.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // ── 1. Greeting Header + Shuffle Play ──
            item(key = "greeting_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = greetingText,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.tracksInLibrary(tracks.size),
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .tactileClickable(pressedScale = 0.94f) { onShufflePlay() }
                            .clip(CircleShape)
                            .background(colors.accentPrimary)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = strings.shufflePlayDesc,
                            tint = colors.onAccentPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.shuffle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onAccentPrimary
                        )
                    }
                }
            }

            // ── 2. Editorial Featured Hero Card ──
            if (featuredTrack != null) {
                item(key = "hero_card") {
                    val heroShape = RoundedCornerShape(24.dp)
                    val isFeaturedPlaying = isPlaying && currentTrack?.id == featuredTrack.id

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .tactileClickable(pressedScale = 0.98f) { onPlayTrack(featuredTrack) }
                            .clip(heroShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF28101A), Color(0xFF1A1423), colors.surfaceCard)
                                )
                            )
                            .border(1.dp, colors.borderMedium, heroShape)
                    ) {
                        if (!featuredTrack.coverUrl.isNullOrEmpty()) {
                            AsyncImage(
                                model = featuredTrack.coverUrl,
                                contentDescription = featuredTrack.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.15f),
                                            Color.Black.copy(alpha = 0.45f),
                                            Color(0xFF09090B).copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isFeaturedPlaying) colors.accentPrimary else AccentGold)
                                )
                                Text(
                                    text = if (isFeaturedPlaying) strings.nowPlayingBadge else strings.onRotationBadge,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .size(44.dp)
                                .tactileClickable(pressedScale = 0.92f) { onPlayTrack(featuredTrack) }
                                .clip(CircleShape)
                                .background(colors.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFeaturedPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = strings.playFeaturedDesc,
                                tint = colors.onAccentPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 16.dp, end = 72.dp)
                        ) {
                            Text(
                                text = featuredTrack.title,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = featuredTrack.artist,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // ── 3. Quick Access Bento (Liked & Device) + Pinned Playlist ──
            item(key = "quick_access_and_pin") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .tactileClickable(pressedScale = 0.96f) { onOpenLiked() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.accentPrimary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = strings.likedSongsDesc,
                                    tint = colors.accentPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.liked,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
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
                                .tactileClickable(pressedScale = 0.96f) { onOpenDevice() }
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentMint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = strings.deviceAudioDesc,
                                    tint = colors.accentMintText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.device,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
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

                    // Pin Playlist Selector Card (opens custom modal instead of ugly DropdownMenu)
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceCard)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = strings.choose,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accentPrimary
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surfaceSubtle)
                                    .border(1.dp, AccentGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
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
                                            .clip(RoundedCornerShape(10.dp))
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
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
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

            // ── 4. Top Artists Carousel (Scroll-aware Fade Out + Popup on Tap) ──
            if (topArtists.isNotEmpty()) {
                item(key = "top_artists_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.topArtists,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        LazyRow(
                            state = artistsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(artistsListState, fadeWidth = 24.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(topArtists, key = { "artist-${it.name}" }, contentType = { "artist" }) { artist ->
                                Column(
                                    modifier = Modifier
                                        .width(76.dp)
                                        .tactileClickable(pressedScale = 0.94f) {
                                            selectedArtistPopup = artist
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(artist.gradientColors))
                                            .border(1.dp, colors.borderMedium, CircleShape),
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
                                        fontSize = 11.sp,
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

            // ── 5. Jump Back In Carousel (Scroll-aware Fade Out) ──
            if (tracks.isNotEmpty()) {
                item(key = "albums_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.jumpBackIn,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        val jumpBackTracks = remember(recentTracks, tracks) {
                            (if (recentTracks.isNotEmpty()) recentTracks else tracks).take(8)
                        }
                        val albumCardShape = remember { RoundedCornerShape(16.dp) }
                        LazyRow(
                            state = albumsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(albumsListState, fadeWidth = 24.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(jumpBackTracks, key = { "album-${it.id}" }, contentType = { "album" }) { track ->
                                val isCurrentAlbum = currentTrack?.id == track.id
                                Column(
                                    modifier = Modifier
                                        .width(136.dp)
                                        .tactileClickable(pressedScale = 0.96f) { onPlayTrack(track) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(136.dp)
                                            .clip(albumCardShape)
                                            .background(brush = Brush.linearGradient(track.gradientColors))
                                            .border(
                                                width = if (isCurrentAlbum) 1.5.dp else 1.dp,
                                                color = if (isCurrentAlbum) colors.accentPrimary else colors.borderSubtle,
                                                shape = albumCardShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        var hasImg by remember(track.id) { mutableStateOf(false) }

                                        if (!track.coverUrl.isNullOrEmpty()) {
                                            AsyncImage(
                                                model = track.coverUrl,
                                                contentDescription = track.album,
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
                                                tint = Color.White.copy(alpha = 0.8f),
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = track.album.ifEmpty { track.title },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isCurrentAlbum) colors.accentPrimary else colors.textPrimary,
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
                    }
                }
            }

            // ── 7. Recently Played (Max 4 Tracks) ──
            item(key = "songs_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${filteredRecentTracks.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Box {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, CircleShape)
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = strings.sortDesc,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (sortMode == "popular") strings.sortDuration else strings.sortRecent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.sortRecent) },
                                onClick = { sortMode = "recent"; showSortMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.sortLongestDuration) },
                                onClick = { sortMode = "popular"; showSortMenu = false }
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(vertical = 32.dp, horizontal = 20.dp),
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
                items(filteredRecentTracks, key = { "recent-${it.id}" }, contentType = { "music_row" }) { track ->
                    MusicRow(
                        track = track,
                        isPlaying = isPlaying,
                        isCurrent = currentTrack?.id == track.id,
                        onPlay = onPlayTrack,
                        onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                        onToggleDownload = onToggleDownload,
                        onMoreClick = onAddToPlaylist,
                        modifier = Modifier.animateItem()
                    )
                }
            }

            // ── 8. Quick Picks (4 Suggested Tracks + Refresh) ──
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
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )

                        Row(
                            modifier = Modifier
                                .tactileClickable(pressedScale = 0.94f) { quickPickSeed++ }
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, CircleShape)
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
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                items(quickPicks, key = { "pick-${it.id}" }, contentType = { "music_row" }) { track ->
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

        // ── Custom Pin Playlist Modal (replaces native DropdownMenu) ──
        androidx.compose.animation.AnimatedVisibility(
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
                                .border(1.dp, colors.borderSubtle, CircleShape)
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

        // ── Artist Tracks Popup Modal ──
        androidx.compose.animation.AnimatedVisibility(
            visible = selectedArtistPopup != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val artist = selectedArtistPopup
            if (artist != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedArtistPopup = null },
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
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .shadow(28.dp, modalShape)
                            .clip(modalShape)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderMedium, modalShape)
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
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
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
                                            modifier = Modifier.size(22.dp)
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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceSubtle)
                                    .border(1.dp, colors.borderSubtle, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Clean full-width Play all action
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .tactileClickable(pressedScale = 0.97f) {
                                    onPlayQueue(artist.tracks.first(), artist.tracks)
                                    selectedArtistPopup = null
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.accentPrimary),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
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
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onAccentPrimary
                            )
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(artist.tracks, key = { "popup-${it.id}" }) { track ->
                                MusicRow(
                                    track = track,
                                    isPlaying = isPlaying,
                                    isCurrent = currentTrack?.id == track.id,
                                    onPlay = { selected ->
                                        onPlayQueue(selected, artist.tracks)
                                        selectedArtistPopup = null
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
}
