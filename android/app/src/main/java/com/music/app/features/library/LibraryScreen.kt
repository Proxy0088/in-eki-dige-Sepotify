package com.music.app.features.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.music.app.core.designsystem.components.GlassDropdownMenu
import com.music.app.core.designsystem.components.GlassMenuDivider
import com.music.app.core.designsystem.components.GlassMenuItem
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.components.rememberGlassMenuState
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.GradientAubergine
import com.music.app.core.designsystem.theme.GradientPink
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track

@androidx.compose.runtime.Immutable
data class LibraryCollection(
    val id: String,
    val name: String,
    val isLiked: Boolean = false,
    val isDownloads: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    onPlayTrack: (Track) -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    playlistsMap: Map<String, List<Track>> = emptyMap(),
    userLibraries: Set<String> = emptySet(),
    onCreatePlaylist: ((String) -> Unit)? = null,
    onRenamePlaylist: ((String, String) -> Unit)? = null,
    onDeletePlaylist: ((String) -> Unit)? = null,
    openLikedTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val haptics = LocalHapticFeedback.current

    val collections = remember(userLibraries, strings) {
        val base = mutableListOf(
            LibraryCollection("liked", strings.likedSongsDesc, isLiked = true),
            LibraryCollection("downloads", strings.offlineLabel, isDownloads = true)
        )
        userLibraries.forEach { name ->
            base.add(LibraryCollection("pl-$name", name))
        }
        base
    }

    var selectedCollection by remember { mutableStateOf<LibraryCollection?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf("default") }

    var dropdownTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var showSharePopup by remember { mutableStateOf(false) }

    LaunchedEffect(openLikedTrigger) {
        if (openLikedTrigger > 0) {
            selectedCollection = collections.firstOrNull { it.isLiked }
        }
    }

    BackHandler(enabled = selectedCollection != null) {
        selectedCollection = null
    }

    fun getTracksForCollection(col: LibraryCollection): List<Track> = when {
        col.isLiked -> tracks.filter { it.isLiked }
        col.isDownloads -> tracks.filter { it.isDownloaded || it.id.startsWith("device-") || it.url.startsWith("content://") }
        else -> {
            val saved = playlistsMap[col.name] ?: emptyList()
            saved.map { s -> tracks.find { it.id == s.id } ?: s }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedCollection,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally(
                        initialOffsetX = { it / 6 },
                        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)
                    ) + fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                        (slideOutHorizontally(
                            targetOffsetX = { -it / 8 },
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                        ) + fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                } else {
                    (slideInHorizontally(
                        initialOffsetX = { -it / 8 },
                        animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)
                    ) + fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                        (slideOutHorizontally(
                            targetOffsetX = { it / 6 },
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                        ) + fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                }
            },
            label = "library_navigation"
        ) { activeCol ->
            if (activeCol == null) {
                val pinnedCollections = remember(collections) {
                    collections.filter { it.isLiked || it.isDownloads }
                }
                val customCollections = remember(collections, sortOption, playlistsMap) {
                    val custom = collections.filter { !it.isLiked && !it.isDownloads }
                    when (sortOption) {
                        "name" -> custom.sortedBy { it.name.lowercase() }
                        "count" -> custom.sortedByDescending { getTracksForCollection(it).size }
                        else -> custom
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = topInset, bottom = 182.dp, start = 16.dp, end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // ── 1. Quick Access Gradient Cards (Liked Songs & Offline Downloads) ──
                    item(key = "quick_access_cards") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pinnedCollections.forEach { col ->
                                val colTracks = getTracksForCollection(col)
                                val cardShape = RoundedCornerShape(22.dp)
                                val cardGradient = if (col.isLiked) {
                                    Brush.linearGradient(listOf(Color(0xFF410006), Color(0xFFC40023)))
                                } else {
                                    Brush.linearGradient(listOf(Color(0xFF001B3E), Color(0xFF005AB3)))
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(114.dp)
                                        .tactileClickable(pressedScale = 0.96f) { selectedCollection = col }
                                        .clip(cardShape)
                                        .background(cardGradient)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Icon(
                                        imageVector = if (col.isLiked) Icons.Default.Favorite else Icons.Default.DownloadDone,
                                        contentDescription = col.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )

                                    Column {
                                        Text(
                                            text = col.name,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            letterSpacing = (-0.2).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(colTracks.size),
                                            fontSize = 12.sp,
                                            color = Color.White.copy(alpha = 0.84f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 2. Playlists Header (+ New + Sort Glass Menu) ──
                    item(key = "playlists_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.playlists,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.2).sp
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) { showCreateDialog = true }
                                        .clip(CircleShape)
                                        .background(colors.accessibleRed)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = strings.newPlaylistDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.newPlaylistShort,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }

                                Box {
                                    val libSortMenuState = rememberGlassMenuState()
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.surfaceCard)
                                            .border(0.75.dp, colors.borderSubtle, CircleShape)
                                            .clickable { libSortMenuState.toggle() }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = strings.sortDesc,
                                            tint = colors.actionBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.sortDesc,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.actionBlue
                                        )
                                    }

                                    GlassDropdownMenu(
                                        expanded = libSortMenuState.expanded,
                                        onDismissRequest = { libSortMenuState.dismiss() }
                                    ) {
                                        GlassMenuItem(
                                            text = strings.sortDefault,
                                            isSelected = sortOption == "default",
                                            onClick = { sortOption = "default"; libSortMenuState.dismiss() }
                                        )
                                        GlassMenuItem(
                                            text = strings.sortNameAZ,
                                            isSelected = sortOption == "name",
                                            onClick = { sortOption = "name"; libSortMenuState.dismiss() }
                                        )
                                        GlassMenuItem(
                                            text = strings.sortTrackCount,
                                            isSelected = sortOption == "count",
                                            onClick = { sortOption = "count"; libSortMenuState.dismiss() }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ── 3. Playlists 2-Column Square Grid ──
                    if (customCollections.isEmpty()) {
                        item(key = "empty_playlists") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(colors.surfaceCard)
                                    .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                                    .padding(vertical = 32.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = strings.noPlaylistsYet,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = strings.noPlaylistsSubtitle,
                                    fontSize = 12.5.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val playlistRows = customCollections.chunked(2)
                        items(playlistRows, key = { row -> "pl-row-${row.first().id}" }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { col ->
                                    val colTracks = getTracksForCollection(col)
                                    val firstCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                                    val cardShape = RoundedCornerShape(20.dp)
                                    val isMenuOpen = dropdownTargetCol?.id == col.id

                                    Box(modifier = Modifier.weight(1f)) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(cardShape)
                                                .background(if (isMenuOpen) colors.surfaceSubtle else colors.surfaceCard)
                                                .border(
                                                    0.75.dp,
                                                    if (isMenuOpen) colors.actionBlue.copy(alpha = 0.6f) else colors.borderSubtle,
                                                    cardShape
                                                )
                                                .combinedClickable(
                                                    onClick = { selectedCollection = col },
                                                    onLongClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        dropdownTargetCol = col
                                                    }
                                                )
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(GradientPink, AccentAppleRed, GradientAubergine)
                                                        )
                                                    ),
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
                                                        imageVector = Icons.Default.MusicNote,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = col.name,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = strings.tracksCount(colTracks.size),
                                                        fontSize = 11.5.sp,
                                                        color = colors.textSecondary
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        dropdownTargetCol = if (isMenuOpen) null else col
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.MoreHoriz,
                                                        contentDescription = strings.more,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        GlassDropdownMenu(
                                            expanded = isMenuOpen,
                                            onDismissRequest = { dropdownTargetCol = null }
                                        ) {
                                            GlassMenuItem(
                                                text = strings.rename,
                                                icon = Icons.Outlined.Edit,
                                                onClick = {
                                                    dropdownTargetCol = null
                                                    renameInput = col.name
                                                    renameTargetCol = col
                                                }
                                            )
                                            GlassMenuItem(
                                                text = strings.share,
                                                icon = Icons.Outlined.Share,
                                                onClick = {
                                                    dropdownTargetCol = null
                                                    showSharePopup = true
                                                }
                                            )
                                            GlassMenuDivider()
                                            GlassMenuItem(
                                                text = strings.delete,
                                                icon = Icons.Outlined.DeleteOutline,
                                                isDestructive = true,
                                                onClick = {
                                                    dropdownTargetCol = null
                                                    deleteTargetCol = col
                                                }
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
                }
            } else {
                // ── Collection Detail View ──
                val colTracks = getTracksForCollection(activeCol)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = topInset, bottom = 182.dp, start = 16.dp, end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "detail_header") {
                        val heroCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                        val heroGradient = when {
                            activeCol.isLiked -> Brush.linearGradient(listOf(Color(0xFF410006), Color(0xFFC40023)))
                            activeCol.isDownloads -> Brush.linearGradient(listOf(Color(0xFF001B3E), Color(0xFF005AB3)))
                            else -> Brush.linearGradient(listOf(GradientAubergine, GradientPink))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(heroGradient)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .tactileClickable(pressedScale = 0.92f) { selectedCollection = null }
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.back,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.16f)),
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
                                            imageVector = if (activeCol.isLiked) Icons.Default.Favorite else Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeCol.name,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.tracksCount(colTracks.size),
                                        fontSize = 12.5.sp,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }

                            if (colTracks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayTrack(colTracks.first())
                                            }
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = strings.playAll,
                                            tint = Color(0xFFC40023),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.playAll,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC40023)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .tactileClickable(pressedScale = 0.96f) {
                                                onPlayTrack(colTracks.random())
                                            }
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f)),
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
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (colTracks.isEmpty()) {
                        item(key = "detail_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surfaceCard)
                                    .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                                    .padding(vertical = 36.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.collectionEmpty,
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(colTracks, key = { "col-trk-${it.id}" }) { track ->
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
                }
            }
        }

        // ── iPhone-style Flush Bottom Sheet: Create Playlist (no X, no dark backdrop) ──
        AnimatedVisibility(
            visible = showCreateDialog,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showCreateDialog = false }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape)
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderMedium, sheetShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(colors.textMuted.copy(alpha = 0.45f))
                        )
                    }
                    Text(
                        text = strings.createPlaylist,
                        fontFamily = UbuntuFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSubtle)
                            .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .tactileClickable(pressedScale = 0.97f) {
                                val trimmed = newPlaylistName.trim()
                                if (trimmed.isNotEmpty()) {
                                    onCreatePlaylist?.invoke(trimmed)
                                }
                                newPlaylistName = ""
                                showCreateDialog = false
                            }
                            .clip(CircleShape)
                            .background(colors.accessibleRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.createPlaylist,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // ── iPhone-style Flush Bottom Sheet: Rename Playlist ──
        AnimatedVisibility(
            visible = renameTargetCol != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            val target = renameTargetCol
            if (target != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { renameTargetCol = null }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(sheetShape)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderMedium, sheetShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.5.dp)
                                    .clip(CircleShape)
                                    .background(colors.textMuted.copy(alpha = 0.45f))
                            )
                        }
                        Text(
                            text = strings.renamePlaylistTitle,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceSubtle)
                                .border(1.dp, colors.accentPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .tactileClickable(pressedScale = 0.97f) {
                                    val trimmed = renameInput.trim()
                                    if (trimmed.isNotEmpty() && trimmed != target.name) {
                                        onRenamePlaylist?.invoke(target.name, trimmed)
                                    }
                                    renameTargetCol = null
                                }
                                .clip(CircleShape)
                                .background(colors.accessibleBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.save,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // ── Delete Confirmation Sheet ──
        AnimatedVisibility(
            visible = deleteTargetCol != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150))
        ) {
            val target = deleteTargetCol
            if (target != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { deleteTargetCol = null }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(sheetShape)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderMedium, sheetShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .navigationBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.5.dp)
                                    .clip(CircleShape)
                                    .background(colors.textMuted.copy(alpha = 0.45f))
                            )
                        }
                        Text(
                            text = "${strings.delete} \"${target.name}\"?",
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .tactileClickable(pressedScale = 0.97f) {
                                    onDeletePlaylist?.invoke(target.name)
                                    deleteTargetCol = null
                                }
                                .clip(CircleShape)
                                .background(colors.accessibleRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.delete,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
