package com.music.app.core.network.newpipe

import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

object StreamResolver {
    private const val TAG = "StreamResolver"
    private const val CACHE_TTL_MS = 3 * 60 * 60 * 1000L // 3 hours
    private const val INVIDIOUS_LIST_TTL_MS = 30 * 60 * 1000L // 30 minutes
    private const val BOT_BLOCK_COOLDOWN_MS = 2 * 60 * 1000L // 2 minutes

    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val httpClient = com.music.app.core.network.VpnResilientHttp.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val probeClient = com.music.app.core.network.VpnResilientHttp.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .build()

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val racePool = Executors.newCachedThreadPool()

    private data class CachedStream(
        val url: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    private val streamCache = ConcurrentHashMap<String, CachedStream>()
    private val inFlightResolves = ConcurrentHashMap<String, Deferred<String?>>()
    private val trackToVideoIdMap = ConcurrentHashMap<String, String>()
    private val trackCandidatesMap = ConcurrentHashMap<String, List<String>>()

    @Volatile
    private var isRefreshingInvidiousList = false

    @Volatile
    private var dynamicInvidiousInstances: List<String> = emptyList()
    @Volatile
    private var invidiousListTimestamp: Long = 0L

    @Volatile
    private var lastBotBlockTimestamp: Long = 0L

    private fun getTrackKey(artist: String, title: String): String {
        return "${artist.lowercase().trim()}:::${title.lowercase().trim()}"
    }

    fun getCachedVideoId(trackId: String): String? = trackToVideoIdMap[trackId]

    /**
     * Finds YouTube videoId for a given track using official YouTube search.
     */
    suspend fun findMatchingVideoId(artist: String, title: String): String? = withContext(Dispatchers.IO) {
        val key = getTrackKey(artist, title)
        val cached = trackToVideoIdMap[key]
        if (!cached.isNullOrEmpty()) return@withContext cached

        val query = "$artist $title"
        try {
            ensureActive()
            val endpoint = "https://www.youtube.com/youtubei/v1/search"
            val postJson = JSONObject().apply {
                put(
                    "context",
                    JSONObject().apply {
                        put(
                            "client",
                            JSONObject().apply {
                                put("clientName", "WEB")
                                put("clientVersion", "2.20240101.00.00")
                                put("hl", "en")
                                put("gl", "US")
                            }
                        )
                    }
                )
                put("query", query)
            }

            val request = Request.Builder()
                .url(endpoint)
                .header("Content-Type", "application/json")
                .header("User-Agent", BROWSER_UA)
                .post(postJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null

                val body = response.body?.string() ?: return@withContext null
                val data = JSONObject(body)
                val sections = data.optJSONObject("contents")
                    ?.optJSONObject("twoColumnSearchResultsRenderer")
                    ?.optJSONObject("primaryContents")
                    ?.optJSONObject("sectionListRenderer")
                    ?.optJSONArray("contents") ?: return@withContext null

                val candidates = mutableListOf<String>()
                for (s in 0 until sections.length()) {
                    val sec = sections.optJSONObject(s) ?: continue
                    val items = sec.optJSONObject("itemSectionRenderer")?.optJSONArray("contents") ?: continue
                    for (i in 0 until items.length()) {
                        val it = items.optJSONObject(i) ?: continue
                        val v = it.optJSONObject("videoRenderer") ?: continue
                        val vid = v.optString("videoId")
                        if (vid.isNotEmpty() && !candidates.contains(vid)) {
                            candidates.add(vid)
                            if (candidates.size >= 4) break
                        }
                    }
                    if (candidates.size >= 4) break
                }

                if (candidates.isNotEmpty()) {
                    trackCandidatesMap[key] = candidates
                    val bestVid = candidates.first()
                    Log.i(TAG, "Matched '$query' -> candidates=${candidates.joinToString()}, best=$bestVid")
                    trackToVideoIdMap[key] = bestVid
                    return@withContext bestVid
                }
            }
            null
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "findMatchingVideoId failed for '$query': ${e.message}")
            null
        }
    }

    /**
     * Pre-match and warm videoId & stream cache for a track in the background.
     */
    suspend fun prefetchTrack(trackId: String, title: String, artist: String) = withContext(Dispatchers.IO) {
        try {
            val vid = findMatchingVideoId(artist, title)
            if (!vid.isNullOrEmpty()) {
                trackToVideoIdMap[trackId] = vid
                prefetch(vid)
            }
        } catch (_: Exception) {}
    }

    /**
     * Resolves the direct audio stream URL with the highest bitrate compatible with ExoPlayer.
     * Supports both direct videoIds and `itunes://...` queries.
     */
    suspend fun resolveStreamUrl(identifier: String, forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        val trimmed = identifier.removePrefix("yt-").trim()
        if (trimmed.isEmpty()) return@withContext null

        var videoId = trimmed
        var parsedArtist = ""
        var parsedTitle = ""

        if (trimmed.startsWith("itunes-") || trimmed.contains("artist=") || trimmed.contains("title=")) {
            try {
                val uri = Uri.parse(if (trimmed.startsWith("itunes://")) trimmed else "itunes://$trimmed")
                val trackId = uri.host ?: uri.path?.removePrefix("/") ?: trimmed
                parsedArtist = uri.getQueryParameter("artist")?.let { URLDecoder.decode(it, "UTF-8") } ?: ""
                parsedTitle = uri.getQueryParameter("title")?.let { URLDecoder.decode(it, "UTF-8") } ?: ""

                var matchedVid = trackToVideoIdMap[trackId]
                if (matchedVid.isNullOrEmpty() && parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
                    matchedVid = trackToVideoIdMap[getTrackKey(parsedArtist, parsedTitle)]
                }
                if (matchedVid.isNullOrEmpty() && parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
                    matchedVid = findMatchingVideoId(parsedArtist, parsedTitle)
                }

                if (!matchedVid.isNullOrEmpty()) {
                    trackToVideoIdMap[trackId] = matchedVid
                    videoId = matchedVid
                } else {
                    Log.w(TAG, "Could not match YouTube videoId for iTunes track: $trimmed")
                    // Try Audius directly if YouTube search returned nothing
                    if (parsedTitle.isNotEmpty()) {
                        resolveViaAudius(parsedArtist, parsedTitle)?.let { return@withContext it }
                    }
                    return@withContext null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing itunes identifier: $trimmed", e)
                return@withContext null
            }
        }

        if (!forceRefresh) {
            val cached = streamCache[videoId]
            if (cached != null && (System.currentTimeMillis() - cached.timestamp < CACHE_TTL_MS)) {
                return@withContext cached.url
            }
            val existingJob = inFlightResolves[videoId]
            if (existingJob != null && existingJob.isActive) {
                return@withContext existingJob.await()
            }
        } else {
            streamCache.remove(videoId)
            inFlightResolves.remove(videoId)?.cancel()
        }

        val candidates = mutableListOf<String>()
        candidates.add(videoId)
        var trackKey = ""
        if (parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
            trackKey = getTrackKey(parsedArtist, parsedTitle)
            trackCandidatesMap[trackKey]?.let { candidates.addAll(it) }
        }
        val distinctCandidates = candidates.distinct()

        val resolveJob = bgScope.async {
            for (candId in distinctCandidates) {
                ensureActive()
                val resolvedUrl = resolveDirectVideoId(candId)
                if (!resolvedUrl.isNullOrEmpty()) {
                    if (trackKey.isNotEmpty()) {
                        trackToVideoIdMap[trackKey] = candId
                    }
                    return@async resolvedUrl
                }
            }

            // Last resort for artist+title tracks: Audius open music stream
            if (parsedTitle.isNotEmpty()) {
                resolveViaAudius(parsedArtist, parsedTitle)?.let { audiusUrl ->
                    streamCache[videoId] = CachedStream(audiusUrl)
                    return@async audiusUrl
                }
            }

            Log.e(TAG, "All candidate videoIds failed for identifier: $identifier (tried: ${distinctCandidates.joinToString()})")
            null
        }
        inFlightResolves[videoId] = resolveJob
        try {
            return@withContext resolveJob.await()
        } finally {
            inFlightResolves.remove(videoId, resolveJob)
        }
    }

    private data class InnertubeClientConfig(
        val clientId: String,
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val osName: String,
        val osVersion: String,
        val androidSdkVersion: Int? = null,
        val deviceModel: String? = null
    )

    // Prioritized clients tested against VPN connections (ANDROID_VR works cleanly when not IP-blocked)
    private val INNERTUBE_CLIENTS = listOf(
        InnertubeClientConfig(
            clientId = "28",
            clientName = "ANDROID_VR",
            clientVersion = "1.60.19",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; Quest 3) gzip",
            osName = "Android",
            osVersion = "12",
            androidSdkVersion = 32
        ),
        InnertubeClientConfig(
            clientId = "5",
            clientName = "IOS",
            clientVersion = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            osName = "iPhone",
            osVersion = "18.3.2.22D82",
            deviceModel = "iPhone16,2"
        )
    )

    private fun resolveViaInnertube(videoId: String): String? {
        for (cfg in INNERTUBE_CLIENTS) {
            try {
                val clientJson = JSONObject().apply {
                    put("clientName", cfg.clientName)
                    put("clientVersion", cfg.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                    put("osName", cfg.osName)
                    put("osVersion", cfg.osVersion)
                    cfg.androidSdkVersion?.let { put("androidSdkVersion", it) }
                    cfg.deviceModel?.let { put("deviceModel", it) }
                }
                val payload = JSONObject().apply {
                    put("videoId", videoId)
                    put("context", JSONObject().put("client", clientJson))
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }

                // Do NOT attach Origin or mismatched visitorData for native mobile/VR clients
                val req = Request.Builder()
                    .url("https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false")
                    .post(payload.toString().toRequestBody("application/json".toMediaType()))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", cfg.userAgent)
                    .header("X-YouTube-Client-Name", cfg.clientId)
                    .header("X-YouTube-Client-Version", cfg.clientVersion)
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "Innertube ${cfg.clientName} HTTP ${resp.code} for $videoId")
                        return@use
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@use
                    val json = JSONObject(body)
                    val status = json.optJSONObject("playabilityStatus")?.optString("status")
                    if (status != "OK") {
                        val reason = json.optJSONObject("playabilityStatus")?.optString("reason")
                        Log.w(TAG, "Innertube ${cfg.clientName} status=$status ($reason) for $videoId")
                        if (status == "LOGIN_REQUIRED") {
                            lastBotBlockTimestamp = System.currentTimeMillis()
                        }
                        return@use
                    }
                    val formats = json.optJSONObject("streamingData")?.optJSONArray("adaptiveFormats")
                        ?: return@use

                    var optimalMp4Url: String? = null
                    var optimalMp4Bitrate = -1
                    var bestMp4Url: String? = null
                    var bestMp4Bitrate = -1
                    var bestAnyUrl: String? = null
                    var bestAnyBitrate = -1

                    for (i in 0 until formats.length()) {
                        val f = formats.optJSONObject(i) ?: continue
                        val mime = f.optString("mimeType")
                        if (!mime.startsWith("audio/")) continue
                        val directUrl = f.optString("url")
                        if (directUrl.isBlank()) continue
                        val bitrate = f.optInt("bitrate", 0)
                        if (mime.startsWith("audio/mp4")) {
                            // Prefer ~128kbps AAC (96-165kbps) for fast VPN startup & zero stutter
                            if (bitrate in 96_000..165_000 && bitrate > optimalMp4Bitrate) {
                                optimalMp4Bitrate = bitrate
                                optimalMp4Url = directUrl
                            }
                            if (bitrate > bestMp4Bitrate) {
                                bestMp4Bitrate = bitrate
                                bestMp4Url = directUrl
                            }
                        }
                        if (bitrate > bestAnyBitrate) {
                            bestAnyBitrate = bitrate
                            bestAnyUrl = directUrl
                        }
                    }

                    val chosen = optimalMp4Url ?: bestMp4Url ?: bestAnyUrl
                    if (!chosen.isNullOrEmpty()) {
                        if (!isStreamPlayable(chosen, userAgent = cfg.userAgent)) {
                            Log.w(TAG, "Innertube ${cfg.clientName} stream URL failed probe for $videoId, trying next")
                            return@use
                        }
                        val chosenRate = when {
                            optimalMp4Url != null -> optimalMp4Bitrate
                            bestMp4Url != null -> bestMp4Bitrate
                            else -> bestAnyBitrate
                        }
                        Log.i(TAG, "Innertube ${cfg.clientName} resolved $videoId (${chosenRate / 1000} kbps)")
                        return chosen
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Innertube ${cfg.clientName} failed for $videoId: ${e.message}")
            }
        }
        return null
    }

    private fun getInvidiousInstances(): List<String> {
        val staticInstances = listOf(
            "https://yt.chocolatemoo53.com",
            "https://inv.nadeko.net",
            "https://invidious.nerdvpn.de",
            "https://yewtu.be",
            "https://invidious.f5.si"
        )
        val now = System.currentTimeMillis()
        if ((now - invidiousListTimestamp > INVIDIOUS_LIST_TTL_MS || dynamicInvidiousInstances.isEmpty()) && !isRefreshingInvidiousList) {
            isRefreshingInvidiousList = true
            bgScope.launch {
                try {
                    val req = Request.Builder()
                        .url("https://api.invidious.io/instances.json?sort_by=users")
                        .header("Accept", "application/json")
                        .header("User-Agent", BROWSER_UA)
                        .build()
                    probeClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            if (body.startsWith("[")) {
                                val arr = JSONArray(body)
                                val live = mutableListOf<String>()
                                for (i in 0 until arr.length()) {
                                    val pair = arr.optJSONArray(i) ?: continue
                                    val info = pair.optJSONObject(1) ?: continue
                                    if (info.optBoolean("api", false) && info.optString("type") == "https") {
                                        val uri = info.optString("uri").trimEnd('/')
                                        if (uri.startsWith("https://")) {
                                            live.add(uri)
                                        }
                                    }
                                }
                                if (live.isNotEmpty()) {
                                    dynamicInvidiousInstances = live
                                    invidiousListTimestamp = System.currentTimeMillis()
                                    Log.i(TAG, "Fetched ${live.size} live Invidious instances")
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to refresh Invidious instances list: ${e.message}")
                } finally {
                    isRefreshingInvidiousList = false
                }
            }
        }
        return (dynamicInvidiousInstances + staticInstances).distinct()
    }

    /**
     * Verifies a candidate stream URL returns 200 or 206 before handing it to ExoPlayer.
     */
    private fun isStreamPlayable(url: String, referer: String? = null, userAgent: String = BROWSER_UA): Boolean {
        return try {
            val reqBuilder = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", userAgent)
                .header("Range", "bytes=0-1")
            if (!referer.isNullOrBlank()) {
                reqBuilder.header("Referer", referer)
            }
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                val ok = resp.code == 200 || resp.code == 206
                if (!ok) {
                    Log.w(TAG, "Stream probe failed HTTP ${resp.code} for ${url.take(60)}")
                }
                ok
            }
        } catch (e: Exception) {
            Log.w(TAG, "Stream probe exception for ${url.take(60)}: ${e.message}")
            false
        }
    }

    private fun resolveSingleInvidious(base: String, videoId: String): String? {
        try {
            val req = Request.Builder()
                .url("$base/api/v1/videos/$videoId?fields=adaptiveFormats")
                .header("Accept", "application/json")
                .header("User-Agent", BROWSER_UA)
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || !body.trimStart().startsWith("{")) return null
                val json = JSONObject(body)
                val formats = json.optJSONArray("adaptiveFormats") ?: return null

                var optimalMp4Itag: String? = null
                var optimalMp4Url: String? = null
                var optimalMp4Bitrate = -1
                var bestMp4Itag: String? = null
                var bestMp4Url: String? = null
                var bestMp4Bitrate = -1
                var bestAnyItag: String? = null
                var bestAnyUrl: String? = null
                var bestAnyBitrate = -1

                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val type = f.optString("type")
                    if (!type.startsWith("audio/")) continue
                    val url = f.optString("url")
                    val itag = f.optString("itag")
                    if (url.isBlank() && itag.isBlank()) continue
                    val bitrate = f.optString("bitrate").toIntOrNull() ?: 0
                    if (type.startsWith("audio/mp4")) {
                        if (bitrate in 96_000..165_000 && bitrate > optimalMp4Bitrate) {
                            optimalMp4Bitrate = bitrate
                            optimalMp4Itag = itag
                            optimalMp4Url = url
                        }
                        if (bitrate > bestMp4Bitrate) {
                            bestMp4Bitrate = bitrate
                            bestMp4Itag = itag
                            bestMp4Url = url
                        }
                    }
                    if (bitrate > bestAnyBitrate) {
                        bestAnyBitrate = bitrate
                        bestAnyItag = itag
                        bestAnyUrl = url
                    }
                }

                val chosenItag = optimalMp4Itag ?: bestMp4Itag ?: bestAnyItag
                val chosenUrl = optimalMp4Url ?: bestMp4Url ?: bestAnyUrl

                if (!chosenItag.isNullOrBlank()) {
                    val proxied = "$base/latest_version?id=$videoId&itag=$chosenItag&local=true"
                    if (isStreamPlayable(proxied, referer = "$base/")) {
                        Log.i(TAG, "Invidious ($base) verified proxied stream for $videoId (itag=$chosenItag)")
                        return proxied
                    }
                }
                if (!chosenUrl.isNullOrEmpty() && isStreamPlayable(chosenUrl)) {
                    Log.i(TAG, "Invidious ($base) verified direct url for $videoId")
                    return chosenUrl
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Invidious ($base) failed for $videoId: ${e.message}")
        }
        return null
    }

    private fun resolveViaInvidious(videoId: String): String? {
        val instances = getInvidiousInstances().take(6)
        val ecs = java.util.concurrent.ExecutorCompletionService<String?>(racePool)
        val futures = mutableListOf<Future<String?>>()
        for (base in instances.take(4)) {
            futures.add(ecs.submit(java.util.concurrent.Callable { resolveSingleInvidious(base, videoId) }))
        }
        repeat(futures.size) {
            try {
                val res = ecs.take().get()
                if (!res.isNullOrEmpty()) {
                    futures.forEach { it.cancel(true) }
                    return res
                }
            } catch (_: Exception) {}
        }
        for (base in instances.drop(4)) {
            resolveSingleInvidious(base, videoId)?.let { return it }
        }
        return null
    }

    private fun resolveSinglePiped(base: String, videoId: String): String? {
        try {
            val req = Request.Builder()
                .url("$base/streams/$videoId")
                .header("Accept", "application/json")
                .header("User-Agent", BROWSER_UA)
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || !body.trimStart().startsWith("{")) return null
                val json = JSONObject(body)
                val streams = json.optJSONArray("audioStreams")
                if (streams != null && streams.length() > 0) {
                    var optimalUrl: String? = null
                    var optimalBitrate = -1
                    var bestUrl: String? = null
                    var bestBitrate = -1
                    for (i in 0 until streams.length()) {
                        val s = streams.optJSONObject(i) ?: continue
                        val url = s.optString("url")
                        if (url.isBlank()) continue
                        val bitrate = s.optInt("bitrate", 0)
                        if (bitrate in 96_000..165_000 && bitrate > optimalBitrate) {
                            optimalBitrate = bitrate
                            optimalUrl = url
                        }
                        if (bitrate > bestBitrate) {
                            bestBitrate = bitrate
                            bestUrl = url
                        }
                    }
                    val chosenUrl = optimalUrl ?: bestUrl
                    val chosenBitrate = if (optimalUrl != null) optimalBitrate else bestBitrate
                    if (!chosenUrl.isNullOrEmpty() && isStreamPlayable(chosenUrl)) {
                        Log.i(TAG, "Piped ($base) resolved $videoId (${chosenBitrate / 1000} kbps)")
                        return chosenUrl
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Piped ($base) failed for $videoId: ${e.message}")
        }
        return null
    }

    private fun resolveViaPiped(videoId: String): String? {
        val pipedInstances = listOf(
            "https://api.piped.private.coffee",
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://pipedapi.leptons.xyz"
        )
        val ecs = java.util.concurrent.ExecutorCompletionService<String?>(racePool)
        val futures = pipedInstances.map { base ->
            ecs.submit(java.util.concurrent.Callable { resolveSinglePiped(base, videoId) })
        }
        repeat(futures.size) {
            try {
                val res = ecs.take().get()
                if (!res.isNullOrEmpty()) {
                    futures.forEach { it.cancel(true) }
                    return res
                }
            } catch (_: Exception) {}
        }
        return null
    }

    private fun resolveViaAudius(artist: String, title: String): String? {
        return try {
            val query = URLEncoder.encode("$artist $title".trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://discoveryprovider.audius.co/v1/tracks/search?query=$query&app_name=Sepotify")
                .header("Accept", "application/json")
                .header("User-Agent", BROWSER_UA)
                .build()
            probeClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                val data = JSONObject(body).optJSONArray("data") ?: return null
                if (data.length() == 0) return null
                val first = data.optJSONObject(0) ?: return null
                val trackId = first.optString("id")
                if (trackId.isBlank()) return null
                val streamUrl = "https://discoveryprovider.audius.co/v1/tracks/$trackId/stream?app_name=Sepotify"
                if (isStreamPlayable(streamUrl)) {
                    Log.i(TAG, "Audius fallback resolved '$artist - $title' -> $trackId")
                    streamUrl
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audius fallback failed for '$artist - $title': ${e.message}")
            null
        }
    }

    private suspend fun resolveDirectVideoId(videoId: String): String? {
        val recentlyBotBlocked = (System.currentTimeMillis() - lastBotBlockTimestamp) < BOT_BLOCK_COOLDOWN_MS

        // 1. Fast Innertube (skip first if IP was just flagged LOGIN_REQUIRED so candidate switching is instant)
        if (!recentlyBotBlocked) {
            resolveViaInnertube(videoId)?.let { directUrl ->
                streamCache[videoId] = CachedStream(directUrl)
                return directUrl
            }
        }

        // 2. Live + static Invidious instances with verified local=true proxy
        resolveViaInvidious(videoId)?.let { invUrl ->
            streamCache[videoId] = CachedStream(invUrl)
            return invUrl
        }

        // 3. Piped proxy instances
        resolveViaPiped(videoId)?.let { pipedUrl ->
            streamCache[videoId] = CachedStream(pipedUrl)
            return pipedUrl
        }

        // 4. Retry Innertube if it had been skipped due to cooldown
        if (recentlyBotBlocked) {
            resolveViaInnertube(videoId)?.let { directUrl ->
                streamCache[videoId] = CachedStream(directUrl)
                return directUrl
            }
        }

        // 5. Last resort: NewPipeExtractor
        run {
            val watchUrl = "https://www.youtube.com/watch?v=$videoId"
            val service = ServiceList.YouTube
            try {
                val streamInfo = StreamInfo.getInfo(service, watchUrl)
                val audioStreams: List<AudioStream> = streamInfo.audioStreams ?: emptyList()
                val bestAudio = audioStreams.maxByOrNull { it.averageBitrate }
                val directUrl = bestAudio?.url ?: bestAudio?.content
                if (!directUrl.isNullOrEmpty()) {
                    streamCache[videoId] = CachedStream(directUrl)
                    return directUrl
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "NewPipe fallback failed for $videoId: ${e.message}")
                com.music.app.core.network.VpnResilientHttp.evictConnections()
            }
        }
        return null
    }

    /**
     * Invalidate cache for a specific videoId (e.g. on HTTP 403 or playback error).
     */
    fun invalidate(videoId: String) {
        val cleanVideoId = videoId.removePrefix("yt-").trim()
        streamCache.remove(cleanVideoId)
    }

    /**
     * Clear all cached stream URLs (e.g. when switching VPNs/networks, since googlevideo URLs are IP-bound).
     */
    fun clearCache() {
        streamCache.clear()
        lastBotBlockTimestamp = 0L
    }

    /**
     * Pre-fetch stream URL in the background for gapless playback of the next track in queue.
     */
    suspend fun prefetch(videoId: String) {
        withContext(Dispatchers.IO) {
            try {
                resolveStreamUrl(videoId, forceRefresh = false)
            } catch (_: Exception) {}
        }
    }
}
