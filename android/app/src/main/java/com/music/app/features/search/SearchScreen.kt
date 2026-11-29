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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.components.MusicRow
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentGold
import com.music.app.core.designsystem.theme.AccentMint
import com.music.app.core.designsystem.theme.HorizontalBlurFadingBox
import com.music.app.core.designsystem.theme.LocalSepotifyColors
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.designsystem.theme.horizontalFadingEdge
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.MoodType
import com.music.app.core.model.Track
import com.music.app.core.network.OnlineMusicService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

private val CATEGORY_CHIPS = listOf("All", "Ambient", "Electronic", "Pop", "Rock", "Classical", "Lo-Fi")

enum class SearchMode(val label: String) {
    ONLINE("Online"),
    NATIONAL_NET("IR Net"),
    LOCAL("Device")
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
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchMode by remember { mutableStateOf(requestedMode ?: SearchMode.ONLINE) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    val chipsListState = rememberLazyListState()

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

    val displayTracks = remember(tracks, recentTracks, onlineResults, query, effectiveOnlineQuery, selectedCategory, searchMode) {
        val baseList = when (searchMode) {
            SearchMode.LOCAL -> {
                val deviceTracks = tracks.filter {
                    it.id.startsWith("device-") || it.url.startsWith("content://") || it.isDownloaded
                }
                if (query.isNotBlank()) {
                    val q = query.trim().lowercase()
                    deviceTracks.filter {
                        it.title.lowercase().contains(q) ||
                            it.artist.lowercase().contains(q) ||
                            it.album.lowercase().contains(q)
                    }
                } else {
                    deviceTracks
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

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 128.dp, bottom = 185.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ── 1. Search Input + Mode Switcher ──
        item(key = "search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val capsuleShape = RoundedCornerShape(20.dp)
                val inputBorder by animateColorAsState(
                    targetValue = if (query.isNotEmpty()) colors.accentPrimary.copy(alpha = 0.55f) else colors.borderMedium,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "search_input_border"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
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

                // Segmented Source Selector ("Tabs sliding" from transitions.dev: 250ms cubic-bezier(0.22, 1, 0.36, 1))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    val tabCount = SearchMode.entries.size
                    val tabWidth = maxWidth / tabCount
                    val selectedIndex = SearchMode.entries.indexOf(searchMode).coerceAtLeast(0)
                    val pillOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = SepotifyMotion.tabsSlideTween(),
                        label = "search_tabs_sliding_offset"
                    )
                    val pillTint by animateColorAsState(
                        targetValue = when (searchMode) {
                            SearchMode.NATIONAL_NET -> AccentMint.copy(alpha = 0.22f)
                            SearchMode.LOCAL -> AccentGold.copy(alpha = 0.22f)
                            SearchMode.ONLINE -> colors.accentPrimary.copy(alpha = 0.22f)
                        },
                        animationSpec = SepotifyMotion.tabsSlideTween(),
                        label = "search_tabs_sliding_tint"
                    )

                    // Sliding active pill (z-index 0)
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(pillTint)
                    )

                    // Tab items (z-index 1)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SearchMode.entries.forEach { mode ->
                            val isSelected = searchMode == mode
                            val targetColor = when {
                                isSelected && mode == SearchMode.NATIONAL_NET -> colors.accentMintText
                                isSelected && mode == SearchMode.LOCAL -> AccentGold
                                isSelected -> colors.accentPrimary
                                else -> colors.textSecondary
                            }
                            val tintColor by animateColorAsState(
                                targetValue = targetColor,
                                animationSpec = SepotifyMotion.tabsSlideTween(),
                                label = "search_tab_text_tint"
                            )
                            val icon = when (mode) {
                                SearchMode.ONLINE -> Icons.Default.Language
                                SearchMode.NATIONAL_NET -> Icons.Default.Security
                                SearchMode.LOCAL -> Icons.Default.Folder
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .tactileClickable(pressedScale = 0.96f) { searchMode = mode },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val strings = LocalAppStrings.current
                                val modeLabel = when (mode) {
                                    SearchMode.ONLINE -> strings.searchModeOnline
                                    SearchMode.NATIONAL_NET -> strings.searchModeIrNet
                                    SearchMode.LOCAL -> strings.searchModeLocal
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = modeLabel,
                                    tint = tintColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = modeLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = tintColor
                                )
                            }
                        }
                    }
                }

                // Category Filter Chips (Scroll-aware Left/Right Fade Out)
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
                            targetValue = if (isSelected) colors.accentPrimary else colors.surfaceCard,
                            animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                            label = "chip_bg"
                        )
                        val border by animateColorAsState(
                            targetValue = if (isSelected) colors.accentPrimary else colors.borderSubtle,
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
                                fontWeight = FontWeight.Medium,
                                color = colors.accentPrimary,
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
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                        .padding(vertical = 48.dp),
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
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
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
                            .background(colors.accentPrimary)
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
}
