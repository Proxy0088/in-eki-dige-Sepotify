package com.music.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.music.app.core.media.AudioCoverFetcher
import com.music.app.core.network.VpnResilientHttp
import com.music.app.core.network.newpipe.NewPipeOkHttpDownloader
import com.music.app.core.network.newpipe.StreamResolver
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor

class SepotifyApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        // Monitor VPN/network changes so stale sockets & IP-bound stream URLs are refreshed
        VpnResilientHttp.addNetworkChangeListener { StreamResolver.clearCache() }
        VpnResilientHttp.registerNetworkMonitor(this)
        // Initialize NewPipeExtractor with custom OkHttp Downloader once at startup
        NewPipe.init(NewPipeOkHttpDownloader.getInstance())
        // Enable iOS client fallback to bypass YouTube bot detection (LOGIN_REQUIRED) on VPN IPs
        try {
            YoutubeStreamExtractor.setFetchIosClient(true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { VpnResilientHttp.client }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .components {
                add(AudioCoverFetcher.Factory(this@SepotifyApplication))
            }
            .crossfade(true)
            .build()
    }
}
