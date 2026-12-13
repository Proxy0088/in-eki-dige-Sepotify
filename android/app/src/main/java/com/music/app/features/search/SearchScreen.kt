package com.music.app.features.search

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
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
    val isDark = LocalIsDarkTheme.current
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchMode by remember { mutableStateOf(requestedMode ?: SearchMode.ONLINE) }
    var lastOnlineIrNet by remember { mutableStateOf(searchMode == SearchMode.NATIONAL_NET) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var localSortOrder by remember { mutableStateOf(LocalSortOrder.DOWNLOAD_DATE) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var showLocalArtistsSheet by remember { mutableStateOf(false) }
    val chipsListState = rememberLazyListState()

    LaunchedEffect(searchMode) {
        if (searchMode == SearchMode.NATIONAL_NET) lastOnlineIrNet = true
        else if (searchMode == SearchMode.ONLINE) lastOnlineIrNet = false
    }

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
    val smoothOutEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val isDeviceMode = searchMode == SearchMode.LOCAL
    val isIrNetOn = searchMode == SearchMode.NATIONAL_NET
    val strings = LocalAppStrings.current
    val isFa = LocalAppLanguage.current == AppLanguage.FA

    val submitSearchAction = {
        if (query.isNotBlank()) {
            onSaveSearchQuery?.invoke(query.trim())
            retryTrigger++
        }
        isSearchExpanded = false
        focusManager.clearFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isSearchExpanded) {
                if (isSearchExpanded) {
                    detectTapGestures(onTap = {
                        isSearchExpanded = false
                        focusManager.clearFocus()
                    })
                }
            }
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = searchTopInset, bottom = 182.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── 1. Unified Expandable Liquid Glass Search Bar (Stitch + transitions.dev) ──
        item(key = "search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val containerShape = RoundedCornerShape(24.dp)
                val glassSurface = if (isDark) Color(0xBD1C1C22) else Color(0xB8FFFFFF)
                val glassBorder by animateColorAsState(
                    targetValue = if (isSearchExpanded || query.isNotEmpty()) {
                        colors.accentPrimary.copy(alpha = 0.45f)
                    } else if (isDark) {
                        Color.White.copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    },
                    animationSpec = tween(250, easing = smoothOutEase),
                    label = "search_container_border"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(containerShape)
                        .background(glassSurface)
                        .border(1.dp, glassBorder, containerShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume click inside container */ }
                ) {
                    // Top Input Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.searchDesc,
                            tint = if (isSearchExpanded || query.isNotEmpty()) colors.accentPrimary else colors.textMuted,
                            modifier = Modifier.size(20.dp)
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = if (isFa) {
                                        "جست‌وجوی آهنگ، خواننده یا فایل‌های دستگاه..."
                                    } else {
                                        "Search songs, artists, or local files..."
                                    },
                                    fontSize = 14.sp,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { submitSearchAction() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            isSearchExpanded = true
                                        }
                                    }
                            )
                        }

                        if (isSearchExpanded || query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (query.isNotEmpty()) {
                                        query = ""
                                    } else {
                                        isSearchExpanded = false
                                        focusManager.clearFocus()
                                    }
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.clearDesc,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Submit circular primary button (matching HTML arrow_forward)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .tactileClickable(pressedScale = 0.90f) { submitSearchAction() }
                                .clip(CircleShape)
                                .background(colors.accessibleRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = strings.searchDesc,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Expanded Panel (transitions.dev 21-accordion: 250ms cubic-bezier(0.22, 1, 0.36, 1) + 2dp blur)
                    val panelBlur by animateFloatAsState(
                        targetValue = if (isSearchExpanded) 0f else 2f,
                        animationSpec = tween(250, easing = smoothOutEase),
                        label = "panel_blur"
                    )
                    AnimatedVisibility(
                        visible = isSearchExpanded,
                        enter = expandVertically(
                            animationSpec = tween(250, easing = smoothOutEase)
                        ) + fadeIn(animationSpec = tween(250, easing = smoothOutEase)),
                        exit = shrinkVertically(
                            animationSpec = tween(250, easing = smoothOutEase)
                        ) + fadeOut(animationSpec = tween(250, easing = smoothOutEase))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && panelBlur > 0.1f) {
                                        Modifier.blur(panelBlur.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = colors.borderSubtle.copy(alpha = 0.55f)
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 2-Mode Segmented Pill (Online vs Device) with transitions.dev 16-tabs-sliding
                                val trackBg = if (isDark) {
                                    Color(0xB326262C)
                                } else {
                                    Color(0xB3EFEFF4)
                                }
                                val activeTabIndex = if (isDeviceMode) 1 else 0
                                val activePillColor by animateColorAsState(
                                    targetValue = if (isDeviceMode) {
                                        if (isDark) Color(0xFF6CD6DB) else Color(0xFF00676A)
                                    } else {
                                        colors.accessibleRed
                                    },
                                    animationSpec = tween(250, easing = smoothOutEase),
                                    label = "mode_pill_color"
                                )

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(trackBg)
                                        .padding(4.dp)
                                ) {
                                    val tabWidth = maxWidth / 2
                                    val pillOffset by animateDpAsState(
                                        targetValue = tabWidth * activeTabIndex,
                                        animationSpec = tween(250, easing = smoothOutEase),
                                        label = "mode_pill_slide"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset(x = pillOffset)
                                            .width(tabWidth)
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .background(activePillColor)
                                    )
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    searchMode = if (lastOnlineIrNet) SearchMode.NATIONAL_NET else SearchMode.ONLINE
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isFa) "آنلاین" else "Online",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (!isDeviceMode) Color.White else colors.textSecondary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(CircleShape)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
                                                    searchMode = SearchMode.LOCAL
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isFa) "دستگاه" else "Device",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isDeviceMode) {
                                                    if (isDark) Color(0xFF003739) else Color.White
                                                } else {
                                                    colors.textSecondary
                                                }
                                            )
                                        }
                                    }
                                }

                                // IR Net Toggle Row inside Online Mode
                                AnimatedVisibility(
                                    visible = !isDeviceMode,
                                    enter = expandVertically(tween(220, easing = smoothOutEase)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(180, easing = smoothOutEase)) + fadeOut(tween(150))
                                ) {
                                    val irToggleBg by animateColorAsState(
                                        targetValue = if (isIrNetOn) {
                                            colors.actionBlue
                                        } else if (isDark) {
                                            Color(0xFF26262C)
                                        } else {
                                            Color(0xFFEFEFF4)
                                        },
                                        animationSpec = tween(200, easing = smoothOutEase),
                                        label = "irnet_toggle_bg"
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isDark) Color(0xB31C1C21) else Color(0xB3FFFFFF))
                                            .clickable {
                                                val next = !isIrNetOn
                                                lastOnlineIrNet = next
                                                searchMode = if (next) SearchMode.NATIONAL_NET else SearchMode.ONLINE
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Public,
                                                contentDescription = null,
                                                tint = colors.actionBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (isFa) "جست‌وجو در نت ملی (IR Net)" else "IR Net Mode",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(irToggleBg)
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isIrNetOn) {
                                                    if (isFa) "روشن" else "ON"
                                                } else {
                                                    if (isFa) "خاموش" else "OFF"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isIrNetOn) Color.White else colors.textSecondary
                                            )
                                        }
                                    }
                                }

                                // 5 Most Recent Searches
                                val topRecent = recentSearches.take(5)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isFa) "۵ جست‌وجوی اخیر" else "Recent Searches",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary
                                        )
                                        Text(
                                            text = topRecent.size.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.textSecondary
                                        )
                                    }

                                    if (topRecent.isEmpty()) {
                                        Text(
                                            text = if (isFa) "هنوز جست‌وجویی ثبت نشده" else "No recent searches yet",
                                            fontSize = 12.sp,
                                            color = colors.textMuted,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                        )
                                    } else {
                                        topRecent.forEach { term ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        query = term
                                                        onSaveSearchQuery?.invoke(term)
                                                        retryTrigger++
                                                        isSearchExpanded = false
                                                        focusManager.clearFocus()
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.History,
                                                        contentDescription = null,
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = term,
                                                        fontSize = 14.sp,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (onRemoveRecentSearch != null) {
                                                    IconButton(
                                                        onClick = { onRemoveRecentSearch(term) },
                                                        modifier = Modifier.size(26.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = strings.removeDesc,
                                                            tint = colors.textSecondary,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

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

                // Horizontal Genre Filter Chips (Stitch Apple Music Search)
                LazyRow(
                    state = chipsListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalFadingEdge(chipsListState, fadeWidth = 20.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CATEGORY_CHIPS) { cat ->
                        val isSelected = selectedCategory == cat
                        val bg by animateColorAsState(
                            targetValue = if (isSelected) colors.accessibleRed else colors.surfaceCard,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                            label = "chip_bg"
                        )
                        val border by animateColorAsState(
                            targetValue = if (isSelected) colors.accessibleRed else colors.borderSubtle,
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
                                .border(0.75.dp, border, CircleShape)
                                .padding(horizontal = 16.dp, vertical = 7.dp)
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
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // ── 2. Results / Loading / Error / Empty ──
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
