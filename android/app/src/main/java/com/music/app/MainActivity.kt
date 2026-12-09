package com.music.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.drawable.BitmapDrawable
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.music.app.core.data.UserPreferencesRepository
import com.music.app.core.designsystem.components.BottomNav
import com.music.app.core.designsystem.components.NavTab
import com.music.app.core.designsystem.components.NetworkStatus
import com.music.app.core.designsystem.components.NetworkStatusToast
import com.music.app.core.designsystem.components.TopCapsule
import com.music.app.core.designsystem.localization.AppLanguage
import com.music.app.core.designsystem.localization.EnglishStrings
import com.music.app.core.designsystem.localization.LocalAppLanguage
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.localization.PersianStrings
import com.music.app.core.designsystem.theme.AppleMusicRed
import com.music.app.core.designsystem.theme.BackgroundDark
import com.music.app.core.designsystem.theme.BackgroundLight
import com.music.app.core.designsystem.theme.SepotifyMotion
import com.music.app.core.designsystem.theme.SepotifyTheme
import com.music.app.core.designsystem.theme.ensureContrastAccent
import com.music.app.core.media.MediaStoreScanner
import com.music.app.core.model.Track
import com.music.app.core.playback.MusicPlayerManager
import com.music.app.features.home.HomeScreen
import com.music.app.features.library.AskListLibraryModal
import com.music.app.features.library.LibraryScreen
import com.music.app.features.player.FullScreenPlayer
import com.music.app.features.player.GooeyMiniPlayerHost
import com.music.app.features.player.LyricsSheet
import com.music.app.features.player.RepeatModeState
import com.music.app.features.playlist.AddToPlaylistSheet
import com.music.app.features.search.SearchMode
import com.music.app.features.search.SearchScreen
import com.music.app.features.settings.SettingsModal
import com.music.app.features.social.SocialAccountModal
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var playerManager: MusicPlayerManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = false
        insetsController.isAppearanceLightNavigationBars = false

        playerManager = MusicPlayerManager(this)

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

            var rawAccent by remember { mutableStateOf(AppleMusicRed) }
            LaunchedEffect(currentTrack?.id, currentTrack?.coverUrl) {
                val track = currentTrack
                if (track == null) {
                    rawAccent = AppleMusicRed
                    return@LaunchedEffect
                }
                val fallback = track.gradientColors.firstOrNull() ?: AppleMusicRed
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

            SepotifyTheme(darkTheme = isDarkTheme, accentColor = animatedAccent) {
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
    var requestedSearchMode by remember { mutableStateOf<SearchMode?>(null) }
    var requestedSearchQuery by remember { mutableStateOf<String?>(null) }
    var searchRequestTrigger by remember { mutableIntStateOf(0) }
    var openLikedTrigger by remember { mutableIntStateOf(0) }
    var navbarRecoilPx by remember { mutableFloatStateOf(0f) }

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
    val isNationalNet by prefsRepo.isNationalNet.collectAsStateWithLifecycle(initialValue = false)
    val networkStatus by remember { mutableStateOf(NetworkStatus.IDLE) }

    // Modals & Sheets visibility
    var showSettingsModal by remember { mutableStateOf(false) }
    var showSocialModal by remember { mutableStateOf(false) }
    var showAskListModal by remember { mutableStateOf(false) }
    var trackForPlaylistDialog by remember { mutableStateOf<Track?>(null) }
    var showLyricsSheet by remember { mutableStateOf(false) }

    // Single stable Root HazeState covering the entire screen content
    val rootHazeState = remember { HazeState() }

    // Dedicated device-only track list strictly ordered by download/save timestamp descending.
    // Kept completely isolated from recentPlayedTracks so playing a song NEVER reorders Local!
    val deviceTracksList = remember { mutableStateListOf<Track>() }

    // Separate catalog of online / recently played tracks for Home & Library
    val onlinePlayedTracksList = remember { mutableStateListOf<Track>() }

    LaunchedEffect(recentPlayedTracks) {
        if (recentPlayedTracks.isNotEmpty()) {
            val existingOnlineIds = onlinePlayedTracksList.map { it.id }.toSet()
            val toAdd = recentPlayedTracks.filter {
                !it.id.startsWith("device-") && !it.url.startsWith("content://") && !existingOnlineIds.contains(it.id)
            }
            if (toAdd.isNotEmpty()) {
                onlinePlayedTracksList.addAll(0, toAdd)
            }
        }
    }

    val displayCurrentTrack = activePlayingTrack

    fun loadLocalTracks() {
        scope.launch(Dispatchers.IO) {
            val localTracks = MediaStoreScanner.scanDeviceAudio(context)
            withContext(Dispatchers.Main) {
                deviceTracksList.clear()
                deviceTracksList.addAll(localTracks)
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

    // Strictly ordered device tracks (download time descending) with live liked state
    val syncedDeviceTracks by remember {
        derivedStateOf {
            deviceTracksList.map { track ->
                track.copy(
                    isLiked = likedIds.contains(track.id),
                    isDownloaded = true
                )
            }
        }
    }

    // Combined library catalog (device tracks + played online tracks, deduplicated)
    val syncedTracksList by remember {
        derivedStateOf {
            val combined = LinkedHashMap<String, Track>()
            deviceTracksList.forEach { t ->
                combined[t.id] = t.copy(
                    isLiked = likedIds.contains(t.id),
                    isDownloaded = true
                )
            }
            onlinePlayedTracksList.forEach { t ->
                if (!combined.containsKey(t.id)) {
                    combined[t.id] = t.copy(
                        isLiked = likedIds.contains(t.id),
                        isDownloaded = downloadedIds.contains(t.id)
                    )
                }
            }
            combined.values.toList()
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = rootHazeState)
        ) {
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
                            hazeState = null,
                            onPlayTrack = { track ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, syncedTracksList)
                            },
                            onPlayQueue = { track, queue ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, queue)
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
                                requestedSearchMode = SearchMode.LOCAL
                                requestedSearchQuery = null
                                searchRequestTrigger++
                                activeTab = NavTab.SEARCH
                            },
                            playlistsMap = playlistsMap,
                            userLibraries = userLibraries.toSet(),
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
                    }

                    NavTab.SEARCH -> {
                        SearchScreen(
                            tracks = syncedTracksList,
                            deviceTracks = syncedDeviceTracks,
                            recentTracks = syncedRecentTracks,
                            currentTrack = displayCurrentTrack,
                            isPlaying = isPlaying,
                            hazeState = null,
                            onPlayTrack = { track, queue ->
                                val isDevice = track.id.startsWith("device-") || track.url.startsWith("content://")
                                if (!isDevice && !onlinePlayedTracksList.any { it.id == track.id }) {
                                    onlinePlayedTracksList.add(0, track)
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
                            requestTrigger = searchRequestTrigger
                        )
                    }

                    NavTab.LIBRARY -> {
                        LibraryScreen(
                            tracks = syncedTracksList,
                            deviceTracks = syncedDeviceTracks,
                            currentTrack = displayCurrentTrack,
                            isPlaying = isPlaying,
                            hazeState = null,
                            onPlayTrack = { track ->
                                scope.launch { prefsRepo.addRecentTrack(track) }
                                playerManager.playTrack(track, syncedTracksList)
                            },
                            onPlayQueue = { track, queue ->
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
                            },
                            playlistsMap = playlistsMap,
                            userLibraries = userLibraries.toSet(),
                            onCreatePlaylist = { name ->
                                scope.launch { prefsRepo.createPlaylist(name) }
                            },
                            onRenamePlaylist = { oldName, newName ->
                                scope.launch { prefsRepo.renamePlaylist(oldName, newName) }
                            },
                            onDeletePlaylist = { name ->
                                scope.launch { prefsRepo.deletePlaylist(name) }
                            },
                            openLikedTrigger = openLikedTrigger
                        )
                    }
                }
            }
        }

        // ── Apple Music iOS 26 TOP Progressive Blur ONLY (Bottom blur completely removed!) ──
        if (!isPlayerExpanded) {
            val bgColor = if (isDarkTheme) BackgroundDark else BackgroundLight
            val topBlurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.hazeChild(state = rootHazeState) {
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(bgColor.copy(alpha = if (isDarkTheme) 0.56f else 0.68f)),
                        blurRadius = 18.dp
                    )
                    progressive = HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f
                    )
                }
            } else {
                Modifier.background(
                    brush = Brush.verticalGradient(
                        0f to bgColor.copy(alpha = 0.94f),
                        0.6f to bgColor.copy(alpha = 0.68f),
                        1f to Color.Transparent
                    )
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(114.dp)
                    .then(topBlurMod)
            )
        }

        // ── Apple Music Top Header (over Top Progressive Blur) ──
        AnimatedVisibility(
            visible = !isPlayerExpanded,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(140)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val strings = LocalAppStrings.current
            TopCapsule(
                title = when (activeTab) {
                    NavTab.HOME -> strings.navHome
                    NavTab.SEARCH -> strings.navSearch
                    NavTab.LIBRARY -> strings.navLibrary
                },
                hazeState = rootHazeState,
                onProfileClick = { showSocialModal = true }
            )
        }

        // ── Network Status Toast ──
        NetworkStatusToast(
            status = networkStatus,
            message = playbackNotice,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp)
        )

        // ── Floating Mini Player with exact select.json Gooey Rise-Up Animation ──
        GooeyMiniPlayerHost(
            visible = !isPlayerExpanded && displayCurrentTrack != null,
            currentTrack = displayCurrentTrack,
            isPlaying = isPlaying,
            progressFlow = playerManager.progress,
            onTogglePlay = { playerManager.togglePlay() },
            onNextTrack = { playerManager.skipToNext() },
            onPreviousTrack = { playerManager.skipToPrevious() },
            onOpenPlayer = { isPlayerExpanded = true },
            onNavbarRecoilPx = { navbarRecoilPx = it },
            hazeState = rootHazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 88.dp)
        )

        // ── Apple Music iOS 26 Split Clear Liquid Glass Bottom Navigation Dock ──
        val showBottomNav = !isPlayerExpanded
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
                    hazeState = rootHazeState,
                    recoilOffsetPx = navbarRecoilPx
                )
            }
        }

        // ── FullScreen Player (Apple Music Now Playing Slide-up) ──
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

        // ── Modals & Sheets Layer ──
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

        AnimatedVisibility(
            visible = trackForPlaylistDialog != null,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MODAL)
            ) + fadeIn(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_MEDIUM)),
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST)
            ) + fadeOut(animationSpec = SepotifyMotion.uiTween(SepotifyMotion.DURATION_FAST))
        ) {
            if (trackForPlaylistDialog != null) {
                AddToPlaylistSheet(
                    track = trackForPlaylistDialog,
                    isLiked = trackForPlaylistDialog?.let { likedIds.contains(it.id) } ?: false,
                    isDownloaded = trackForPlaylistDialog?.let { downloadedIds.contains(it.id) } ?: false,
                    playlists = userLibraries.toSet(),
                    playlistsMap = playlistsMap,
                    onToggleLike = { track ->
                        scope.launch { prefsRepo.toggleLike(track.id) }
                    },
                    onToggleDownload = { track ->
                        scope.launch { prefsRepo.toggleDownload(track.id) }
                    },
                    onTogglePlaylist = { playlistName, track ->
                        scope.launch { prefsRepo.toggleTrackInPlaylist(playlistName, track) }
                    },
                    onCreatePlaylist = { newName ->
                        scope.launch { prefsRepo.createPlaylist(newName) }
                    },
                    onDismiss = { trackForPlaylistDialog = null },
                    hazeState = rootHazeState
                )
            }
        }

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
    }
}
