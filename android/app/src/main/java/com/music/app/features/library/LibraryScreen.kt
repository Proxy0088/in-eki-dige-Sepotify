package com.music.app.features.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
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
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import dev.chrisbanes.haze.HazeState

@androidx.compose.runtime.Immutable
data class LibraryCollection(
    val id: String,
    val name: String,
    val isLiked: Boolean = false,
    val isDownloads: Boolean = false,
    val isAllSongs: Boolean = false
)

/**
 * Apple Music iOS 26 Library Screen blended with the user's Iconic 2x2 Library Grid design:
 * - Clean Apple Music category list rows (Playlists, Favorite Songs, Downloaded, Songs)
 * - Iconic 2x2 square pinned collection tiles (inspired by the custom Library design file)
 * - Custom playlists with Clear Liquid Glass "+ New" & Sort controls + long-press management
 * - Apple Music "Recently Added" 2-column square album artwork grid
 * - Apple Music Collection Detail view with centered artwork, Play & Shuffle pill buttons
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    deviceTracks: List<Track> = emptyList(),
    currentTrack: Track?,
    isPlaying: Boolean,
    onPlayTrack: (Track) -> Unit,
    onPlayQueue: (Track, List<Track>) -> Unit = { t, _ -> onPlayTrack(t) },
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    playlistsMap: Map<String, List<Track>> = emptyMap(),
    userLibraries: Set<String> = emptySet(),
    onCreatePlaylist: ((String) -> Unit)? = null,
    onRenamePlaylist: ((String, String) -> Unit)? = null,
    onDeletePlaylist: ((String) -> Unit)? = null,
    openLikedTrigger: Int = 0,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current

    val collections = remember(userLibraries, strings) {
        val base = mutableListOf(
            LibraryCollection("liked", strings.favoriteSongs, isLiked = true),
            LibraryCollection("downloads", strings.downloadedMusic, isDownloads = true),
            LibraryCollection("all_songs", strings.allSongs, isAllSongs = true)
        )
        userLibraries.forEach { name ->
            base.add(LibraryCollection(name.lowercase(), name))
        }
        mutableStateListOf<LibraryCollection>().apply { addAll(base) }
    }

    var selectedCollection by remember { mutableStateOf<LibraryCollection?>(null) }
    LaunchedEffect(openLikedTrigger) {
        if (openLikedTrigger > 0) {
            selectedCollection = collections.firstOrNull { it.isLiked }
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("default") }

    var dropdownTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var showSharePopup by remember { mutableStateOf(false) }
    var deleteTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }

    fun getTracksForCollection(col: LibraryCollection): List<Track> {
        return when {
            col.isLiked -> tracks.filter { it.isLiked }
            col.isDownloads -> if (deviceTracks.isNotEmpty()) deviceTracks else tracks.filter { it.isDownloaded }
            col.isAllSongs -> tracks
            else -> {
                val fromMap = playlistsMap[col.name] ?: emptyList()
                if (fromMap.isNotEmpty()) fromMap
                else tracks.filter {
                    it.collection.equals(col.name, ignoreCase = true) ||
                        it.collection.equals(col.id, ignoreCase = true)
                }
            }
        }
    }

    val customCollections = remember(collections, sortOption, tracks, playlistsMap) {
        val custom = collections.filter { !it.isLiked && !it.isDownloads && !it.isAllSongs }
        when (sortOption) {
            "name" -> custom.sortedBy { it.name.lowercase() }
            "count" -> custom.sortedByDescending { getTracksForCollection(it).size }
            else -> custom
        }
    }

    // Recently Added tracks (device tracks strictly sorted by download time first, then other tracks)
    val recentlyAddedGrid = remember(deviceTracks, tracks) {
        val source = if (deviceTracks.isNotEmpty()) deviceTracks else tracks
        source.take(6).chunked(2)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedCollection,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)) { it / 4 } +
                        fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                        (slideOutHorizontally(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)) { -it / 6 } +
                            fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                } else {
                    (slideInHorizontally(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)) { -it / 4 } +
                        fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                        (slideOutHorizontally(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)) { it / 6 } +
                            fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                }
            },
            label = "library_view_transition"
        ) { activeCol ->
            if (activeCol == null) {
                val likedCol = collections.first { it.isLiked }
                val downloadsCol = collections.first { it.isDownloads }
                val allSongsCol = collections.first { it.isAllSongs }
                val firstCustomCol = customCollections.firstOrNull()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 114.dp, bottom = 180.dp, start = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // ── 1. Apple Music Library Category Navigation List ──
                    item(key = "apple_library_categories") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AppleCategoryRow(
                                icon = Icons.Default.Favorite,
                                title = strings.favoriteSongs,
                                count = getTracksForCollection(likedCol).size,
                                iconTint = colors.accentPrimary,
                                onClick = { selectedCollection = likedCol }
                            )
                            AppleCategoryRow(
                                icon = Icons.Default.Download,
                                title = strings.downloadedMusic,
                                count = getTracksForCollection(downloadsCol).size,
                                iconTint = colors.accentPrimary,
                                onClick = { selectedCollection = downloadsCol }
                            )
                            AppleCategoryRow(
                                icon = Icons.Rounded.LibraryMusic,
                                title = strings.allSongs,
                                count = tracks.size,
                                iconTint = colors.accentPrimary,
                                showDivider = false,
                                onClick = { selectedCollection = allSongsCol }
                            )
                        }
                    }

                    // ── 2. Iconic 2x2 Square Pinned Collection Grid (From User's Library Design File) ──
                    item(key = "iconic_2x2_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                IconicLibraryTile(
                                    title = strings.liked,
                                    subtitle = strings.songsCount(getTracksForCollection(likedCol).size),
                                    icon = Icons.Default.Favorite,
                                    accent = colors.accentPrimary,
                                    onClick = { selectedCollection = likedCol },
                                    modifier = Modifier.weight(1f)
                                )
                                IconicLibraryTile(
                                    title = firstCustomCol?.name ?: strings.newPlaylistShort,
                                    subtitle = if (firstCustomCol != null) {
                                        strings.tracksCount(getTracksForCollection(firstCustomCol).size)
                                    } else {
                                        strings.createPlaylist
                                    },
                                    icon = Icons.Rounded.Bookmark,
                                    accent = AccentGold,
                                    onClick = {
                                        if (firstCustomCol != null) selectedCollection = firstCustomCol
                                        else showCreateDialog = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                IconicLibraryTile(
                                    title = strings.allSongs,
                                    subtitle = strings.songsCount(tracks.size),
                                    icon = Icons.Rounded.Star,
                                    accent = Color(0xFFA855F7),
                                    onClick = { selectedCollection = allSongsCol },
                                    modifier = Modifier.weight(1f)
                                )
                                IconicLibraryTile(
                                    title = strings.downloadedMusic,
                                    subtitle = strings.filesCount(getTracksForCollection(downloadsCol).size),
                                    icon = Icons.Default.Download,
                                    accent = colors.accentMintText,
                                    onClick = { selectedCollection = downloadsCol },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // ── 3. Playlists Section Header with Clear Liquid Glass Controls ──
                    item(key = "playlists_section_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.playlists,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    letterSpacing = (-0.4).sp
                                )
                                if (customCollections.isNotEmpty()) {
                                    Text(
                                        text = strings.holdToManage,
                                        fontSize = 11.sp,
                                        color = colors.textMuted
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassPillButton(
                                    onClick = { showCreateDialog = true },
                                    hazeState = hazeState,
                                    variant = LiquidGlassVariant.ClearGlass,
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = strings.newPlaylistDesc,
                                            tint = colors.accentPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.newPlaylistShort,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                    }
                                }

                                Box {
                                    LiquidGlassButton(
                                        onClick = { showSortMenu = true },
                                        size = 34.dp,
                                        hazeState = hazeState,
                                        variant = LiquidGlassVariant.ClearGlass,
                                        icon = Icons.Default.FilterList,
                                        iconSize = 16.dp,
                                        tint = colors.textPrimary,
                                        contentDescription = strings.sortDesc
                                    )

                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        containerColor = colors.surfaceCard,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(0.8.dp, colors.borderMedium)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(strings.sortDefault, color = colors.textPrimary, fontSize = 13.sp) },
                                            onClick = { sortOption = "default"; showSortMenu = false }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.sortNameAZ, color = colors.textPrimary, fontSize = 13.sp) },
                                            onClick = { sortOption = "name"; showSortMenu = false }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.sortTrackCount, color = colors.textPrimary, fontSize = 13.sp) },
                                            onClick = { sortOption = "count"; showSortMenu = false }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (customCollections.isEmpty()) {
                        item(key = "empty_playlists_card") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceCard)
                                    .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(horizontal = 20.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.noPlaylistsYet,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = strings.noPlaylistsSubtitle,
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.96f) { showCreateDialog = true }
                                        .clip(CircleShape)
                                        .background(colors.accentPrimary)
                                        .padding(horizontal = 18.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = strings.createPlaylist,
                                        tint = colors.onAccentPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.createPlaylist,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onAccentPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        items(customCollections, key = { it.id }) { col ->
                            val colTracks = getTracksForCollection(col)
                            val firstCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                            val isMenuOpen = dropdownTargetCol?.id == col.id

                            Box {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(66.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isMenuOpen) colors.surfaceSubtle else Color.Transparent)
                                            .combinedClickable(
                                                onClick = { selectedCollection = col },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    dropdownTargetCol = col
                                                }
                                            )
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(colors.surfaceSubtle, colors.accentPrimary.copy(alpha = 0.22f))
                                                        )
                                                    )
                                                    .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(10.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!firstCover.isNullOrEmpty()) {
                                                    AsyncImage(
                                                        model = firstCover,
                                                        contentDescription = col.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.QueueMusic,
                                                        contentDescription = null,
                                                        tint = colors.accentPrimary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = col.name,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = strings.tracksCount(colTracks.size),
                                                    fontSize = 12.sp,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = strings.openDesc,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp),
                                        thickness = 0.5.dp,
                                        color = colors.borderSubtle
                                    )
                                }

                                DropdownMenu(
                                    expanded = isMenuOpen,
                                    onDismissRequest = { dropdownTargetCol = null },
                                    containerColor = colors.surfaceCard,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(0.8.dp, colors.borderMedium),
                                    shadowElevation = 16.dp
                                ) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Edit, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                        },
                                        text = { Text(strings.rename, fontSize = 13.sp, color = colors.textPrimary) },
                                        onClick = {
                                            dropdownTargetCol = null
                                            renameInput = col.name
                                            renameTargetCol = col
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Share, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                        },
                                        text = { Text(strings.share, fontSize = 13.sp, color = colors.textPrimary) },
                                        onClick = {
                                            dropdownTargetCol = null
                                            showSharePopup = true
                                        }
                                    )
                                    HorizontalDivider(color = colors.borderSubtle, thickness = 0.5.dp)
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                        },
                                        text = { Text(strings.delete, fontSize = 13.sp, color = Color(0xFFEF4444)) },
                                        onClick = {
                                            dropdownTargetCol = null
                                            deleteTargetCol = col
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // ── 4. Apple Music "Recently Added" 2-Column Artwork Grid ──
                    if (recentlyAddedGrid.isNotEmpty()) {
                        item(key = "recently_added_header") {
                            Text(
                                text = strings.recentlyAdded,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.4).sp
                            )
                        }

                        items(recentlyAddedGrid.size, key = { "recent-grid-row-$it" }) { rowIndex ->
                            val rowTracks = recentlyAddedGrid[rowIndex]
                            val queueSource = if (deviceTracks.isNotEmpty()) deviceTracks else tracks
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                rowTracks.forEach { track ->
                                    val isCurrent = currentTrack?.id == track.id
                                    val coverShape = RoundedCornerShape(14.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayQueue(track, queueSource)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(coverShape)
                                                .background(Brush.linearGradient(track.gradientColors))
                                                .border(
                                                    width = if (isCurrent) 1.5.dp else 0.5.dp,
                                                    color = if (isCurrent) colors.accentPrimary else colors.borderSubtle,
                                                    shape = coverShape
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
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(38.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Text(
                                            text = track.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isCurrent) colors.accentPrimary else colors.textPrimary,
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
                                if (rowTracks.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                // ── Apple Music Collection Detail View ──
                val colTracks = getTracksForCollection(activeCol)
                val heroCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 114.dp, bottom = 180.dp, start = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "detail_hero_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Back button row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                LiquidGlassButton(
                                    onClick = { selectedCollection = null },
                                    size = 38.dp,
                                    hazeState = hazeState,
                                    variant = LiquidGlassVariant.ClearGlass,
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    iconSize = 19.dp,
                                    tint = colors.textPrimary,
                                    contentDescription = strings.back
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Large Centered Apple Music Collection Artwork
                            val artShape = RoundedCornerShape(18.dp)
                            Box(
                                modifier = Modifier
                                    .size(196.dp)
                                    .shadow(20.dp, artShape, spotColor = colors.accentPrimary.copy(alpha = 0.35f))
                                    .clip(artShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                if (activeCol.isDownloads) AccentMint else colors.accentPrimary,
                                                Color(0xFF1C1C1E)
                                            )
                                        )
                                    )
                                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), artShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!heroCover.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = heroCover,
                                        contentDescription = activeCol.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = when {
                                            activeCol.isLiked -> Icons.Default.Favorite
                                            activeCol.isDownloads -> Icons.Default.Download
                                            else -> Icons.Rounded.QueueMusic
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = activeCol.name,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = strings.tracksCount(colTracks.size),
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )

                            if (colTracks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                // Apple Music Side-by-Side Play & Shuffle Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayQueue(colTracks.first(), colTracks)
                                            }
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.accentPrimary),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = strings.play,
                                            tint = colors.onAccentPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.play,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onAccentPrimary
                                        )
                                    }

                                    LiquidGlassPillButton(
                                        onClick = {
                                            val shuffled = colTracks.shuffled()
                                            onPlayQueue(shuffled.first(), shuffled)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        hazeState = hazeState,
                                        variant = LiquidGlassVariant.ClearGlass,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = strings.shuffle,
                                                tint = colors.accentPrimary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.shuffle,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.accentPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (colTracks.isEmpty()) {
                        item(key = "empty_col") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceCard)
                                    .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(18.dp))
                                    .padding(vertical = 44.dp),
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
                                    text = strings.collectionEmpty,
                                    fontSize = 13.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        items(colTracks, key = { it.id }) { track ->
                            MusicRow(
                                track = track,
                                isPlaying = isPlaying,
                                isCurrent = currentTrack?.id == track.id,
                                onPlay = { onPlayQueue(it, colTracks) },
                                onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                                onToggleDownload = onToggleDownload,
                                onMoreClick = onAddToPlaylist
                            )
                        }
                    }
                }
            }
        }

        // ── Modals (Rename, Share, Delete, Create) ──
        AnimatedVisibility(
            visible = renameTargetCol != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val target = renameTargetCol
            if (target != null) {
                LibraryModalOverlay(onDismiss = { renameTargetCol = null }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.renamePlaylistTitle,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        IconButton(
                            onClick = { renameTargetCol = null },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceSubtle)
                        ) {
                            Icon(Icons.Default.Close, strings.close, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSubtle)
                            .border(0.8.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (renameInput.isEmpty()) {
                            Text(strings.playlistNameHint, fontSize = 14.sp, color = colors.textMuted)
                        }
                        BasicTextField(
                            value = renameInput,
                            onValueChange = { renameInput = it },
                            textStyle = TextStyle(
                                fontFamily = UbuntuFontFamily,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.accentPrimary),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .tactileClickable(pressedScale = 0.96f) { renameTargetCol = null }
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.cancel, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .tactileClickable(pressedScale = 0.96f) {
                                    val trimmed = renameInput.trim()
                                    if (trimmed.isNotEmpty() && trimmed != target.name) {
                                        onRenamePlaylist?.invoke(target.name, trimmed)
                                    }
                                    renameTargetCol = null
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.save, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onAccentPrimary)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSharePopup,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            LibraryModalOverlay(onDismiss = { showSharePopup = false }) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Construction,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = strings.sharePlaylistTitle,
                        fontFamily = UbuntuFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = strings.featureUnderConstruction,
                        fontSize = 13.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .tactileClickable(pressedScale = 0.96f) { showSharePopup = false }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.gotIt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onAccentPrimary)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = deleteTargetCol != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val target = deleteTargetCol
            if (target != null) {
                LibraryModalOverlay(onDismiss = { deleteTargetCol = null }) {
                    Text(
                        text = strings.deletePlaylistQuestion(target.name),
                        fontFamily = UbuntuFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = strings.deletePlaylistWarning,
                        fontSize = 13.sp,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .tactileClickable(pressedScale = 0.96f) { deleteTargetCol = null }
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.cancel, fontSize = 13.sp, color = colors.textSecondary)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .tactileClickable(pressedScale = 0.96f) {
                                    onDeletePlaylist?.invoke(target.name)
                                    deleteTargetCol = null
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEF4444)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(strings.delete, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showCreateDialog,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            LibraryModalOverlay(onDismiss = { showCreateDialog = false }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.newPlaylistTitle,
                        fontFamily = UbuntuFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    IconButton(
                        onClick = { showCreateDialog = false },
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceSubtle)
                    ) {
                        Icon(Icons.Default.Close, strings.close, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceSubtle)
                        .border(0.8.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (newPlaylistName.isEmpty()) {
                        Text(strings.playlistNameHint, fontSize = 14.sp, color = colors.textMuted)
                    }
                    BasicTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        textStyle = TextStyle(
                            fontFamily = UbuntuFontFamily,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.accentPrimary),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .tactileClickable(pressedScale = 0.96f) {
                                newPlaylistName = ""
                                showCreateDialog = false
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.cancel, fontSize = 13.sp, color = colors.textSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .tactileClickable(pressedScale = 0.96f) {
                                val trimmed = newPlaylistName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onCreatePlaylist?.invoke(trimmed)
                                }
                                newPlaylistName = ""
                                showCreateDialog = false
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.create, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onAccentPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleCategoryRow(
    icon: ImageVector,
    title: String,
    count: Int,
    iconTint: Color,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalSepotifyColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .tactileClickable(pressedScale = 0.985f, onClick = onClick)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.textPrimary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$count",
                    fontSize = 14.sp,
                    color = colors.textSecondary
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 38.dp),
                thickness = 0.5.dp,
                color = colors.borderSubtle
            )
        }
    }
}

/**
 * Iconic square tile inspired by the custom Library design file (music_player_library_page)
 */
@Composable
private fun IconicLibraryTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier.tactileClickable(pressedScale = 0.96f, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.18f)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            colors.surfaceCard,
                            accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                        )
                    )
                )
                .border(0.8.dp, colors.borderMedium, shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(44.dp)
            )
        }
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LibraryModalOverlay(
    onDismiss: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = LocalSepotifyColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val modalShape = RoundedCornerShape(24.dp)
        Column(
            modifier = Modifier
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}
