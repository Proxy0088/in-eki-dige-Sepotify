package com.music.app.features.search

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.app.core.designsystem.components.LiquidGlassSurface
import com.music.app.core.designsystem.components.LiquidGlassTabItem
import com.music.app.core.designsystem.components.LiquidGlassTabs
import com.music.app.core.designsystem.components.LiquidGlassVariant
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
import com.music.app.core.designsystem.theme.tactileClickable
import com.music.app.core.model.Track
import com.music.app.core.network.OnlineMusicService
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

private data class BrowseCategory(
    val id: String,
    val labelEn: String,
    val labelFa: String,
    val colors: List<Color>
)

private val APPLE_BROWSE_CATEGORIES = listOf(
    BrowseCategory("Pop", "Pop", "پاپ", listOf(Color(0xFFFA233B), Color(0xFFFF6B81))),
    BrowseCategory("Hip-Hop", "Hip-Hop", "هیپ‌هاپ", listOf(Color(0xFFEA580C), Color(0xFFF59E0B))),
    BrowseCategory("Electronic", "Electronic", "الکترونیک", listOf(Color(0xFF2563EB), Color(0xFF06B6D4))),
    BrowseCategory("Ambient", "Ambient", "امبینت", listOf(Color(0xFF7C3AED), Color(0xFFC084FC))),
    BrowseCategory("Rock", "Rock", "راک", listOf(Color(0xFFB91C1C), Color(0xFF450A0A))),
    BrowseCategory("Classical", "Classical", "کلاسیک", listOf(Color(0xFF0F766E), Color(0xFF34D399))),
    BrowseCategory("Lo-Fi", "Lo-Fi", "لو-فای", listOf(Color(0xFF4F46E5), Color(0xFF818CF8))),
    BrowseCategory("Chill", "Chill", "آرامش", listOf(Color(0xFF0284C7), Color(0xFF38BDF8)))
)

enum class SearchMode(val label: String) {
    ONLINE("Online"),
    NATIONAL_NET("IR Net"),
    LOCAL("Device")
}

/**
 * Apple Music iOS 26 Search Screen:
 * - Clear Liquid Glass Search Capsule Bar
 * - LiquidGlassTabs (liquidglass.onemorethink.dev/r/tabs.json) with traveling magnifying clear glass lens
 *   while strictly preserving the 3 signature tab colors (Online = accentPrimary, IR Net = AccentMint, Local = AccentGold)
 * - Apple Music 2-column vibrant Browse Categories editorial grid
 * - Fixed LOCAL mode: strictly renders deviceTracks from MediaStore ordered by download time descending
 *   (NEVER moves recently played songs to the top and NEVER mixes online tracks in)
 */
@Composable
fun SearchScreen(
    tracks: List<Track>,
    deviceTracks: List<Track> = emptyList(),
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
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSepotifyColors.current
    val strings = LocalAppStrings.current
    val isFa = LocalAppLanguage.current == AppLanguage.FA

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchMode by remember { mutableStateOf(requestedMode ?: SearchMode.ONLINE) }
    var retryTrigger by remember { mutableIntStateOf(0) }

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

    // Strictly ordered local device tracks by download time descending (NEVER affected by recentPlayedTracks!)
    val orderedLocalTracks = remember(deviceTracks, tracks) {
        val pureDevice = if (deviceTracks.isNotEmpty()) {
            deviceTracks
        } else {
            tracks.filter { it.id.startsWith("device-") || it.url.startsWith("content://") }
        }
        pureDevice.sortedByDescending { it.dateAdded }
    }

    val displayTracks = remember(orderedLocalTracks, recentTracks, onlineResults, query, effectiveOnlineQuery, selectedCategory, searchMode) {
        when (searchMode) {
            SearchMode.LOCAL -> {
                if (query.isNotBlank()) {
                    val q = query.trim().lowercase()
                    orderedLocalTracks.filter {
                        it.title.lowercase().contains(q) ||
                            it.artist.lowercase().contains(q) ||
                            it.album.lowercase().contains(q)
                    }
                } else {
                    orderedLocalTracks
                }
            }
            SearchMode.ONLINE -> {
                if (effectiveOnlineQuery.isNotEmpty()) {
                    onlineResults
                } else {
                    emptyList()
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
    }

    // Preserve exact signature colors for the 3 search tabs!
    val searchTabItems = remember(colors.accentPrimary, colors.accentMintText, strings) {
        listOf(
            LiquidGlassTabItem(
                value = SearchMode.ONLINE,
                label = strings.searchModeOnline,
                icon = Icons.Default.Language,
                accentColor = colors.accentPrimary
            ),
            LiquidGlassTabItem(
                value = SearchMode.NATIONAL_NET,
                label = strings.searchModeIrNet,
                icon = Icons.Default.Security,
                accentColor = colors.accentMintText
            ),
            LiquidGlassTabItem(
                value = SearchMode.LOCAL,
                label = strings.searchModeLocal,
                icon = Icons.Default.Folder,
                accentColor = AccentGold
            )
        )
    }

    val showBrowseCategories = searchMode == SearchMode.ONLINE && effectiveOnlineQuery.isEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 114.dp, bottom = 182.dp, start = 20.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── 1. Apple Music Search Bar + LiquidGlassTabs (tabs.json) ──
        item(key = "search_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val inputBorder by animateColorAsState(
                    targetValue = if (query.isNotEmpty()) colors.accentPrimary.copy(alpha = 0.60f) else colors.borderMedium,
                    animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST),
                    label = "search_input_border"
                )

                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(0.8.dp, inputBorder, CircleShape),
                    hazeState = hazeState,
                    shape = CircleShape,
                    variant = LiquidGlassVariant.ClearGlass,
                    blurRadius = 12.dp,
                    borderWidth = 0.8.dp,
                    showTopHighlight = true,
                    showChromaticRefraction = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.searchDesc,
                            tint = if (query.isNotEmpty()) colors.accentPrimary else colors.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = when (searchMode) {
                                        SearchMode.LOCAL -> strings.searchPlaceholderLocal
                                        SearchMode.NATIONAL_NET -> strings.searchPlaceholderIrNet
                                        SearchMode.ONLINE -> strings.searchPlaceholderOnline
                                    },
                                    fontSize = 14.sp,
                                    color = colors.textMuted,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = {
                                    query = it
                                    if (it.isBlank()) selectedCategory = "All"
                                },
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
                        if (query.isNotEmpty() || selectedCategory != "All") {
                            IconButton(
                                onClick = {
                                    query = ""
                                    selectedCategory = "All"
                                },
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
                }

                // Liquid Glass Tabs with magnifying traveling lens & preserved tab colors (tabs.json)
                LiquidGlassTabs(
                    items = searchTabItems,
                    selected = searchMode,
                    onSelect = { newMode ->
                        searchMode = newMode
                        if (newMode == SearchMode.LOCAL) {
                            selectedCategory = "All"
                        }
                    },
                    hazeState = hazeState
                )
            }
        }

        // ── 2. Recent Searches Chips (when query is empty & not Local) ──
        if (query.isEmpty() && searchMode != SearchMode.LOCAL && recentSearches.isNotEmpty()) {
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
                            Text(
                                text = strings.recentSearches,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                        if (onClearRecentSearches != null) {
                            Text(
                                text = strings.clearAll,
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
                        fadeWidth = 20.dp
                    ) { hazeMod ->
                        LazyRow(
                            modifier = hazeMod.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches) { q ->
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(pressedScale = 0.95f) { query = q }
                                        .clip(CircleShape)
                                        .background(colors.surfaceCard)
                                        .border(0.6.dp, colors.borderSubtle, CircleShape)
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
                                            contentDescription = strings.removeDesc,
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

        // ── 3. Apple Music Browse Categories Editorial 2-Column Grid (Online empty state) ──
        if (showBrowseCategories) {
            item(key = "browse_categories_title") {
                Text(
                    text = strings.browseCategories,
                    fontFamily = UbuntuFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    letterSpacing = (-0.4).sp
                )
            }

            val rows = APPLE_BROWSE_CATEGORIES.chunked(2)
            items(rows.size, key = { "cat-row-$it" }) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { cat ->
                        val catShape = RoundedCornerShape(16.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(98.dp)
                                .tactileClickable(pressedScale = 0.96f) {
                                    selectedCategory = cat.id
                                    query = cat.labelEn
                                }
                                .clip(catShape)
                                .background(Brush.linearGradient(cat.colors))
                                .border(0.6.dp, Color.White.copy(alpha = 0.18f), catShape)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = if (isFa) cat.labelFa else cat.labelEn,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }

            // Recent played online songs below Browse Categories if available
            val onlineRecents = recentTracks.filter { !it.id.startsWith("device-") && !it.url.startsWith("content://") }
            if (onlineRecents.isNotEmpty()) {
                item(key = "online_recent_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.recentlyPlayed,
                        fontFamily = UbuntuFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
                items(onlineRecents.take(6), key = { "online-rec-${it.id}" }, contentType = { "music_row" }) { track ->
                    MusicRow(
                        track = track,
                        isPlaying = isPlaying,
                        isCurrent = currentTrack?.id == track.id,
                        onPlay = { selected -> onPlayTrack(selected, onlineRecents) },
                        onToggleLike = { onAddToPlaylist?.invoke(it) ?: onToggleLike(it) },
                        onToggleDownload = onToggleDownload,
                        onMoreClick = onAddToPlaylist
                    )
                }
            }
        } else if (isSearching && displayTracks.isEmpty()) {
            item(key = "loading_search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceCard)
                        .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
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
                        text = strings.searchingCatalog,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }
            }
        } else if (!isSearching && searchError != null && displayTracks.isEmpty()) {
            item(key = "error_search") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceCard)
                        .border(0.8.dp, colors.accentPrimary.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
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
                            color = colors.onAccentPrimary
                        )
                    }
                }
            }
        } else if (displayTracks.isNotEmpty()) {
            if (searchMode == SearchMode.LOCAL) {
                item(key = "local_device_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.deviceMusicTitle,
                            fontFamily = UbuntuFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = strings.filesCount(displayTracks.size),
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            items(displayTracks, key = { "${searchMode.name}-${it.id}" }, contentType = { "music_row" }) { track ->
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
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceCard)
                        .border(0.6.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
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
