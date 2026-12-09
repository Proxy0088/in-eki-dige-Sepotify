package com.music.app.features.player

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.music.app.core.designsystem.components.GlassDropdownMenu
import com.music.app.core.designsystem.components.GlassMenuDivider
import com.music.app.core.designsystem.components.GlassMenuItem
import com.music.app.core.designsystem.components.rememberGlassMenuState
import com.music.app.core.designsystem.components.LiquidGlassButton
import com.music.app.core.designsystem.components.LiquidGlassSurface
import com.music.app.core.designsystem.components.LiquidGlassVariant
import com.music.app.core.designsystem.components.liquidGlassButtonEffect
import com.music.app.core.designsystem.components.rememberLiquidGlassGlowAlpha
import com.music.app.core.designsystem.components.rememberLiquidGlassPressState
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AccentAppleRed
import com.music.app.core.designsystem.theme.UbuntuFontFamily
import com.music.app.core.model.Track
import com.music.app.core.network.LyricsService
import com.music.app.core.network.TrackLyrics
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class RepeatModeState {
    OFF, ALL, ONE
}

data class LyricsLine(val text: String, val timeMs: Long)

fun getActiveLyricColor(dominant: Color, secondary: Color): Color {
    val src = if (secondary != Color.Unspecified && secondary.alpha > 0f) secondary else dominant
    val r = src.red
    val g = src.green
    val b = src.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val l = (max + min) / 2f
    val s = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * l - 1f))
    var h = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    if (h < 0f) h += 360f

    if (s < 0.16f) return Color.White

    return Color.hsl(h, 0.85f, 0.78f)
}

val SampleLyrics = listOf(
    LyricsLine("Walking through the glowing lights at night", 0),
    LyricsLine("Listening to the rhythm of the city sounds", 8000),
    LyricsLine("Feel the bass vibrating through the ground", 16000),
    LyricsLine("Lost inside the melody we found", 24000),
    LyricsLine("Stars are shining bright above the sky", 32000),
    LyricsLine("Every second passing slowly by", 40000),
    LyricsLine("Walking through the glowing lights at night", 48000),
    LyricsLine("Listening to the rhythm of the city sounds", 56000)
)

/**
 * Apple Music iOS & Web Inspired FullScreen Now Playing + Synced Lyrics View:
 * - Atmospheric album-art ambient blur backdrop
 * - Centered scaled Album Art stage (scales smoothly when playing vs. paused)
 * - Synced Apple Music style bold white lyrics view
 * - Clean white scrubber rail, unboxed Apple Music transport controls, and frosted glass pills
 */
@Composable
fun FullScreenPlayer(
    track: Track,
    isPlaying: Boolean,
    currentTimeSec: Int,
    durationSec: Int,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onSeek: (Float) -> Unit,
    onSeekToMs: ((Long) -> Unit)? = null,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    isShuffle: Boolean = false,
    repeatMode: RepeatModeState = RepeatModeState.OFF,
    onToggleShuffle: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val playerHazeState = remember { HazeState() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var isLiked by remember(track.id, track.isLiked) { mutableStateOf(track.isLiked) }
    var showLyrics by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    var realLyrics by remember(track.id) { mutableStateOf<TrackLyrics?>(null) }
    var isLoadingLyrics by remember(track.id) { mutableStateOf(false) }

    LaunchedEffect(track.id, showLyrics) {
        if (showLyrics && realLyrics == null) {
            isLoadingLyrics = true
            realLyrics = LyricsService.getLyrics(track.artist, track.title, durationSec)
            isLoadingLyrics = false
        }
    }

    // Dynamic Artwork Palette Colors for Atmospheric Background
    val fallbackHue = (track.title.hashCode() and 0xFFFF) % 360f
    var dynamicDominant by remember(track.id) { mutableStateOf(Color.hsl(fallbackHue, 0.65f, 0.32f)) }
    var dynamicSecondary by remember(track.id) { mutableStateOf(Color.hsl((fallbackHue + 48f) % 360f, 0.78f, 0.42f)) }

    LaunchedEffect(track.id, track.coverUrl) {
        val cover = track.coverUrl
        if (!cover.isNullOrEmpty()) {
            try {
                val loader = context.imageLoader
                val request = ImageRequest.Builder(context)
                    .data(cover)
                    .allowHardware(false)
                    .size(120, 120)
                    .build()
                val result = (loader.execute(request) as? SuccessResult)?.drawable
                val bitmap = (result as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = withContext(Dispatchers.Default) {
                        Palette.from(bitmap).generate()
                    }
                    val dominant = palette.darkVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                    val secondary = palette.vibrantSwatch?.rgb
                        ?: palette.darkMutedSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb

                    if (dominant != null) dynamicDominant = Color(dominant)
                    if (secondary != null) dynamicSecondary = Color(secondary)
                }
            } catch (_: Exception) {}
        }
    }

    val animatedDominant by animateColorAsState(
        targetValue = dynamicDominant,
        animationSpec = tween(durationMillis = 700),
        label = "dominant_color"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = dynamicSecondary,
        animationSpec = tween(durationMillis = 700),
        label = "secondary_color"
    )

    val currentRatio = if (isDraggingSlider) {
        dragProgress
    } else {
        if (durationSec > 0) (currentTimeSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f) else 0f
    }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.87f,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.78f),
        label = "apple_artwork_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 48) {
                        onBack()
                    }
                }
            }
    ) {
        // ── 1. Blurred Atmospheric Album Art Backdrop + Subtle Halos ──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = playerHazeState)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                animatedDominant.copy(alpha = 0.92f),
                                animatedSecondary.copy(alpha = 0.72f),
                                Color(0xFF0E0E12)
                            )
                        )
                    )
            ) {
                if (!track.coverUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.32f)
                            .blur(48.dp)
                    )
                }
            }

            AmbientHalos(
                dominantColor = animatedDominant,
                secondaryColor = animatedSecondary,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.5f to Color.Black.copy(alpha = 0.25f),
                            1f to Color.Black.copy(alpha = 0.65f)
                        )
                    )
            )
        }

        // ── 2. Foreground Content ──
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Apple Music Drag Handle + Collapse / Options Row
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.36f))
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassButton(
                        onClick = onBack,
                        size = 38.dp,
                        icon = Icons.Rounded.KeyboardArrowDown,
                        iconSize = 24.dp,
                        hazeState = playerHazeState,
                        variant = LiquidGlassVariant.ClearGlass,
                        tint = Color.White,
                        contentDescription = strings.collapseDesc
                    )

                    if (showLyrics) {
                        // Compact track header when Lyrics are open (matches Apple Music Web/iOS Lyrics view)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(track.gradientColors)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!track.coverUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = track.coverUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = track.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Box {
                        val playerMenuState = rememberGlassMenuState()

                        LiquidGlassButton(
                            onClick = { playerMenuState.toggle() },
                            size = 38.dp,
                            icon = Icons.Rounded.MoreHoriz,
                            iconSize = 20.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = strings.optionsDesc
                        )

                        GlassDropdownMenu(
                            expanded = playerMenuState.expanded,
                            onDismissRequest = { playerMenuState.dismiss() },
                            hazeState = playerHazeState
                        ) {
                            GlassMenuItem(
                                text = strings.lyricsUpper,
                                icon = Icons.Rounded.Lyrics,
                                isSelected = showLyrics,
                                onClick = {
                                    playerMenuState.dismiss()
                                    showLyrics = !showLyrics
                                }
                            )
                            if (onAddToPlaylist != null) {
                                GlassMenuItem(
                                    text = strings.addToPlaylist,
                                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                    onClick = {
                                        playerMenuState.dismiss()
                                        onAddToPlaylist(track)
                                    }
                                )
                            }
                            GlassMenuItem(
                                text = strings.likeDesc,
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                tint = if (isLiked) AccentAppleRed else null,
                                onClick = {
                                    playerMenuState.dismiss()
                                    isLiked = !isLiked
                                }
                            )
                            GlassMenuDivider()
                            GlassMenuItem(
                                text = strings.shuffle,
                                icon = Icons.Rounded.Shuffle,
                                isSelected = isShuffle,
                                onClick = {
                                    playerMenuState.dismiss()
                                    onToggleShuffle()
                                }
                            )
                            GlassMenuItem(
                                text = when (repeatMode) {
                                    RepeatModeState.ONE -> "${strings.more}: 1"
                                    RepeatModeState.ALL -> "${strings.more}: All"
                                    else -> "Repeat"
                                },
                                icon = if (repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                isSelected = repeatMode != RepeatModeState.OFF,
                                onClick = {
                                    playerMenuState.dismiss()
                                    onToggleRepeat()
                                }
                            )
                        }
                    }
                }
            }

            // Center Stage: Apple Music Framed Artwork OR Synced Lyrics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "player_stage_mode"
                ) { lyricsVisible ->
                    if (!lyricsVisible) {
                        // Centered Scaled Album Art
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val artShape = RoundedCornerShape(16.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = artworkScale
                                        scaleY = artworkScale
                                    }
                                    .shadow(
                                        elevation = if (isPlaying) 28.dp else 10.dp,
                                        shape = artShape,
                                        spotColor = Color.Black.copy(alpha = 0.65f)
                                    )
                                    .clip(artShape)
                                    .background(Brush.linearGradient(track.gradientColors))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), artShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { showLyrics = true }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                var hasArt by remember(track.id) { mutableStateOf(false) }
                                if (!track.coverUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = track.coverUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        onSuccess = { hasArt = true },
                                        onError = { hasArt = false }
                                    )
                                }
                                if (!hasArt) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(72.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Apple Music Web/iOS Synced Lyrics View (bold white active line, dimmed inactive lines)
                        val listState = rememberLazyListState()
                        val lyricLines = realLyrics?.lines ?: emptyList()
                        val curMs = currentTimeSec * 1000L

                        val activeIdx = remember(curMs, lyricLines) {
                            if (lyricLines.isEmpty()) -1
                            else {
                                var found = -1
                                for (i in lyricLines.indices.reversed()) {
                                    if (curMs >= lyricLines[i].timeMs) {
                                        found = i
                                        break
                                    }
                                }
                                if (found == -1 && lyricLines.isNotEmpty()) 0 else found
                            }
                        }

                        LaunchedEffect(activeIdx) {
                            if (activeIdx >= 0 && activeIdx < lyricLines.size) {
                                val target = (activeIdx - 2).coerceAtLeast(0)
                                listState.animateScrollToItem(target)
                            }
                        }

                        if (isLoadingLyrics) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                            }
                        } else if (lyricLines.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { showLyrics = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.noLyricsAvailable,
                                    fontFamily = UbuntuFontFamily,
                                    fontSize = 16.sp,
                                    color = Color.White.copy(alpha = 0.70f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                itemsIndexed(lyricLines) { index, line ->
                                    val isCurrent = index == activeIdx
                                    val textAlpha by animateFloatAsState(
                                        targetValue = if (isCurrent) 1.0f else 0.42f,
                                        animationSpec = tween(220),
                                        label = "lyric_alpha_$index"
                                    )

                                    Text(
                                        text = line.text,
                                        fontFamily = UbuntuFontFamily,
                                        fontSize = if (isCurrent) 24.sp else 20.sp,
                                        lineHeight = if (isCurrent) 31.sp else 27.sp,
                                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = Color.White.copy(alpha = textAlpha),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (onSeekToMs != null) {
                                                    onSeekToMs(line.timeMs)
                                                } else {
                                                    val safeDurationMs = durationSec.coerceAtLeast(1) * 1000f
                                                    onSeek((line.timeMs / safeDurationMs).coerceIn(0f, 0.999f))
                                                }
                                            }
                                            .padding(vertical = 4.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls Area (Track Info + White Apple Scrubber + Unboxed Transport + Utility Pills)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                if (!showLyrics) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontFamily = UbuntuFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = track.artist,
                                fontSize = 16.sp,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidGlassButton(
                                onClick = {
                                    if (onAddToPlaylist != null) {
                                        onAddToPlaylist(track)
                                    } else {
                                        isLiked = !isLiked
                                    }
                                },
                                size = 38.dp,
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                iconSize = 19.dp,
                                tint = if (isLiked) AccentAppleRed else Color.White,
                                hazeState = playerHazeState,
                                variant = LiquidGlassVariant.ClearGlass,
                                contentDescription = strings.likeDesc
                            )
                        }
                    }
                }

                // ── Apple Music Scrubber Slider (White capsule track, expands slightly on drag) ──
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val railHeight by animateDpAsState(
                        targetValue = if (isDraggingSlider) 10.dp else 6.dp,
                        animationSpec = tween(150),
                        label = "scrubber_height"
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .pointerInput(track.id) {
                                    detectTapGestures { offset ->
                                        val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        onSeek(ratio)
                                    }
                                }
                                .pointerInput(track.id) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { offset ->
                                            isDraggingSlider = true
                                            dragProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        },
                                        onDragEnd = {
                                            isDraggingSlider = false
                                            onSeek(dragProgress)
                                        },
                                        onDragCancel = {
                                            isDraggingSlider = false
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            val newProg = (dragProgress + dragAmount / size.width.toFloat()).coerceIn(0f, 1f)
                                            dragProgress = newProg
                                            onSeek(newProg)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(railHeight)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.24f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(fraction = currentRatio.coerceAtLeast(0.01f))
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val curSec = if (isDraggingSlider) (dragProgress * durationSec).toInt() else currentTimeSec
                            val remSec = (durationSec - curSec).coerceAtLeast(0)

                            Text(
                                text = "%d:%02d".format(curSec / 60, curSec % 60),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "-%d:%02d".format(remSec / 60, remSec % 60),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // ── Apple Music Unboxed Center Transport Row (Previous, Large Play/Pause, Next) ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileTransportIcon(
                        onClick = onPreviousTrack,
                        icon = Icons.Rounded.SkipPrevious,
                        iconSize = 38.dp,
                        contentDescription = strings.previousTrack
                    )

                    TactileTransportIcon(
                        onClick = onTogglePlay,
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        iconSize = 54.dp,
                        contentDescription = if (isPlaying) strings.pause else strings.play
                    )

                    TactileTransportIcon(
                        onClick = onNextTrack,
                        icon = Icons.Rounded.SkipNext,
                        iconSize = 38.dp,
                        contentDescription = strings.nextTrack
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // ── Secondary Utility Row: Lyrics, Shuffle, Audio Quality, Repeat ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClearGlassPillButton(
                        onClick = { showLyrics = !showLyrics },
                        hazeState = playerHazeState,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        isHighlighted = showLyrics
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showLyrics) Icons.Rounded.ChatBubble else Icons.Rounded.ChatBubbleOutline,
                                contentDescription = strings.lyricsDesc,
                                tint = if (showLyrics) Color(0xFF141416) else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    ClearGlassPillButton(
                        onClick = onToggleShuffle,
                        hazeState = playerHazeState,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        isHighlighted = isShuffle
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = strings.shuffle,
                                tint = if (isShuffle) Color(0xFF141416) else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    ClearGlassPillButton(
                        onClick = { /* audio mode */ },
                        hazeState = playerHazeState,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = strings.audioOutputDesc,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.audioBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f),
                                letterSpacing = 0.8.sp
                            )
                        }
                    }

                    ClearGlassPillButton(
                        onClick = onToggleRepeat,
                        hazeState = playerHazeState,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        isHighlighted = repeatMode != RepeatModeState.OFF
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (repeatMode) {
                                    RepeatModeState.ONE -> Icons.Rounded.RepeatOne
                                    else -> Icons.Rounded.Repeat
                                },
                                contentDescription = strings.repeatDesc,
                                tint = if (repeatMode != RepeatModeState.OFF) Color(0xFF141416) else Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TactileTransportIcon(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconSize: androidx.compose.ui.unit.Dp,
    contentDescription: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.65f),
        label = "transport_icon_scale"
    )

    Box(
        modifier = Modifier
            .size(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun ClearGlassPillButton(
    onClick: () -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    pressedScale: Float = 1.07f,
    isHighlighted: Boolean = false,
    showTopHighlight: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glassState = rememberLiquidGlassPressState()
    val glowAlpha = rememberLiquidGlassGlowAlpha(glassState.isPressed)

    LiquidGlassSurface(
        modifier = modifier
            .liquidGlassButtonEffect(glassState, pressSwellScale = pressedScale, maxPullDp = 5.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        hazeState = hazeState,
        shape = CircleShape,
        variant = if (isHighlighted) LiquidGlassVariant.ActivePill else LiquidGlassVariant.ClearGlass,
        customBaseColor = if (isHighlighted) Color.White.copy(alpha = 0.90f) else null,
        borderWidth = 1.dp,
        showTopHighlight = showTopHighlight,
        pressGlowAlpha = glowAlpha,
        pressGlowCenter = glassState.pressOffset,
        content = content
    )
}
