package com.music.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.EnglishStrings
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.localization.PersianStrings
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.app.core.data.UserPreferencesRepository
import com.music.app.core.designsystem.components.BottomNav
import com.music.app.core.designsystem.components.GlassToastManager
import com.music.app.core.designsystem.components.ShimmerAuroraBackground
import com.music.app.core.designsystem.components.GlassToastType
import com.music.app.core.designsystem.components.GlassToaster
import com.music.app.core.designsystem.components.NavTab
import com.music.app.core.designsystem.components.NetworkStatus
import com.music.app.core.designsystem.components.NetworkStatusToast
import com.music.app.core.designsystem.components.TopCapsule
import com.music.app.core.designsystem.theme.BackgroundDark
import com.music.app.core.designsystem.theme.BackgroundLight
import com.music.app.core.designsystem.theme.SepotifyMotion
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.AccentCoral
import com.music.app.core.designsystem.theme.SepotifyTheme
import com.music.app.core.designsystem.theme.ensureContrastAccent
import com.music.app.core.media.MediaStoreScanner
import com.music.app.core.model.Track
import com.music.app.core.network.vpn.SpiderVpnManager
import com.music.app.core.playback.MusicPlayerManager
import com.music.app.features.home.ArtistDetailSheetModal
import com.music.app.features.home.ArtistSummary
import com.music.app.features.home.HomeScreen
import com.music.app.features.home.ReplayModal
import com.music.app.features.library.AskListLibraryModal
import com.music.app.features.library.LibraryScreen
import androidx.media3.common.Player
import com.music.app.features.player.FullScreenPlayer
import com.music.app.features.player.LyricsSheet
import com.music.app.features.player.RepeatModeState
import com.music.app.features.player.WhenPlayingWidget
import com.music.app.features.playlist.AddToPlaylistSheet
import com.music.app.features.search.SearchScreen
import com.music.app.features.settings.SettingsModal
import com.music.app.features.social.SocialAccountModal
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var playerManager: MusicPlayerManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Native Edge-to-Edge full immersion
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        playerManager = MusicPlayerManager(this)
        SpiderVpnManager.init(this)
        SpiderVpnManager.startAndConnect(autoConnect = true)

        setContent {
            val context = LocalContext.current
            val prefsRepo = remember { UserPreferencesRepository(context) }
            val isDarkTheme by prefsRepo.isDarkTheme.collectAsStateWithLifecycle(initialValue = true)
            val appLanguageCode by prefsRepo.appLanguage.collectAsStateWithLifecycle(initialValue = "en")
            val appLanguage = AppLanguage.fromCode(appLanguageCode)
            val strings = if (appLanguage == AppLanguage.FA) PersianStrings else EnglishStrings
            val layoutDirection = if (appLanguage == AppLanguage.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
            val currentTrack by playerManager!!.currentTrack.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            var rawAccent by remember { mutableStateOf(AccentCoral) }
            LaunchedEffect(currentTrack?.id, currentTrack?.coverUrl) {
                val track = currentTrack
                if (track == null) {
                    rawAccent = AccentCoral
                    return@LaunchedEffect
                }
                val fallback = track.gradientColors.firstOrNull() ?: AccentCoral
                if (track.coverUrl.isNullOrEmpty()) {
                    rawAccent = fallback
                    return@LaunchedEffect
                }
                try {
                    val req = ImageRequest.Builder(context)
                        .data(track.coverUrl)
                        .allowHardware(false)
                        .size(128)
                        .build()
                    val res = context.imageLoader.execute(req)
                    if (res is SuccessResult) {
                        val bmp = (res.drawable as? BitmapDrawable)?.bitmap
                        if (bmp != null) {
                            val palette = withContext(Dispatchers.Default) {
                                Palette.from(bmp).generate()
                            }
                            val pickedRgb = palette.vibrantSwatch?.rgb
                                ?: palette.dominantSwatch?.rgb
                                ?: palette.lightVibrantSwatch?.rgb
                                ?: palette.mutedSwatch?.rgb
                            rawAccent = if (pickedRgb != null) Color(pickedRgb) else fallback
                        } else {
                            rawAccent = fallback
                        }
                    } else {
                        rawAccent = fallback
                    }
                } catch (_: Exception) {
                    rawAccent = fallback
                }
            }

            val safeAccent = remember(rawAccent, isDarkTheme) {
                ensureContrastAccent(rawAccent, isDarkTheme)
            }
            val animatedAccent by animateColorAsState(
                targetValue = safeAccent,
                animationSpec = SepotifyMotion.uiTween(320),
                label = "dynamic_app_accent"
            )

            SepotifyTheme(darkTheme = isDarkTheme, accentColor = AccentAppleRed) {
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalAppLanguage provides appLanguage,
                    LocalLayoutDirection provides layoutDirection
                ) {
                    MainAppScreen(
                        playerManager = playerManager!!,
                        prefsRepo = prefsRepo,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { dark ->
                            scope.launch { prefsRepo.setDarkTheme(dark) }
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        playerManager?.release()
        playerManager = null
        super.onDestroy()
    }
}

@Composable
fun MainAppScreen(
    playerManager: MusicPlayerManager,
    prefsRepo: UserPreferencesRepository,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var isPlayerExpanded by remember { mutableStateOf(false) }
    var isLocalArtistsOpen by remember { mutableStateOf(false) }
    var isMiniPlayerDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(activeTab) {
        isLocalArtistsOpen = false
        isMiniPlayerDismissed = false
    }
    var requestedSearchMode by remember { mutableStateOf<com.music.app.features.search.SearchMode?>(null) }
    var requestedSearchQuery by remember { mutableStateOf<String?>(null) }
    var searchRequestTrigger by remember { mutableStateOf(0) }
    var openLikedTrigger by remember { mutableStateOf(0) }

    // Collect states from ExoPlayer / MusicPlayerManager
    val isPlaying by playerManager.isPlaying.collectAsStateWithLifecycle()
    val isShuffle by playerManager.isShuffle.collectAsStateWithLifecycle()
    val exoRepeatMode by playerManager.repeatMode.collectAsStateWithLifecycle()
    val activePlayingTrack by playerManager.currentTrack.collectAsStateWithLifecycle()
    val playbackNotice by playerManager.playbackNotice.collectAsStateWithLifecycle()

    LaunchedEffect(playbackNotice) {
        if (!playbackNotice.isNullOrEmpty()) {
            delay(3200)
            playerManager.clearPlaybackNotice()
        }
    }

    // Collect preferences from DataStore
    val likedIds by prefsRepo.likedTrackIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val downloadedIds by prefsRepo.downloadedTrackIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val recentPlayedTracks by prefsRepo.recentPlayedTracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentSearches by prefsRepo.recentSearchQueries.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlistsMap by prefsRepo.playlistsMap.collectAsStateWithLifecycle(initialValue = emptyMap())
    val userLibraries by prefsRepo.userLibraries.collectAsStateWithLifecycle(initialValue = emptyList())
    val artistPlayCounts by prefsRepo.artistPlayCounts.collectAsStateWithLifecycle(initialValue = emptyMap())
    val isNationalNet by prefsRepo.isNationalNet.collectAsStateWithLifecycle(initialValue = false)
    val networkStatus by remember { mutableStateOf(NetworkStatus.IDLE) }

    val strings = LocalAppStrings.current

    fun handleToggleLike(track: Track) {
        val wasLiked = likedIds.contains(track.id)
        scope.launch { prefsRepo.toggleLike(track.id) }
        GlassToastManager.show(
            title = if (wasLiked) strings.toastRemovedLiked else strings.toastAddedLiked,
            description = track.title,
            type = if (wasLiked) GlassToastType.INFO else GlassToastType.SUCCESS
        )
    }

    fun handleToggleDownload(track: Track) {
        val wasSaved = downloadedIds.contains(track.id)
        scope.launch { prefsRepo.toggleDownload(track.id) }
        GlassToastManager.show(
            title = if (wasSaved) strings.toastRemovedOffline else strings.toastSavedOffline,
            description = track.title,
            type = GlassToastType.INFO
        )
    }

    // Modals & Sheets visibility
    var showSettingsModal by remember { mutableStateOf(false) }
    var showSocialModal by remember { mutableStateOf(false) }
    var showAskListModal by remember { mutableStateOf(false) }
    var showReplayModal by remember { mutableStateOf(false) }
    var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
    var trackForPlaylistDialog by remember { mutableStateOf<Track?>(null) }
    var showLyricsSheet by remember { mutableStateOf(false) }

    // Single stable Root HazeState covering the entire screen content
    val rootHazeState = remember { HazeState() }

    // Dynamic track list allowing like, download, and local MediaStore additions
    val tracksList = remember { mutableStateListOf<Track>() }

    // Populate tracksList from persistent recentPlayedTracks
    LaunchedEffect(recentPlayedTracks) {
        if (recentPlayedTracks.isNotEmpty()) {
            val currentIds = tracksList.map { it.id }.toSet()
            val toAdd = recentPlayedTracks.filterNot { currentIds.contains(it.id) }
            if (toAdd.isNotEmpty()) {
                tracksList.addAll(0, toAdd)
            }
        }
    }

    // Only show mini player when a track is actively loaded/played in this session
    val displayCurrentTrack = activePlayingTrack

    fun loadLocalTracks() {
        scope.launch(Dispatchers.IO) {
            val localTracks = MediaStoreScanner.scanDeviceAudio(context)
            if (localTracks.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    val scannedById = localTracks.associateBy { it.id }
                    // Refresh MediaStore download timestamps on any cached entries
                    for (idx in tracksList.indices) {
                        val updated = scannedById[tracksList[idx].id]
                        if (updated != null && tracksList[idx].dateAdded != updated.dateAdded) {
                            tracksList[idx] = tracksList[idx].copy(dateAdded = updated.dateAdded)
                        }
                    }
                    val existingIds = tracksList.map { it.id }.toSet()
                    val newTracks = localTracks.filterNot { existingIds.contains(it.id) }
                    tracksList.addAll(newTracks)
                }
            }
        }
    }

    // Permission launcher for MediaStore and Notifications
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }

        if (audioGranted) {
            loadLocalTracks()
        }
    }

    // Launch permission request & local media scan on start
    LaunchedEffect(Unit) {
        val hasAudioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        if (hasAudioPermission) {
            loadLocalTracks()
        } else {
            val permissions = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            permissionLauncher.launch(permissions.toTypedArray())
        }
    }

    // Synchronize liked & downloaded state in tracksList (zero-allocation unless inputs change)
    val syncedTracksList by remember {
        androidx.compose.runtime.derivedStateOf {
            tracksList.map { track ->
                track.copy(
                    isLiked = likedIds.contains(track.id),
                    isDownloaded = downloadedIds.contains(track.id) || track.id.startsWith("device-") || track.url.startsWith("content://")
                )
            }
        }
    }

    val syncedRecentTracks = remember(recentPlayedTracks, likedIds, downloadedIds) {
        recentPlayedTracks.map { track ->
            track.copy(
                isLiked = likedIds.contains(track.id),
                isDownloaded = downloadedIds.contains(track.id) || track.id.startsWith("device-") || track.url.startsWith("content://")
            )
        }
    }

    val likedCount = remember(syncedTracksList) { syncedTracksList.count { it.isLiked } }
    val downloadedCount = remember(syncedTracksList) { syncedTracksList.count { it.isDownloaded } }

    BackHandler(enabled = isPlayerExpanded || showSettingsModal || showSocialModal || showAskListModal || trackForPlaylistDialog != null || showLyricsSheet) {
        when {
            showLyricsSheet -> showLyricsSheet = false
            trackForPlaylistDialog != null -> trackForPlaylistDialog = null
            showAskListModal -> showAskListModal = false
            showSettingsModal -> showSettingsModal = false
            showSocialModal -> showSocialModal = false
            isPlayerExpanded -> isPlayerExpanded = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkTheme) BackgroundDark else BackgroundLight)
    ) {
        // ── Single Permanent Full-Screen Haze Source ──
        // Background MUST sit inside `.haze(...)` so text outside cards & page canvas have alpha=1.0 for refraction!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = rootHazeState)
                .background(if (isDarkTheme) BackgroundDark else BackgroundLight)
        ) {
            ShimmerAuroraBackground()
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    when (targetState) {
                        NavTab.SEARCH -> {
                            (scaleIn(
                                initialScale = 0.96f,
                                transformOrigin = TransformOrigin.Center,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)
                            ) + fadeIn(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                            (scaleOut(
                                targetScale = 0.98f,
                                transformOrigin = TransformOrigin.Center,
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                            ) + fadeOut(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                        }
                        NavTab.HOME -> {
                            (slideInHorizontally(
                                initialOffsetX = { -it / 8 },
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)
                            ) + fadeIn(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                            (slideOutHorizontally(
                                targetOffsetX = { it / 8 },
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                            ) + fadeOut(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                        }
                        NavTab.LIBRARY -> {
                            (slideInHorizontally(
                                initialOffsetX = { it / 8 },
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)
                            ) + fadeIn(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM))) togetherWith
                            (slideOutHorizontally(
                                targetOffsetX = { -it / 8 },
                                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
                            ) + fadeOut(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)))
                        }
                    }
                },
                label = "screen_tab_switch",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    NavTab.HOME -> {
                        HomeScreen(
                            tracks = syncedTracksList,
                            recentTracks = syncedRecentTracks,
                            currentTrack = displayCurrentTrack,
                            isPlaying = isPlaying,
                            onPlayTrack = { track ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, syncedTracksList)
                                isMiniPlayerDismissed = false
                                isPlayerExpanded = true
                            },
                            onPlayQueue = { track, queue ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, queue)
                                isMiniPlayerDismissed = false
                                isPlayerExpanded = true
                            },
                            onShufflePlay = {
                                val pool = syncedTracksList.ifEmpty { syncedRecentTracks }
                                if (pool.isNotEmpty()) {
                                    val shuffled = pool.shuffled()
                                    val pick = shuffled.first()
                                    scope.launch { prefsRepo.addRecentTrack(pick) }
                                    playerManager.playTrack(pick, shuffled)
                                    if (!isShuffle) playerManager.toggleShuffle()
                                }
                            },
                            onOpenLiked = {
                                openLikedTrigger++
                                activeTab = NavTab.LIBRARY
                            },
                            onOpenDevice = {
                                requestedSearchMode = com.music.app.features.search.SearchMode.LOCAL
                                requestedSearchQuery = null
                                searchRequestTrigger++
                                activeTab = NavTab.SEARCH
                            },
                            onOpenReplay = { showReplayModal = true },
                            onOpenArtist = { artist -> selectedArtist = artist },
                            playlistsMap = playlistsMap,
                            userLibraries = userLibraries.toSet(),
                            artistPlayCounts = artistPlayCounts,
                            onToggleLike = { track -> handleToggleLike(track) },
                            onToggleDownload = { track -> handleToggleDownload(track) },
                            onAddToPlaylist = { track ->
                                trackForPlaylistDialog = track
                            },
                            onLocalArtistsSheetOpenChange = { open -> isLocalArtistsOpen = open }
                        )
                    }

                    NavTab.SEARCH -> {
                        SearchScreen(
                            tracks = syncedTracksList,
                            recentTracks = syncedRecentTracks,
                            currentTrack = displayCurrentTrack,
                            isPlaying = isPlaying,
                            onPlayTrack = { track, queue ->
                                if (!tracksList.any { it.id == track.id }) {
                                    tracksList.add(0, track)
                                }
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, queue)
                                isMiniPlayerDismissed = false
                                isPlayerExpanded = true
                            },
                            onToggleLike = { track -> handleToggleLike(track) },
                            onToggleDownload = { track -> handleToggleDownload(track) },
                            onAddToPlaylist = { track ->
                                trackForPlaylistDialog = track
                            },
                            recentSearches = recentSearches,
                            onSaveSearchQuery = { query ->
                                scope.launch { prefsRepo.addRecentSearchQuery(query) }
                            },
                            onRemoveRecentSearch = { query ->
                                scope.launch { prefsRepo.removeRecentSearchQuery(query) }
                            },
                            onClearRecentSearches = {
                                scope.launch { prefsRepo.clearRecentSearches() }
                            },
                            requestedMode = requestedSearchMode,
                            requestedQuery = requestedSearchQuery,
                            requestTrigger = searchRequestTrigger,
                            artistPlayCounts = artistPlayCounts,
                            onOpenArtist = { artist -> selectedArtist = artist },
                            onLocalArtistsSheetOpenChange = { open -> isLocalArtistsOpen = open }
                        )
                    }

                    NavTab.LIBRARY -> {
                        LibraryScreen(
                            tracks = syncedTracksList,
                            currentTrack = displayCurrentTrack,
                            isPlaying = isPlaying,
                            onPlayTrack = { track ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, syncedTracksList)
                                isMiniPlayerDismissed = false
                                isPlayerExpanded = true
                            },
                            onToggleLike = { track -> handleToggleLike(track) },
                            onToggleDownload = { track -> handleToggleDownload(track) },
                            onAddToPlaylist = { track ->
                                trackForPlaylistDialog = track
                            },
                            playlistsMap = playlistsMap,
                            userLibraries = userLibraries.toSet(),
                            onCreatePlaylist = { name ->
                                scope.launch { prefsRepo.createPlaylist(name) }
                                GlassToastManager.show(
                                    title = strings.toastCreatedPlaylist(name),
                                    type = GlassToastType.SUCCESS
                                )
                            },
                            onRenamePlaylist = { oldName, newName ->
                                scope.launch { prefsRepo.renamePlaylist(oldName, newName) }
                            },
                            onDeletePlaylist = { name ->
                                scope.launch { prefsRepo.deletePlaylist(name) }
                                GlassToastManager.show(
                                    title = strings.toastDeletedPlaylist(name),
                                    type = GlassToastType.WARNING
                                )
                            },
                            openLikedTrigger = openLikedTrigger
                        )
                    }
                }
            }
        }

        // ── Top Glass Capsule (Dock) ──
        AnimatedVisibility(
            visible = !isPlayerExpanded && !isLocalArtistsOpen,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(140)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val strings = LocalAppStrings.current
            val currentLang = LocalAppLanguage.current
            TopCapsule(
                title = when (activeTab) {
                    NavTab.HOME -> strings.navHome
                    NavTab.SEARCH -> strings.navSearch
                    NavTab.LIBRARY -> strings.navLibrary
                },
                hazeState = rootHazeState,
                onProfileClick = { showSocialModal = true },
                onReplayClick = if (activeTab == NavTab.HOME) {
                    { showReplayModal = true }
                } else null,
                onToggleTheme = { onToggleTheme(!isDarkTheme) },
                onToggleLanguage = {
                    val nextLang = if (currentLang == AppLanguage.FA) AppLanguage.EN else AppLanguage.FA
                    scope.launch { prefsRepo.setAppLanguage(nextLang.code) }
                }
            )
        }

        // ── Network Status Toast ──
        NetworkStatusToast(
            status = networkStatus,
            message = playbackNotice,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 92.dp)
        )

        // ── Floating Mini Player Widget (Docked directly above BottomNav) ──
        // Rise-up animation ONLY modeled on `liquidglass.onemorethink.dev/r/select.json` (GOOEY):
        // swells upward out of the bottom dock seam (`TransformOrigin(0.5f, 1f)`), snaps cleanly with subtle recoil,
        // and sharpens from motion blur as it lands (replays faster in reverse on collapse).
        val showMiniPlayer = !isPlayerExpanded && !isLocalArtistsOpen && !isMiniPlayerDismissed && displayCurrentTrack != null
        val density = LocalDensity.current
        val miniSwipeDismissPx = remember(density) { with(density) { 110.dp.toPx() } }
        val miniSwipeOffScreenPx = remember(density) { with(density) { 440.dp.toPx() } }
        val miniSwipeX = remember { Animatable(0f) }
        var miniDismissedBySwipe by remember { mutableStateOf(false) }
        val miniPlayerRise = remember { Animatable(if (showMiniPlayer) 1f else 0f) }

        LaunchedEffect(showMiniPlayer) {
            if (showMiniPlayer) {
                miniDismissedBySwipe = false
                miniSwipeX.snapTo(0f)
                miniPlayerRise.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 290f))
            } else {
                if (miniDismissedBySwipe) {
                    miniPlayerRise.snapTo(0f)
                    miniSwipeX.snapTo(0f)
                } else {
                    miniPlayerRise.animateTo(0f, spring(dampingRatio = 0.94f, stiffness = 540f))
                }
            }
        }
        val miniSwipeFade = (1f - (abs(miniSwipeX.value) / (miniSwipeDismissPx * 1.8f))).coerceIn(0f, 1f)
        val miniPlayerAlpha = ((miniPlayerRise.value / 0.35f).coerceIn(0f, 1f)) * miniSwipeFade
        val miniPlayerBlurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ((1f - miniPlayerRise.value.coerceIn(0f, 1f)) * 7f).dp
        } else {
            0.dp
        }

        if (displayCurrentTrack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        enabled = showMiniPlayer,
                        state = rememberDraggableState { delta ->
                            scope.launch { miniSwipeX.snapTo(miniSwipeX.value + delta) }
                        },
                        onDragStopped = { velocity ->
                            val dismissRight = miniSwipeX.value > miniSwipeDismissPx || velocity > 800f
                            val dismissLeft = miniSwipeX.value < -miniSwipeDismissPx || velocity < -800f
                            if (dismissRight || dismissLeft) {
                                scope.launch {
                                    val target = if (dismissRight) miniSwipeOffScreenPx else -miniSwipeOffScreenPx
                                    miniSwipeX.animateTo(target, tween(180, easing = FastOutSlowInEasing))
                                    miniDismissedBySwipe = true
                                    isMiniPlayerDismissed = true
                                }
                            } else {
                                scope.launch {
                                    miniSwipeX.animateTo(0f, spring(0.80f, 420f))
                                }
                            }
                        }
                    )
                    .graphicsLayer {
                        alpha = miniPlayerAlpha
                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                        translationX = miniSwipeX.value
                        translationY = (1f - miniPlayerRise.value) * 44.dp.toPx()
                        scaleX = 0.86f + (0.14f * miniPlayerRise.value)
                        scaleY = 0.58f + (0.42f * miniPlayerRise.value)
                    }
                    .then(
                        if (miniPlayerBlurDp > 0.5.dp) Modifier.blur(miniPlayerBlurDp) else Modifier
                    )
            ) {
                if (miniPlayerAlpha > 0.01f) {
                    WhenPlayingWidget(
                        currentTrack = displayCurrentTrack,
                        isPlaying = isPlaying,
                        progressFlow = playerManager.progress,
                        onTogglePlay = { playerManager.togglePlay() },
                        onNextTrack = { playerManager.skipToNext() },
                        onOpenPlayer = { isPlayerExpanded = true },
                        hazeState = rootHazeState
                    )
                }
            }
        }

        // ── Bottom Glass Navigation Dock ──
        val showBottomNav = !isPlayerExpanded && !isLocalArtistsOpen
        val bottomNavAlpha by animateFloatAsState(
            targetValue = if (showBottomNav) 1f else 0f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            label = "bottom_nav_alpha"
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    alpha = bottomNavAlpha
                }
        ) {
            if (bottomNavAlpha > 0.01f) {
                BottomNav(
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                    isPlaying = isPlaying,
                    hazeState = rootHazeState
                )
            }
        }

        // ── FullScreen Player (Animated Slide-up overlay with dedicated Haze) ──
        AnimatedVisibility(
            visible = isPlayerExpanded,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f)
            ) + fadeOut()
        ) {
            if (displayCurrentTrack != null) {
                val currentPositionMs by playerManager.currentPositionMs.collectAsStateWithLifecycle()
                FullScreenPlayer(
                    track = displayCurrentTrack,
                    isPlaying = isPlaying,
                    currentTimeSec = (currentPositionMs / 1000).toInt(),
                    durationSec = displayCurrentTrack.duration,
                    onBack = { isPlayerExpanded = false },
                    onTogglePlay = { playerManager.togglePlay() },
                    onNextTrack = { playerManager.skipToNext() },
                    onPreviousTrack = { playerManager.skipToPrevious() },
                    onSeek = { playerManager.seekToProgress(it) },
                    onSeekToMs = { playerManager.seekToPositionMs(it) },
                    onAddToPlaylist = { track ->
                        trackForPlaylistDialog = track
                    },
                    isShuffle = isShuffle,
                    repeatMode = when (exoRepeatMode) {
                        Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                        Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                        else -> RepeatModeState.OFF
                    },
                    onToggleShuffle = { playerManager.toggleShuffle() },
                    onToggleRepeat = { playerManager.toggleRepeat() }
                )
            }
        }

        // ── Modals & Liquid Glass Sheets Layer ──
        ReplayModal(
            isOpen = showReplayModal,
            onClose = { showReplayModal = false },
            tracks = syncedTracksList,
            recentTracks = syncedRecentTracks,
            currentTrack = displayCurrentTrack,
            isPlaying = isPlaying,
            onPlayTrack = { track, queue ->
                if (!tracksList.any { it.id == track.id }) {
                    tracksList.add(0, track)
                }
                scope.launch { prefsRepo.addRecentTrack(track) }
                playerManager.playTrack(track, queue)
            },
            onToggleLike = { track ->
                scope.launch { prefsRepo.toggleLike(track.id) }
            },
            onToggleDownload = { track ->
                scope.launch { prefsRepo.toggleDownload(track.id) }
            },
            onAddToPlaylist = { track ->
                trackForPlaylistDialog = track
            }
        )

        ArtistDetailSheetModal(
            artist = selectedArtist,
            currentTrack = displayCurrentTrack,
            isPlaying = isPlaying,
            onDismiss = { selectedArtist = null },
            onPlayQueue = { track, queue ->
                scope.launch { prefsRepo.addRecentTrack(track) }
                playerManager.playTrack(track, queue)
                selectedArtist = null
                isMiniPlayerDismissed = false
                isPlayerExpanded = true
            },
            onToggleLike = { track ->
                scope.launch { prefsRepo.toggleLike(track.id) }
            },
            onToggleDownload = { track ->
                scope.launch { prefsRepo.toggleDownload(track.id) }
            },
            onAddToPlaylist = { track ->
                trackForPlaylistDialog = track
            }
        )

        SocialAccountModal(
            isOpen = showSocialModal,
            onClose = { showSocialModal = false },
            onOpenSettings = {
                showSocialModal = false
                showSettingsModal = true
            },
            likedCount = likedCount,
            downloadedCount = downloadedCount
        )

        SettingsModal(
            isOpen = showSettingsModal,
            onClose = { showSettingsModal = false },
            isNationalNet = isNationalNet,
            onToggleNationalNet = { enabled ->
                scope.launch { prefsRepo.setNationalNet(enabled) }
                GlassToastManager.show(
                    title = if (enabled) strings.toastIrNetEnabled else strings.toastIrNetDisabled,
                    type = GlassToastType.INFO
                )
            },
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            currentLanguage = LocalAppLanguage.current,
            onSelectLanguage = { lang ->
                scope.launch { prefsRepo.setAppLanguage(lang.code) }
            }
        )

        AskListLibraryModal(
            isOpen = showAskListModal,
            onClose = { showAskListModal = false },
            onSelectLibrary = { /* handled */ }
        )

        // ── iOS-style "Add to Playlist / Favorites" Bottom Sheet ──
        if (trackForPlaylistDialog != null) {
            AddToPlaylistSheet(
                track = trackForPlaylistDialog,
                isLiked = trackForPlaylistDialog?.let { likedIds.contains(it.id) } ?: false,
                isDownloaded = trackForPlaylistDialog?.let { downloadedIds.contains(it.id) } ?: false,
                playlists = userLibraries.toSet(),
                playlistsMap = playlistsMap,
                onToggleLike = { track -> handleToggleLike(track) },
                onToggleDownload = { track -> handleToggleDownload(track) },
                onTogglePlaylist = { playlistName, track ->
                    val wasIn = playlistsMap[playlistName]?.any { it.id == track.id } == true
                    scope.launch { prefsRepo.toggleTrackInPlaylist(playlistName, track) }
                    GlassToastManager.show(
                        title = if (wasIn) strings.toastRemovedFromPlaylist(playlistName) else strings.toastAddedToPlaylist(playlistName),
                        description = track.title,
                        type = if (wasIn) GlassToastType.INFO else GlassToastType.SUCCESS
                    )
                },
                onCreatePlaylist = { newName ->
                    scope.launch { prefsRepo.createPlaylist(newName) }
                    GlassToastManager.show(
                        title = strings.toastCreatedPlaylist(newName),
                        type = GlassToastType.SUCCESS
                    )
                },
                onDismiss = { trackForPlaylistDialog = null },
                hazeState = rootHazeState
            )
        }

        // ── Liquid Glass Synchronized Lyrics Sheet ──
        if (showLyricsSheet && displayCurrentTrack != null) {
            val currentPositionMs by playerManager.currentPositionMs.collectAsStateWithLifecycle()
            LyricsSheet(
                track = displayCurrentTrack,
                currentTimeSec = (currentPositionMs / 1000).toInt(),
                durationSec = displayCurrentTrack.duration,
                onSeek = { playerManager.seekToProgress(it) },
                onSeekToMs = { playerManager.seekToPositionMs(it) },
                onDismiss = { showLyricsSheet = false },
                hazeState = rootHazeState
            )
        }

        // ── Floating Liquid Glass Toast Stack (`liquidglass.onemorethink.dev/r/toast.json`) ──
        GlassToaster(
            hazeState = rootHazeState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
