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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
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
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.GradientAubergine
import com.music.app.core.designsystem.theme.GradientBurgundy
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.GradientPink
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.SurfaceNearBlack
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

    // Long-press context dropdown & modal states
    var dropdownTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var showSharePopup by remember { mutableStateOf(false) }
    var deleteTargetCol by remember { mutableStateOf<LibraryCollection?>(null) }

    fun getTracksForCollection(col: LibraryCollection): List<Track> {
        return when {
            col.isLiked -> tracks.filter { it.isLiked }
            col.isDownloads -> tracks.filter { it.isDownloaded }
            else -> {
                val fromMap = playlistsMap[col.name] ?: emptyList()
                if (fromMap.isNotEmpty()) fromMap
                else tracks.filter { it.collection.equals(col.name, ignoreCase = true) || it.collection.equals(col.id, ignoreCase = true) }
            }
        }
    }

    val pinnedCollections = remember(collections) {
        collections.filter { it.isLiked || it.isDownloads }
    }

    val customCollections = remember(collections, sortOption, tracks) {
        val custom = collections.filter { !it.isLiked && !it.isDownloads }
        when (sortOption) {
            "name" -> custom.sortedBy { it.name }
            "count" -> custom.sortedByDescending { getTracksForCollection(it).size }
            else -> custom
        }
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
                val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = topInset, bottom = 182.dp, start = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Apple Music Exclusive / Immersion Library Hero Band
                    item(key = "library_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            GradientAubergine,
                                            SurfaceNearBlack,
                                            Color(0xFF1D1D1F)
                                        ),
                                        center = Offset(700f, 40f),
                                        radius = 900f
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = strings.libraryHeroEyebrow,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = GradientPink,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = strings.yourLibrary,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Text(
                                        text = strings.collectionsAndTracks(collections.size, tracks.size),
                                        fontSize = 12.5.sp,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .tactileClickable(pressedScale = 0.95f) { showCreateDialog = true }
                                            .clip(CircleShape)
                                            .background(colors.actionBlue)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }

                                    Box {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .tactileClickable(pressedScale = 0.94f) { showSortMenu = true }
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FilterList,
                                                contentDescription = strings.sortDesc,
                                                tint = Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showSortMenu,
                                            onDismissRequest = { showSortMenu = false },
                                            containerColor = colors.surfaceCard,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, colors.borderMedium)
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
                    }

                    // 2-Column Pinned Highlights inside Parchment Band (`apple-music.design.md`)
                    item(key = "pinned_highlights") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (colors.isDark) Color(0xFF0A0A0C) else Color(0xFFF5F5F7))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pinnedCollections.forEach { col ->
                                val colTracks = getTracksForCollection(col)
                                val accent = if (col.isLiked) colors.accentPrimary else colors.accentMintText
                                val cardShape = RoundedCornerShape(10.dp)
                                val cardBg = if (colors.isDark) Color(0xFF1D1D1F) else Color.White

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactileClickable(pressedScale = 0.96f) { selectedCollection = col }
                                        .clip(cardShape)
                                        .background(cardBg)
                                        .border(1.dp, colors.borderSubtle, cardShape)
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (col.isLiked) strings.curatedEyebrow else strings.offlineEyebrow,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textSecondary,
                                            letterSpacing = 0.5.sp
                                        )
                                        Icon(
                                            imageVector = if (col.isLiked) Icons.Default.Favorite else Icons.Default.Download,
                                            contentDescription = col.name,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Text(
                                        text = col.name,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        letterSpacing = (-0.2).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.tracksCount(colTracks.size),
                                        fontSize = 12.sp,
                                        color = colors.textSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(1.dp, colors.actionBlue, CircleShape)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = strings.openLabel,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.actionBlue
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Custom Playlists Section Title
                    item(key = "custom_playlists_label") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.playlists,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            if (customCollections.isNotEmpty()) {
                                Text(
                                    text = strings.holdToManage,
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }
                        }
                    }

                    if (customCollections.isEmpty()) {
                        item(key = "empty_custom_playlists") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceCard)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = strings.noPlaylistsYet,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.noPlaylistsSubtitle,
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.96f) { showCreateDialog = true }
                                        .clip(CircleShape)
                                        .background(colors.actionBlue)
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = strings.createPlaylist,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.createPlaylist,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else {
                        // Custom Playlist Cards with Long-Press Dropdown
                        items(customCollections, key = { it.id }) { col ->
                        val colTracks = getTracksForCollection(col)
                        val firstCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                        val cardShape = RoundedCornerShape(10.dp)
                        val isMenuOpen = dropdownTargetCol?.id == col.id

                        Box {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(82.dp)
                                    .clip(cardShape)
                                    .background(if (isMenuOpen) colors.surfaceSubtle else if (colors.isDark) Color(0xFF1D1D1F) else Color.White)
                                    .border(
                                        1.dp,
                                        if (isMenuOpen) colors.actionBlue.copy(alpha = 0.65f) else colors.borderSubtle,
                                        cardShape
                                    )
                                    .combinedClickable(
                                        onClick = { selectedCollection = col },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            dropdownTargetCol = col
                                        }
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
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
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.playlistEyebrow,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textSecondary,
                                            letterSpacing = 0.6.sp
                                        )
                                        Text(
                                            text = col.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            letterSpacing = (-0.2).sp,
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
                                    tint = colors.actionBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Styled Dropdown Menu (ui-ux-pro-max + unslop)
                            DropdownMenu(
                                expanded = isMenuOpen,
                                onDismissRequest = { dropdownTargetCol = null },
                                containerColor = colors.surfaceCard,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, colors.borderMedium),
                                shadowElevation = 16.dp
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = strings.rename,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        dropdownTargetCol = null
                                        renameInput = col.name
                                        renameTargetCol = col
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = strings.share,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textPrimary
                                        )
                                    },
                                    onClick = {
                                        dropdownTargetCol = null
                                        showSharePopup = true
                                    }
                                )
                                HorizontalDivider(
                                    color = colors.borderSubtle,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = strings.delete,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFEF4444)
                                        )
                                    },
                                    onClick = {
                                        dropdownTargetCol = null
                                        deleteTargetCol = col
                                    }
                                )
                            }
                        }
                    }
                    }
                }
            } else {
                // ── Collection Detail View ──
                val colTracks = getTracksForCollection(activeCol)
                val detailTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = detailTopInset, bottom = 182.dp, start = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "detail_header") {
                        val heroCover = colTracks.firstOrNull { !it.coverUrl.isNullOrEmpty() }?.coverUrl
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (activeCol.isLiked) {
                                        Brush.radialGradient(
                                            colors = listOf(AccentAppleRed, GradientBurgundy, GradientAubergine),
                                            center = Offset(180f, 80f),
                                            radius = 850f
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF1D1D1F), SurfaceNearBlack)
                                        )
                                    }
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { selectedCollection = null },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = strings.back,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (colTracks.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .tactileClickable(pressedScale = 0.94f) { onPlayTrack(colTracks.first()) }
                                                .clip(CircleShape)
                                                .background(colors.actionBlue)
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = strings.playAll,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = strings.playAll,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                Brush.linearGradient(listOf(GradientPink, GradientMagenta, GradientAubergine))
                                            ),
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
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = if (activeCol.isLiked) strings.curatedEyebrow else if (activeCol.isDownloads) strings.offlineEyebrow else strings.playlistEyebrow,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.78f),
                                            letterSpacing = 0.7.sp
                                        )
                                        Text(
                                            text = activeCol.name,
                                            fontFamily = UbuntuFontFamily,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            letterSpacing = (-0.3).sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(colTracks.size),
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.78f)
                                        )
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
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surfaceCard)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                                    .padding(vertical = 48.dp),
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
                                onPlay = onPlayTrack,
                                onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                                onToggleDownload = onToggleDownload,
                                onMoreClick = onAddToPlaylist
                            )
                        }
                    }
                }
            }
        }

        // ── 1. Rename Playlist Popup (design-taste-frontend + unslop) ──
        AnimatedVisibility(
            visible = renameTargetCol != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val target = renameTargetCol
            if (target != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { renameTargetCol = null },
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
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
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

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
                                    .background(colors.surfaceSubtle)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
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
        }

        // ── 2. Share Playlist Popup (Under Construction) ──
        AnimatedVisibility(
            visible = showSharePopup,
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
                    ) { showSharePopup = false },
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
                        .width(300.dp)
                        .shadow(24.dp, modalShape)
                        .clip(modalShape)
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderMedium, modalShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AccentGold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Construction,
                            contentDescription = "Under construction",
                            tint = AccentGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .tactileClickable(pressedScale = 0.97f) { showSharePopup = false }
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceSubtle)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.gotIt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    }
                }
            }
        }

        // ── 3. Delete Playlist Confirmation Popup ──
        AnimatedVisibility(
            visible = deleteTargetCol != null,
            enter = fadeIn(SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = fadeOut(SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            val target = deleteTargetCol
            if (target != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.40f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { deleteTargetCol = null },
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
                            .width(310.dp)
                            .shadow(24.dp, modalShape)
                            .clip(modalShape)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderMedium, modalShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFEF4444).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = strings.delete,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = strings.deletePlaylistQuestion(target.name),
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.deletePlaylistWarning,
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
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
                                    .background(colors.surfaceSubtle)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(strings.cancel, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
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
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surfaceCard,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = strings.newPlaylistTitle,
                    fontFamily = UbuntuFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newPlaylistName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreatePlaylist?.invoke(trimmed)
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    }
                ) {
                    Text(strings.create, color = colors.accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            }
        )
    }
}
