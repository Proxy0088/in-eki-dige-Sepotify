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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.music.app.core.designsystem.components.LiquidGlassButton
import com.music.app.core.designsystem.components.LiquidGlassPillButton
import com.music.app.core.designsystem.components.LiquidGlassVariant
import com.music.app.core.designsystem.localization.LocalAppStrings
import com.music.app.core.designsystem.theme.AppleMusicRed
import com.music.app.core.designsystem.theme.AudexFontFamily
import com.music.app.core.designsystem.theme.LocalIsDarkTheme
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

    // If artwork is monochromatic (black/white/gray), use crisp bright warm white
    if (s < 0.16f) return Color(0xFFFFFFFF)

    // Preserve the cover's signature hue with high luminosity for legibility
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
 * Apple Music iOS 26 Full-Screen Now Playing:
 * - Dynamic cover-art color mesh + ambient drifting halos behind a dedicated HazeState
 * - Iconic floating rounded-square artwork that smoothly breathes (1.0x playing / 0.86x paused)
 * - Full-stage synced Apple Music karaoke lyrics toggle
 * - Tactile expanding translucent scrubber bar (tap + drag)
 * - Crystal-clear refractive Liquid Glass buttons with gel swell, rubber-band pull & internal press light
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

    // Dynamic Artwork Palette Colors for the Apple Music living mesh background
    val fallbackHue = (track.title.hashCode() and 0xFFFF) % 360f
    var dynamicDominant by remember(track.id) {
        mutableStateOf(
            track.gradientColors.firstOrNull() ?: Color.hsl(fallbackHue, 0.72f, 0.36f)
        )
    }
    var dynamicSecondary by remember(track.id) {
        mutableStateOf(
            track.gradientColors.lastOrNull() ?: Color.hsl((fallbackHue + 48f) % 360f, 0.80f, 0.44f)
        )
    }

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
                    val dominant = palette.dominantSwatch?.rgb
                        ?: palette.vibrantSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                        ?: palette.mutedSwatch?.rgb
                    val secondary = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.darkVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb

                    if (dominant != null) dynamicDominant = Color(dominant)
                    if (secondary != null) dynamicSecondary = Color(secondary)
                }
            } catch (_: Exception) {
            }
        }
    }

    val animatedDominant by animateColorAsState(
        targetValue = dynamicDominant,
        animationSpec = tween(durationMillis = 800),
        label = "player_dominant"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = dynamicSecondary,
        animationSpec = tween(durationMillis = 800),
        label = "player_secondary"
    )

    // Apple Music signature artwork scale: full size when playing, softly recessed when paused
    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.86f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow
        ),
        label = "artwork_breath_scale"
    )

    val scrubberHeight by animateDpAsState(
        targetValue = if (isDraggingSlider) 11.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "scrubber_height"
    )

    val currentRatio = if (isDraggingSlider) {
        dragProgress
    } else {
        if (durationSec > 0) (currentTimeSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f) else 0f
    }

    // Force dark-backdrop glass optics inside Now Playing regardless of Light/Dark app theme
    CompositionLocalProvider(LocalIsDarkTheme provides true) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0E))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 46f) {
                            onBack()
                        }
                    }
                }
        ) {
            // ── 1. Living Apple Music Cover Mesh Background (Haze Source) ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = playerHazeState)
            ) {
                // Softly blurred full-bleed cover wash for vibrant Liquid Glass refraction
                if (!track.coverUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.35f
                                scaleY = 1.35f
                                alpha = 0.55f
                            }
                            .blur(64.dp)
                    )
                }

                // Multi-stop dynamic artwork mesh overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to animatedDominant.copy(alpha = 0.72f),
                                0.42f to animatedSecondary.copy(alpha = 0.48f),
                                0.78f to Color(0xCC0D0E14),
                                1.0f to Color(0xF008090D)
                            )
                        )
                )

                // Drifting luminous ambient orbs refracting brightly through the Clear Glass buttons
                AmbientHalos(
                    dominantColor = animatedDominant,
                    secondaryColor = animatedSecondary,
                    haloIntensity = 0.62f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // ── 2. Foreground Apple Music iOS 26 Now Playing Layout ──
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Sheet Grabber + Minimal Clear Glass Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // iOS Sheet Grabber Handle
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.34f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onBack
                            )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassButton(
                            onClick = onBack,
                            size = 40.dp,
                            icon = Icons.Filled.KeyboardArrowDown,
                            iconSize = 24.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = strings.collapseDesc
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (showLyrics) strings.lyricsUpper else strings.nowPlayingUpper,
                                fontFamily = AudexFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.62f),
                                letterSpacing = 1.2.sp
                            )
                        }

                        LiquidGlassButton(
                            onClick = { onAddToPlaylist?.invoke(track) },
                            size = 40.dp,
                            icon = Icons.Filled.MoreHoriz,
                            iconSize = 20.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = strings.optionsDesc
                        )
                    }
                }

                // ── Center Stage: Floating Square Album Art <-> Synced Apple Music Lyrics ──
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
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260))) togetherWith
                                (fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(200)))
                        },
                        label = "artwork_lyrics_stage"
                    ) { lyricsVisible ->
                        if (!lyricsVisible) {
                            // Iconic Apple Music Floating Square Album Art
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = artworkScale
                                        scaleY = artworkScale
                                    }
                                    .shadow(
                                        elevation = if (isPlaying) 32.dp else 14.dp,
                                        shape = RoundedCornerShape(18.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.72f),
                                        spotColor = animatedDominant.copy(alpha = 0.65f)
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(animatedDominant, animatedSecondary)
                                        )
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        color = Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { showLyrics = true }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!track.coverUrl.isNullOrEmpty()) {
                                    AsyncImage(
                                        model = track.coverUrl,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(72.dp)
                                    )
                                }
                            }
                        } else {
                            // Full-Stage Apple Music Bold Left-Aligned Synced Lyrics
                            val listState = rememberLazyListState()
                            val lyricLines = realLyrics?.lines ?: emptyList()
                            val curMs = currentTimeSec * 1000L
                            val activeGlowColor = remember(animatedDominant, animatedSecondary) {
                                getActiveLyricColor(animatedDominant, animatedSecondary)
                            }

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

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .border(
                                        width = 0.75.dp,
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(22.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoadingLyrics) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(30.dp),
                                        color = Color.White,
                                        strokeWidth = 2.5.dp
                                    )
                                } else if (lyricLines.isEmpty()) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { showLyrics = false }
                                            )
                                            .padding(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.45f),
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = strings.noLyricsAvailable,
                                            fontFamily = AudexFontFamily,
                                            fontSize = 15.sp,
                                            color = Color.White.copy(alpha = 0.72f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        itemsIndexed(lyricLines) { index, line ->
                                            val isCurrent = index == activeIdx
                                            val lineColor by animateColorAsState(
                                                targetValue = if (isCurrent) {
                                                    Color.White
                                                } else if (index < activeIdx) {
                                                    Color.White.copy(alpha = 0.34f)
                                                } else {
                                                    activeGlowColor.copy(alpha = 0.42f)
                                                },
                                                animationSpec = tween(220),
                                                label = "lyric_color"
                                            )
                                            Text(
                                                text = line.text,
                                                fontFamily = AudexFontFamily,
                                                fontSize = if (isCurrent) 24.sp else 18.sp,
                                                lineHeight = if (isCurrent) 31.sp else 24.sp,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                                color = lineColor,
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
                }

                // ── Bottom Controls Block ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    // 1. Track Title, Artist & Favorite Clear Glass Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = track.title,
                                fontFamily = AudexFontFamily,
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
                                fontFamily = AudexFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        LiquidGlassButton(
                            onClick = {
                                isLiked = !isLiked
                                onAddToPlaylist?.invoke(track)
                            },
                            size = 40.dp,
                            icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            iconSize = 20.dp,
                            tint = if (isLiked) AppleMusicRed else Color.White,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            contentDescription = strings.likeDesc
                        )
                    }

                    // 2. Apple Music Expanding Translucent Scrubber (Tap + Drag)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .pointerInput(durationSec) {
                                detectTapGestures { offset ->
                                    val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    dragProgress = ratio
                                    onSeek(ratio)
                                }
                            }
                            .pointerInput(durationSec) {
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
                        // Glass track capsule
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(scrubberHeight)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction = currentRatio.coerceAtLeast(0.01f))
                                    .clip(CircleShape)
                                    .background(
                                        if (isDraggingSlider) Color.White else Color.White.copy(alpha = 0.88f)
                                    )
                            )
                        }
                    }

                    // Time indicators + subtle lossless badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val curSec = if (isDraggingSlider) (dragProgress * durationSec).toInt() else currentTimeSec
                        val remSec = (durationSec - curSec).coerceAtLeast(0)

                        Text(
                            text = "%d:%02d".format(curSec / 60, curSec % 60),
                            fontSize = 12.sp,
                            fontFamily = AudexFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.62f)
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = strings.audioBadge,
                                fontSize = 10.sp,
                                fontFamily = AudexFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.72f),
                                letterSpacing = 0.7.sp
                            )
                        }

                        Text(
                            text = "-%d:%02d".format(remSec / 60, remSec % 60),
                            fontSize = 12.sp,
                            fontFamily = AudexFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // 3. Primary Apple Music Transport Controls (Clear Liquid Glass Buttons)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassButton(
                            onClick = onPreviousTrack,
                            size = 58.dp,
                            icon = Icons.Filled.SkipPrevious,
                            iconSize = 30.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = strings.previousTrack
                        )

                        LiquidGlassButton(
                            onClick = onTogglePlay,
                            size = 76.dp,
                            icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            iconSize = 38.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = if (isPlaying) strings.pause else strings.play
                        )

                        LiquidGlassButton(
                            onClick = onNextTrack,
                            size = 58.dp,
                            icon = Icons.Filled.SkipNext,
                            iconSize = 30.dp,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            tint = Color.White,
                            contentDescription = strings.nextTrack
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // 4. Bottom Apple Music Utility Bar (Lyrics, Shuffle, Audio Output, Repeat)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Lyrics Clear Glass Pill
                        LiquidGlassPillButton(
                            onClick = { showLyrics = !showLyrics },
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            customBaseColor = if (showLyrics) Color.White.copy(alpha = 0.24f) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = strings.lyricsDesc,
                                    tint = if (showLyrics) Color.White else Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Shuffle Clear Glass Pill
                        LiquidGlassPillButton(
                            onClick = onToggleShuffle,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            customBaseColor = if (isShuffle) AppleMusicRed.copy(alpha = 0.28f) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = strings.shuffle,
                                    tint = if (isShuffle) AppleMusicRed else Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // Audio Output Clear Glass Pill
                        LiquidGlassPillButton(
                            onClick = { onAddToPlaylist?.invoke(track) },
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            modifier = Modifier
                                .weight(1.25f)
                                .height(44.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Headphones,
                                    contentDescription = strings.audioOutputDesc,
                                    tint = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.originalTrack,
                                    fontFamily = AudexFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Repeat Clear Glass Pill
                        LiquidGlassPillButton(
                            onClick = onToggleRepeat,
                            hazeState = playerHazeState,
                            variant = LiquidGlassVariant.ClearGlass,
                            customBaseColor = if (repeatMode != RepeatModeState.OFF) AppleMusicRed.copy(alpha = 0.28f) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (repeatMode) {
                                        RepeatModeState.ONE -> Icons.Filled.RepeatOne
                                        else -> Icons.Filled.Repeat
                                    },
                                    contentDescription = strings.repeatDesc,
                                    tint = if (repeatMode != RepeatModeState.OFF) AppleMusicRed else Color.White.copy(alpha = 0.78f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
