package com.music.app.core.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.music.app.MainActivity
import com.music.app.core.network.VpnResilientHttp
import com.music.app.core.network.newpipe.StreamResolver
import com.music.app.core.playback.datasource.YouTubeDataSourceFactory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class PlaybackService : MediaSessionService() {

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    @OptIn(UnstableApi::class)
    private var audioCache: SimpleCache? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        // Use the shared VPN-resilient OkHttpClient for ExoPlayer audio streaming,
        // matching native Innertube User-Agents on googlevideo.com URLs to avoid HTTP 403 mismatches.
        val defaultBrowserUa = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
        val playbackHttpClient = VpnResilientHttp.newBuilder()
            .addInterceptor { chain ->
                val req = chain.request()
                val urlStr = req.url.toString()
                val ua = when {
                    urlStr.contains("googlevideo.com") && urlStr.contains("c=IOS") ->
                        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
                    urlStr.contains("googlevideo.com") && urlStr.contains("c=ANDROID_VR") ->
                        "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; Quest 3) gzip"
                    else -> null
                }
                if (ua != null) {
                    chain.proceed(req.newBuilder().header("User-Agent", ua).build())
                } else {
                    chain.proceed(req)
                }
            }
            .build()

        val httpDataSourceFactory = OkHttpDataSource.Factory(playbackHttpClient)
            .setUserAgent(defaultBrowserUa)

        val upstreamFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)
        val youtubeDataSourceFactory = YouTubeDataSourceFactory(
            upstreamFactory = upstreamFactory,
            resolver = { videoId, forceRefresh ->
                runBlocking(Dispatchers.IO) {
                    StreamResolver.resolveStreamUrl(videoId, forceRefresh)
                }
            }
        )

        // Bounded 100 MB LRU disk cache so seeks, replays, and VPN micro-drops never re-buffer
        val cacheDir = File(cacheDir, "exo_audio_cache")
        val cache = SimpleCache(
            cacheDir,
            LeastRecentlyUsedCacheEvictor(100L * 1024L * 1024L),
            StandaloneDatabaseProvider(this)
        )
        audioCache = cache

        val cachedDataSourceFactory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(youtubeDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(cachedDataSourceFactory)

        // Fast-start LoadControl: start playing at 550ms buffer, buffer up to 60s ahead for smooth VPN streaming
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 550,
                /* bufferForPlaybackAfterRebufferMs = */ 1_200
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player = exoPlayer

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = player
        if (player != null && (!player.playWhenReady || player.mediaItemCount == 0)) {
            stopSelf()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        try {
            audioCache?.release()
        } catch (_: Exception) {}
        audioCache = null
        super.onDestroy()
    }
}
