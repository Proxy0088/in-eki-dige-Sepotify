package com.music.app.features.search

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.components.GlassTabItem
import com.music.app.core.designsystem.components.GlassTabs
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.GradientAubergine
import com.music.app.core.designsystem.theme.GradientCoral
import com.music.app.core.designsystem.theme.GradientCrimson
import com.music.app.core.designsystem.theme.GradientMagenta
import com.music.app.core.designsystem.theme.GradientPink
import com.music.app.core.designsystem.theme.GradientRose
import com.music.app.core.designsystem.theme.HorizontalBlurFadingBox
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.SurfaceNearBlack
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.horizontalFadingEdge
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.MoodType
import com.music.app.core.model.Track
import com.music.app.core.network.OnlineMusicService
import com.music.app.features.home.AllLocalArtistsModal
import com.music.app.features.home.ArtistSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

private val CATEGORY_CHIPS = listOf("All", "Ambient", "Electronic", "Pop", "Rock", "Classical", "Lo-Fi")

enum class SearchMode(val label: String) {
    ONLINE("Online"),
    NATIONAL_NET("IR Net"),
    LOCAL("Device")
}

private enum class LocalSortOrder {
    DOWNLOAD_DATE,
    RECENTLY_PLAYED
}

private fun normalizedDownloadTimestamp(track: Track): Long {
    val raw = track.dateAdded
    return if (raw in 1L until 10_000_000_000L) raw * 1000L else raw
}

@Composable
fun SearchScreen(
    tracks: List<Track>,
    recentTracks: List<Track> = emptyList(),
    currentTrack: Track?,
    isPlaying: Boolean,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    recentSearches: List<String> = emptyList(),
    onSaveSearchQuery: ((String) -> Unit)? = null,
    onRemoveRecentSearch: ((String) -> Unit)? = null,
    onClearRecentSearches: (() -> Unit)? = null,
    requestedMode: SearchMode? = null,
    requestedQuery: String? = null,
    requestTrigger: Int = 0,
    artistPlayCounts: Map<String, Int> = emptyMap(),
    onOpenArtist: ((ArtistSummary) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchMode by remember { mutableStateOf(requestedMode ?: SearchMode.ONLINE) }
    var localSortOrder by remember { mutableStateOf(LocalSortOrder.DOWNLOAD_DATE) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var showLocalArtistsSheet by remember { mutableStateOf(false) }
    val chipsListState = rememberLazyListState()

    val localArtists = remember(tracks, artistPlayCounts) {
        val gradients = listOf(
            listOf(GradientCoral, GradientMagenta),
            listOf(GradientCrimson, GradientAubergine),
            listOf(GradientPink, GradientRose)
        )
        tracks.groupBy { it.artist.trim().ifEmpty { "Unknown Artist" } }
            .entries
            .mapIndexed { idx, (artist, artistTracks) ->
                ArtistSummary(
                    name = artist,
                    coverUrl = artistTracks.firstNotNullOfOrNull { it.coverUrl },
                    gradientColors = gradients[idx % gradients.size],
                    tracks = artistTracks,
                    playCount = artistPlayCounts[artist] ?: 0
                )
            }
            .sortedWith(
                compareByDescending<ArtistSummary> { it.playCount }
                    .thenByDescending { it.tracks.size }
                    .thenBy { it.name.lowercase() }
            )
    }

    LaunchedEffect(requestedMode, requestedQuery, requestTrigger) {
        if (requestedMode != null) {
            searchMode = requestedMode
        }
        if (!requestedQuery.isNullOrBlank()) {
            query = requestedQuery
            selectedCategory = "All"
        }
    }

    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var onlineResults by remember { mutableStateOf<List<Track>>(emptyList()) }

    val effectiveOnlineQuery = remember(query, selectedCategory, searchMode) {
        val trimmed = query.trim()
        when {
            trimmed.isNotEmpty() -> trimmed
            searchMode != SearchMode.LOCAL && selectedCategory != "All" -> "$selectedCategory music"
            else -> ""
        }
    }

    LaunchedEffect(effectiveOnlineQuery, searchMode, retryTrigger) {
        if (searchMode == SearchMode.LOCAL) {
            isSearching = false
            searchError = null
            return@LaunchedEffect
        }

        if (effectiveOnlineQuery.isEmpty()) {
            onlineResults = emptyList()
            isSearching = false
            searchError = null
            return@LaunchedEffect
        }

        isSearching = true
        searchError = null
        kotlinx.coroutines.delay(350)

        try {
            val results = OnlineMusicService.search(effectiveOnlineQuery, searchMode == SearchMode.NATIONAL_NET)
            onlineResults = results
            searchError = null
            if (query.isNotBlank() && results.isNotEmpty()) {
                onSaveSearchQuery?.invoke(query.trim())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            searchError = e.message ?: "Unable to load search results"
            onlineResults = emptyList()
        } finally {
            if (currentCoroutineContext().isActive) {
                isSearching = false
            }
        }
    }

    val displayTracks = remember(tracks, recentTracks, onlineResults, query, effectiveOnlineQuery, selectedCategory, searchMode, localSortOrder) {
        val baseList = when (searchMode) {
            SearchMode.LOCAL -> {
                val deviceTracks = tracks
                    .filter { it.id.startsWith("device-") || it.url.startsWith("content://") || it.isDownloaded }
                    .distinctBy { it.id }

                val recentRank = recentTracks.withIndex().associate { it.value.id to it.index }
                val sortedDevice = when (localSortOrder) {
                    LocalSortOrder.DOWNLOAD_DATE -> {
                        deviceTracks.sortedWith(
                            compareByDescending<Track> { normalizedDownloadTimestamp(it) }
                                .thenBy { it.title.lowercase() }
                        )
                    }
                    LocalSortOrder.RECENTLY_PLAYED -> {
                        deviceTracks.sortedWith(
                            compareBy<Track> { recentRank[it.id] ?: Int.MAX_VALUE }
                                .thenByDescending { normalizedDownloadTimestamp(it) }
                        )
                    }
                }

                if (query.isNotBlank()) {
                    val q = query.trim().lowercase()
                    sortedDevice.filter {
                        it.title.lowercase().contains(q) ||
                            it.artist.lowercase().contains(q) ||
                            it.album.lowercase().contains(q)
                    }
                } else {
                    sortedDevice
                }
            }
            SearchMode.ONLINE -> {
                if (effectiveOnlineQuery.isNotEmpty()) {
                    onlineResults
                } else {
                    recentTracks.filter { !it.id.startsWith("device-") && !it.url.startsWith("content://") }
                }
            }
            SearchMode.NATIONAL_NET -> {
                if (effectiveOnlineQuery.isNotEmpty()) {
                    onlineResults
                } else {
                    OnlineMusicService.VERIFIED_IRAN_TRACKS
                }
            }
        }

        if (searchMode == SearchMode.LOCAL && selectedCategory != "All") {
            val catLower = selectedCategory.lowercase()
            baseList.filter { track ->
                track.mood.displayName.lowercase().contains(catLower) ||
                    track.album.lowercase().contains(catLower) ||
                    track.title.lowercase().contains(catLower) ||
                    track.artist.lowercase().contains(catLower)
            }
        } else {
            baseList
        }
    }

    val searchTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 78.dp
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = searchTopInset, bottom = 182.dp, start = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── 1. Search Input + Mode Switcher ──
        item(key = "search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val capsuleShape = CircleShape
                val inputBorder by animateColorAsState(
                    targetValue = if (query.isNotEmpty()) colors.accentPrimary.copy(alpha = 0.55f) else colors.borderSubtle,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "search_input_border"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(capsuleShape)
                        .background(colors.surfaceCard)
                        .border(1.dp, inputBorder, capsuleShape)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = LocalAppStrings.current.searchDesc,
                        tint = if (query.isNotEmpty()) colors.accentPrimary else colors.textMuted,
                        modifier = Modifier.size(19.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    val strings = LocalAppStrings.current
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = when (searchMode) {
                                    SearchMode.LOCAL -> strings.searchPlaceholderLocal
                                    SearchMode.NATIONAL_NET -> strings.searchPlaceholderIrNet
                                    SearchMode.ONLINE -> strings.searchPlaceholderOnline
                                },
                                fontSize = 14.sp,
                                color = colors.textMuted
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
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

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.clearDesc,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Segmented Source Selector with Liquid Glass sliding lens (`tabs.json` optics & spring physics)
                val strings = LocalAppStrings.current
                val glassTabItems = remember(searchMode, colors, strings) {
                    SearchMode.entries.map { mode ->
                        val (accent, pillTint, icon) = when (mode) {
                            SearchMode.ONLINE -> Triple(
                                colors.accentPrimary,
                                colors.accentPrimary.copy(alpha = 0.22f),
                                Icons.Default.Language
                            )
                            SearchMode.NATIONAL_NET -> Triple(
                                colors.accentMintText,
                                AccentMint.copy(alpha = 0.22f),
                                Icons.Default.Security
                            )
                            SearchMode.LOCAL -> Triple(
                                AccentGold,
                                AccentGold.copy(alpha = 0.22f),
                                Icons.Default.Folder
                            )
                        }
                        val label = when (mode) {
                            SearchMode.ONLINE -> strings.searchModeOnline
                            SearchMode.NATIONAL_NET -> strings.searchModeIrNet
                            SearchMode.LOCAL -> strings.searchModeLocal
                        }
                        GlassTabItem(
                            value = mode,
                            label = label,
                            icon = icon,
                            accentColor = accent,
                            pillColor = pillTint
                        )
                    }
                }
                GlassTabs(
                    items = glassTabItems,
                    selectedValue = searchMode,
                    onSelect = { searchMode = it }
                )

                // Device Audio Sort Toggle (Download Time default <-> Recently Played) + Local Artists trigger
                if (searchMode == SearchMode.LOCAL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceCard)
                            .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.filesCount(displayTracks.size),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.textSecondary
                            )

                            if (localArtists.isNotEmpty() && onOpenArtist != null) {
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) {
                                            showLocalArtistsSheet = true
                                        }
                                        .clip(CircleShape)
                                        .background(colors.accentPrimary.copy(alpha = 0.14f))
                                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.3f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = strings.localArtistsButton,
                                        tint = colors.accentPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${strings.localArtistsButton} (${localArtists.size})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.accentPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .tactileClickable(pressedScale = 0.95f) {
                                    localSortOrder = if (localSortOrder == LocalSortOrder.DOWNLOAD_DATE) {
                                        LocalSortOrder.RECENTLY_PLAYED
                                    } else {
                                        LocalSortOrder.DOWNLOAD_DATE
                                    }
                                }
                                .clip(CircleShape)
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.borderSubtle, CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (localSortOrder == LocalSortOrder.DOWNLOAD_DATE) {
                                    Icons.Rounded.Schedule
                                } else {
                                    Icons.Default.History
                                },
                                contentDescription = strings.localSortLabel,
                                tint = AccentGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${strings.localSortLabel}: ${
                                    if (localSortOrder == LocalSortOrder.DOWNLOAD_DATE) {
                                        strings.sortDownloadDate
                                    } else {
                                        strings.sortRecentlyPlayed
                                    }
                                }",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = colors.actionBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // Browse Categories: Rich Chromatic Apple Music Tiles on Online/IR Net, compact pills on Local
                if (searchMode != SearchMode.LOCAL) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column {
                            Text(
                                text = strings.browseGenresEyebrow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = strings.browseGenresTitle,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                letterSpacing = (-0.25).sp
                            )
                        }

                        LazyRow(
                            state = chipsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalFadingEdge(chipsListState, fadeWidth = 24.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(CATEGORY_CHIPS) { cat ->
                                val isSelected = selectedCategory == cat
                                val isFa = LocalAppLanguage.current == AppLanguage.FA
                                val chipDisplay = if (!isFa) cat else when (cat) {
                                    "All" -> "همه"
                                    "Ambient" -> "امبینت"
                                    "Electronic" -> "الکترونیک"
                                    "Pop" -> "پاپ"
                                    "Rock" -> "راک"
                                    "Classical" -> "کلاسیک"
                                    "Lo-Fi" -> "لو-فای"
                                    else -> cat
                                }
                                val tileBrush = when (cat) {
                                    "All" -> Brush.radialGradient(
                                        colors = listOf(AccentAppleRed, GradientCrimson, GradientMagenta, GradientAubergine),
                                        center = Offset(40f, 30f),
                                        radius = 280f
                                    )
                                    "Ambient" -> Brush.linearGradient(listOf(SurfaceNearBlack, GradientAubergine))
                                    "Electronic" -> Brush.linearGradient(listOf(GradientAubergine, GradientMagenta))
                                    "Pop" -> Brush.linearGradient(listOf(GradientPink, AccentAppleRed))
                                    "Rock" -> Brush.linearGradient(listOf(GradientCrimson, Color(0xFF1D1D1F)))
                                    "Classical" -> Brush.linearGradient(listOf(Color(0xFF1D1D1F), Color(0xFF4A4A50)))
                                    else -> Brush.linearGradient(listOf(GradientCoral, GradientRose))
                                }

                                Box(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .height(68.dp)
                                        .tactileClickable(pressedScale = 0.94f) {
                                            selectedCategory = if (selectedCategory == cat) "All" else cat
                                        }
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tileBrush)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.75.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF1D1D1F),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = chipDisplay,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        letterSpacing = (-0.2).sp,
                                        modifier = Modifier.align(Alignment.BottomStart)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        state = chipsListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadingEdge(chipsListState, fadeWidth = 24.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CATEGORY_CHIPS) { cat ->
                            val isSelected = selectedCategory == cat
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) colors.actionBlue else colors.surfaceCard,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                                label = "chip_bg"
                            )
                            val border by animateColorAsState(
                                targetValue = if (isSelected) colors.actionBlue else colors.borderSubtle,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                                label = "chip_border"
                            )

                            Box(
                                modifier = Modifier
                                    .tactileClickable(pressedScale = 0.94f) {
                                        selectedCategory = if (selectedCategory == cat) "All" else cat
                                    }
                                    .clip(CircleShape)
                                    .background(bg)
                                    .border(1.dp, border, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                val isFa = LocalAppLanguage.current == AppLanguage.FA
                                val chipDisplay = if (!isFa) cat else when (cat) {
                                    "All" -> "همه"
                                    "Ambient" -> "امبینت"
                                    "Electronic" -> "الکترونیک"
                                    "Pop" -> "پاپ"
                                    "Rock" -> "راک"
                                    "Classical" -> "کلاسیک"
                                    "Lo-Fi" -> "لو-فای"
                                    else -> cat
                                }
                                Text(
                                    text = chipDisplay,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── 2. Recent Searches (with Left/Right Fade Out) ──
        if (query.isEmpty() && recentSearches.isNotEmpty()) {
            item(key = "recent_searches_section") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val strings = LocalAppStrings.current
                            Text(
                                text = strings.recentSearches,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }

                        if (onClearRecentSearches != null) {
                            Text(
                                text = LocalAppStrings.current.clearAll,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.actionBlue,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onClearRecentSearches() }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    HorizontalBlurFadingBox(
                        modifier = Modifier.height(34.dp),
                        fadeWidth = 22.dp
                    ) { hazeMod ->
                        LazyRow(
                            modifier = hazeMod.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches) { q ->
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) { query = q }
                                        .clip(CircleShape)
                                        .background(colors.surfaceSubtle)
                                        .border(1.dp, colors.borderSubtle, CircleShape)
                                        .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = q,
                                        fontSize = 12.sp,
                                        color = colors.textPrimary
                                    )
                                    if (onRemoveRecentSearch != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = LocalAppStrings.current.removeDesc,
                                            tint = colors.textMuted,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { onRemoveRecentSearch(q) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 3. Results / Loading / Error / Empty ──
        if (isSearching && displayTracks.isEmpty()) {
            item(key = "loading_search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                        .padding(vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = colors.accentPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = LocalAppStrings.current.searchingCatalog,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }
        } else if (!isSearching && searchError != null && displayTracks.isEmpty()) {
            item(key = "error_search") {
                val strings = LocalAppStrings.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = strings.connectionIssue,
                        tint = colors.accentPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.connectionIssue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = searchError ?: strings.searchErrorFallback,
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .tactileClickable(pressedScale = 0.95f) { retryTrigger++ }
                            .clip(CircleShape)
                            .background(colors.actionBlue)
                            .padding(horizontal = 22.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = strings.retry,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        } else if (displayTracks.isNotEmpty()) {
            items(displayTracks, key = { it.id }, contentType = { "music_row" }) { track ->
                MusicRow(
                    track = track,
                    isPlaying = isPlaying,
                    isCurrent = currentTrack?.id == track.id,
                    onPlay = { selected -> onPlayTrack(selected, displayTracks) },
                    onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                    onToggleDownload = onToggleDownload,
                    onMoreClick = onAddToPlaylist,
                    modifier = Modifier.animateItem()
                )
            }
        } else {
            item(key = "empty_search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                        .padding(vertical = 44.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val strings = LocalAppStrings.current
                    Text(
                        text = when {
                            query.isNotBlank() -> strings.noTracksFoundFor(query.trim())
                            searchMode == SearchMode.LOCAL -> strings.noAudioFilesOnDevice
                            else -> strings.searchEmptyPrompt
                        },
                        fontSize = 13.sp,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    AllLocalArtistsModal(
        isOpen = showLocalArtistsSheet,
        artists = localArtists,
        onDismiss = { showLocalArtistsSheet = false },
        onSelectArtist = { artist ->
            showLocalArtistsSheet = false
            onOpenArtist?.invoke(artist)
        }
    )
    }
}
