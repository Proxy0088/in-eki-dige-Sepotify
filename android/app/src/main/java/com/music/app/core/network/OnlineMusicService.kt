package com.music.app.core.network

import android.util.Log
import com.music.app.core.model.MoodType
import com.music.app.core.model.Track
import com.music.app.core.network.newpipe.StreamResolver
import com.music.app.core.network.newpipe.YouTubeMusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object OnlineMusicService {

    private val prefetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val client = VpnResilientHttp.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val postMp3Cache = ConcurrentHashMap<String, String>()

    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    /**
     * Checks if a string contains Persian/Arabic characters.
     */
    fun isPersianText(text: String): Boolean {
        for (char in text) {
            val block = Character.UnicodeBlock.of(char)
            if (block == Character.UnicodeBlock.ARABIC ||
                block == Character.UnicodeBlock.ARABIC_SUPPLEMENT ||
                block == Character.UnicodeBlock.ARABIC_EXTENDED_A
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Main search function.
     * - In ONLINE mode: Official iTunes catalog search (matching localhost reference-web)
     *   with automatic on-demand YouTube stream resolution, plus YouTubeMusicRepository fallback.
     * - In NATIONAL_NET mode: Domestic MusicDel suggest API and verified Iranian songs catalog.
     */
    suspend fun search(query: String, isNationalNet: Boolean): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        Log.e("OnlineMusicService", "search initiated: query='$trimmed', isNationalNet=$isNationalNet")

        if (isNationalNet) {
            val irNetResults = searchIrNetAllSources(trimmed)
            if (irNetResults.isNotEmpty()) {
                return@withContext irNetResults
            }
            return@withContext filterVerifiedIranCatalog(trimmed)
        }

        // Online mode:
        // 1. Official iTunes catalog search (100% precision for Persian, English, and international music)
        val itunesTracks = searchITunes(trimmed, limit = 15)
        Log.e("OnlineMusicService", "searchITunes returned: ${itunesTracks.size} tracks")
        if (itunesTracks.isNotEmpty()) {
            // Fire-and-forget pre-match top 5 results in background so playback starts immediately
            itunesTracks.take(5).forEach { track ->
                prefetchScope.launch {
                    StreamResolver.prefetchTrack(track.id, track.title, track.artist)
                }
            }
            return@withContext itunesTracks
        }

        // 2. Fallback to YouTubeMusicRepository
        val ytTracks = YouTubeMusicRepository.searchSongs(trimmed)
        Log.e("OnlineMusicService", "YouTubeMusicRepository returned: ${ytTracks.size} tracks")
        ytTracks
    }

    /**
     * Search official, original songs with 100% accuracy via Apple iTunes catalog.
     * Matches localhost reference-web OfficialMusicService.searchOriginalTracks.
     */
    suspend fun searchITunes(query: String, limit: Int = 15): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        try {
            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encodedQuery&entity=song&limit=$limit"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                android.util.Log.e("OnlineMusicService", "searchITunes HTTP failure: code=${response.code}")
                return@withContext emptyList()
            }

            val body = response.body?.string() ?: return@withContext emptyList()
            val jsonObject = org.json.JSONObject(body)
            val jsonArray = jsonObject.optJSONArray("results") ?: return@withContext emptyList()
            android.util.Log.e("OnlineMusicService", "searchITunes raw JSON results count: ${jsonArray.length()}")
            val tracks = mutableListOf<Track>()

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optJSONObject(i) ?: continue
                val trackId = item.optLong("trackId")
                val trackName = item.optString("trackName", "").trim()
                val artistName = item.optString("artistName", "").trim()
                if (trackName.isEmpty() || artistName.isEmpty()) continue

                val collectionName = item.optString("collectionName", "Single")
                val artworkUrl100 = item.optString("artworkUrl100", "")
                val coverUrl = if (artworkUrl100.isNotEmpty()) {
                    artworkUrl100.replace("100x100bb.jpg", "600x600bb.jpg")
                } else null
                val durationMs = item.optLong("trackTimeMillis", 210000L)
                val durationSec = (durationMs / 1000).toInt().coerceAtLeast(40)

                tracks.add(
                    Track(
                        id = "itunes-$trackId",
                        title = trackName,
                        artist = artistName,
                        album = collectionName,
                        duration = durationSec,
                        url = "",
                        coverUrl = coverUrl,
                        mood = MoodType.CHILL,
                        isLiked = false,
                        isDownloaded = false,
                        isNationalNet = false,
                        collection = "Official Track"
                    )
                )
            }
            tracks
        } catch (e: Exception) {
            android.util.Log.e("OnlineMusicService", "searchITunes exception: ${e.message}", e)
            emptyList()
        }
    }

    private val fastOpenClient = VpnResilientHttp.newBuilder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }

    /**
     * Searches all free, direct-streaming music sources in IR Net mode:
     * MusicDel (Persian), Saavn Open Catalog (Global Pop/Commercial 320kbps AAC),
     * Audius (Open Electronic/Remixes/Indie), and Internet Archive (Classical/Live/World).
     */
    suspend fun searchIrNetAllSources(query: String): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val isPersian = isPersianText(trimmed)
        coroutineScope {
            val musicDelDef = async { searchMusicDel(trimmed) }
            val musicsFaDef = async { searchMusicsFa(trimmed, limit = 10) }
            val saavnDef = async { searchSaavnOpen(trimmed, limit = 12) }
            val audiusDef = async { searchAudiusOpen(trimmed, limit = 10) }
            val archiveDef = async { searchArchiveOrgAudio(trimmed, limit = 4) }

            val musicDel = try { musicDelDef.await() } catch (_: Exception) { emptyList() }
            val musicsFa = try { musicsFaDef.await() } catch (_: Exception) { emptyList() }
            val saavn = try { saavnDef.await() } catch (_: Exception) { emptyList() }
            val audius = try { audiusDef.await() } catch (_: Exception) { emptyList() }
            val archive = try { archiveDef.await() } catch (_: Exception) { emptyList() }

            val ordered = if (isPersian) {
                musicDel + musicsFa + saavn + audius + archive
            } else {
                saavn + audius + musicDel + musicsFa + archive
            }

            val seen = mutableSetOf<String>()
            ordered.filter { track ->
                val key = "${track.title.lowercase().trim()}:::${track.artist.lowercase().trim()}"
                seen.add(key)
            }
        }
    }

    suspend fun searchMusicsFa(query: String, limit: Int = 10): List<Track> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://musics-fa.com/wp-json/wp/v2/posts?search=$encoded&per_page=$limit&_embed"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()
            fastOpenClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank() || !body.trimStart().startsWith("[")) return@withContext emptyList()
                val arr = JSONArray(body)
                val tracks = mutableListOf<Track>()
                val mp3Regex = Regex("""https?://[^"'\s<>]+\.mp3""", RegexOption.IGNORE_CASE)

                for (i in 0 until arr.length()) {
                    val post = arr.optJSONObject(i) ?: continue
                    val id = post.optLong("id", i.toLong())
                    val contentHtml = post.optJSONObject("content")?.optString("rendered").orEmpty()
                    val mp3Matches = mp3Regex.findAll(contentHtml).map { it.value }.distinct().toList()
                    if (mp3Matches.isEmpty()) continue

                    val bestMp3 = mp3Matches.firstOrNull { it.contains("320") } ?: mp3Matches.first()
                    val rawTitle = decodeHtmlEntities(
                        post.optJSONObject("title")?.optString("rendered").orEmpty()
                    ).replace(Regex("<[^>]+>"), "").trim()
                    val cleanTitle = rawTitle
                        .replace(Regex("^(دانلود آهنگ جدید|دانلود آهنگ|دانلود موزیک|دانلود ریمیکس)\\s*"), "")
                        .trim()
                        .ifEmpty { "Musics-Fa Track" }

                    // Try extracting artist from filename (e.g. "Homayoun Shajaryan - ...")
                    val fileName = bestMp3.substringAfterLast("/").substringBefore(".mp3")
                        .replace("%20", " ")
                    val artist = if (fileName.contains(" - ")) {
                        fileName.substringBefore(" - ").trim()
                    } else {
                        "Musics-Fa"
                    }

                    val featuredArr = post.optJSONObject("_embedded")?.optJSONArray("wp:featuredmedia")
                    val coverUrl = featuredArr?.optJSONObject(0)?.optString("source_url")
                        ?.takeIf { it.startsWith("http") }

                    tracks.add(
                        Track(
                            id = "musicsfa-$id",
                            title = cleanTitle,
                            artist = artist.ifEmpty { "Musics-Fa" },
                            album = "Musics-Fa",
                            duration = 210,
                            url = bestMp3,
                            coverUrl = coverUrl,
                            isLiked = false,
                            isDownloaded = false,
                            isNationalNet = true,
                            collection = "Musics-Fa"
                        )
                    )
                }
                tracks
            }
        } catch (e: Exception) {
            Log.w("OnlineMusicService", "Musics-Fa search failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchSaavnOpen(query: String, limit: Int = 12): List<Track> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://jiosaavn-api-privatecvc2.vercel.app/search/songs?query=$encoded&limit=$limit"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()
            fastOpenClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                val results = JSONObject(body).optJSONObject("data")?.optJSONArray("results")
                    ?: return@withContext emptyList()
                val tracks = mutableListOf<Track>()
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val downloadArr = item.optJSONArray("downloadUrl") ?: continue
                    var bestUrl = ""
                    for (j in downloadArr.length() - 1 downTo 0) {
                        val link = downloadArr.optJSONObject(j)?.optString("link").orEmpty()
                        if (link.startsWith("http")) {
                            bestUrl = link
                            break
                        }
                    }
                    if (bestUrl.isBlank()) continue

                    val imageArr = item.optJSONArray("image")
                    var coverUrl: String? = null
                    if (imageArr != null) {
                        for (j in imageArr.length() - 1 downTo 0) {
                            val link = imageArr.optJSONObject(j)?.optString("link").orEmpty()
                            if (link.startsWith("http")) {
                                coverUrl = link
                                break
                            }
                        }
                    }

                    val title = decodeHtmlEntities(item.optString("name", "Unknown"))
                    val artist = decodeHtmlEntities(item.optString("primaryArtists", "Artist"))
                        .ifBlank { "Artist" }
                    val album = decodeHtmlEntities(
                        item.optJSONObject("album")?.optString("name").orEmpty()
                    ).ifBlank { "Global Catalog" }
                    val duration = item.optString("duration", "180").toIntOrNull()
                        ?: item.optInt("duration", 180)
                    val id = item.optString("id", "saavn-$i")

                    tracks.add(
                        Track(
                            id = "saavn-$id",
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            url = bestUrl,
                            coverUrl = coverUrl,
                            isLiked = false,
                            isDownloaded = false,
                            isNationalNet = true,
                            collection = "Saavn Open"
                        )
                    )
                }
                tracks
            }
        } catch (e: Exception) {
            Log.w("OnlineMusicService", "Saavn search failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchAudiusOpen(query: String, limit: Int = 10): List<Track> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://discoveryprovider.audius.co/v1/tracks/search?query=$encoded&app_name=Sepotify"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()
            fastOpenClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                val data = JSONObject(body).optJSONArray("data") ?: return@withContext emptyList()
                val tracks = mutableListOf<Track>()
                val count = minOf(data.length(), limit)
                for (i in 0 until count) {
                    val item = data.optJSONObject(i) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isEmpty()) continue
                    val title = item.optString("title", "Unknown").trim()
                    val artist = item.optJSONObject("user")?.optString("name", "Artist")?.trim()
                        ?.ifEmpty { "Artist" } ?: "Artist"
                    val duration = item.optInt("duration", 180)
                    val artworkObj = item.optJSONObject("artwork")
                    val coverUrl = artworkObj?.optString("480x480")?.takeIf { it.startsWith("http") }
                        ?: artworkObj?.optString("150x150")?.takeIf { it.startsWith("http") }
                    val streamUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=Sepotify"

                    tracks.add(
                        Track(
                            id = "audius-$id",
                            title = title,
                            artist = artist,
                            album = "Audius",
                            duration = duration,
                            url = streamUrl,
                            coverUrl = coverUrl,
                            isLiked = false,
                            isDownloaded = false,
                            isNationalNet = true,
                            collection = "Audius Open"
                        )
                    )
                }
                tracks
            }
        } catch (e: Exception) {
            Log.w("OnlineMusicService", "Audius search failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchArchiveOrgAudio(query: String, limit: Int = 4): List<Track> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://archive.org/advancedsearch.php?q=($encoded)+AND+mediatype:(audio)+AND+format:(VBR+MP3)&fl[]=identifier,title,creator&rows=$limit&output=json"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .build()
            val docs = fastOpenClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@withContext emptyList()
                JSONObject(body).optJSONObject("response")?.optJSONArray("docs")
                    ?: return@withContext emptyList()
            }

            coroutineScope {
                val jobs = (0 until docs.length()).map { i ->
                    async {
                        val doc = docs.optJSONObject(i) ?: return@async null
                        val identifier = doc.optString("identifier").trim()
                        if (identifier.isEmpty()) return@async null
                        val metaReq = Request.Builder()
                            .url("https://archive.org/metadata/$identifier/files")
                            .header("Accept", "application/json")
                            .header("User-Agent", USER_AGENT)
                            .build()
                        val filesArr = fastOpenClient.newCall(metaReq).execute().use { mResp ->
                            if (!mResp.isSuccessful) return@async null
                            val mBody = mResp.body?.string().orEmpty()
                            if (mBody.isBlank()) return@async null
                            JSONObject(mBody).optJSONArray("result") ?: return@async null
                        }
                        var mp3Name: String? = null
                        var mp3Duration = 180
                        for (fIdx in 0 until filesArr.length()) {
                            val f = filesArr.optJSONObject(fIdx) ?: continue
                            val name = f.optString("name")
                            if (name.endsWith(".mp3", ignoreCase = true)) {
                                mp3Name = name
                                mp3Duration = f.optString("length", "180").toDoubleOrNull()?.toInt() ?: 180
                                break
                            }
                        }
                        if (mp3Name.isNullOrBlank()) return@async null
                        val encodedFile = URLEncoder.encode(mp3Name, "UTF-8").replace("+", "%20")
                        val streamUrl = "https://archive.org/download/$identifier/$encodedFile"
                        val title = doc.optString("title").ifBlank { identifier }
                        val creatorRaw = doc.opt("creator")
                        val artist = when (creatorRaw) {
                            is JSONArray -> creatorRaw.optString(0, "Internet Archive")
                            is String -> creatorRaw
                            else -> "Internet Archive"
                        }.ifBlank { "Internet Archive" }

                        Track(
                            id = "archive-$identifier",
                            title = title,
                            artist = artist,
                            album = "Internet Archive",
                            duration = mp3Duration,
                            url = streamUrl,
                            coverUrl = "https://archive.org/services/img/$identifier",
                            isLiked = false,
                            isDownloaded = false,
                            isNationalNet = true,
                            collection = "Archive.org"
                        )
                    }
                }
                jobs.mapNotNull { try { it.await() } catch (_: Exception) { null } }
            }
        } catch (e: Exception) {
            Log.w("OnlineMusicService", "Archive.org search failed: ${e.message}")
            emptyList()
        }
    }

    /**
     * Search songs on musicdel.ir using the official suggest API (Dedicated to NATIONAL_NET mode).
     */
    suspend fun searchMusicDel(query: String): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        try {
            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://musicdel.ir/wp-content/themes/musicdel2/api/suggest.php?q=$encodedQuery"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("Referer", "https://musicdel.ir/")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext emptyList()

            val body = response.body?.string() ?: return@withContext emptyList()
            val jsonArray = JSONArray(body)
            val tracks = mutableListOf<Track>()
            val seenUrls = mutableSetOf<String>()

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optJSONObject(i) ?: continue
                val postUrl = item.optString("u", "")
                val type = item.optString("tp", "")

                if (postUrl.isEmpty() || type == "artist" || postUrl.contains("/artist/") || postUrl.contains("/tag/")) {
                    continue
                }
                if (seenUrls.contains(postUrl)) continue
                seenUrls.add(postUrl)

                val rawTitle = item.optString("t", "")
                val cleanTitle = rawTitle.replace(Regex("(?i)^دانلود آهنگ\\s*"), "").trim()
                val artist = item.optString("a", "").trim()
                val rawImg = item.optString("img", "")
                val cleanCover = if (rawImg.isNotEmpty()) {
                    rawImg.replace(Regex("-\\d+x\\d+(\\.[a-zA-Z0-9]+)$"), "$1")
                } else null

                val idMatch = Regex("single-tracks/(\\d+)").find(postUrl)
                val id = idMatch?.groupValues?.get(1) ?: "musicdel-$i"

                tracks.add(
                    Track(
                        id = "musicdel-$id",
                        title = cleanTitle.ifEmpty { "Single Track" },
                        artist = artist.ifEmpty { "Artist" },
                        album = "MusicDel Original",
                        duration = 210,
                        url = postUrl,
                        coverUrl = cleanCover,
                        isLiked = false,
                        isDownloaded = false,
                        isNationalNet = true,
                        collection = "National Net"
                    )
                )
            }

            // Pre-resolve top 3 tracks to direct MP3 URLs
            coroutineScope {
                tracks.take(3).map { track ->
                    async {
                        val mp3Url = resolveMusicDelMp3(track.url)
                        if (mp3Url != null) {
                            track.copy(url = mp3Url)
                        } else {
                            track
                        }
                    }
                }.mapIndexed { index, deferred ->
                    try {
                        tracks[index] = deferred.await()
                    } catch (_: Exception) {}
                }
            }

            tracks
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    /**
     * Resolves the direct MP3 link (prioritizing 320kbps) from a musicdel single-tracks post URL.
     */
    suspend fun resolveMusicDelMp3(postUrl: String): String? = withContext(Dispatchers.IO) {
        if (postUrl.endsWith(".mp3", ignoreCase = true) || postUrl.contains(".mp3?", ignoreCase = true)) {
            return@withContext postUrl
        }

        val cached = postMp3Cache[postUrl]
        if (cached != null) return@withContext cached

        try {
            val request = Request.Builder()
                .url(postUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "https://musicdel.ir/")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext null

            val html = response.body?.string() ?: return@withContext null

            val mp3Pattern = Pattern.compile("""(?:data-url|href|src)=["']([^"']+\.mp3)["']""", Pattern.CASE_INSENSITIVE)
            val matcher = mp3Pattern.matcher(html)
            val mp3List = mutableListOf<String>()

            while (matcher.find()) {
                val found = matcher.group(1)
                if (found != null && !mp3List.contains(found)) {
                    mp3List.add(found)
                }
            }

            if (mp3List.isEmpty()) return@withContext null

            val bestMp3 = mp3List.find { it.contains("320") } ?: mp3List.first()
            postMp3Cache[postUrl] = bestMp3
            bestMp3
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Upgrades a track by resolving its direct audio stream URL on demand.
     * - YouTube songs: Extracted directly on device using StreamResolver (NewPipeExtractor).
     * - MusicDel songs: Scraped direct 320kbps mp3.
     */
    suspend fun resolveTrackAudio(track: Track, forceRefresh: Boolean = false): Track = withContext(Dispatchers.IO) {
        // Direct local or already-resolved static audio stream URLs
        val lowerUrl = track.url.lowercase()
        if (lowerUrl.endsWith(".mp3") || lowerUrl.contains(".mp3?") ||
            lowerUrl.endsWith(".mp4") || lowerUrl.contains(".mp4?") ||
            lowerUrl.endsWith(".m4a") || lowerUrl.contains(".m4a?") ||
            lowerUrl.endsWith(".aac") || lowerUrl.contains(".aac?") ||
            lowerUrl.endsWith(".ogg") || lowerUrl.contains(".ogg?") ||
            lowerUrl.endsWith(".flac") || lowerUrl.contains(".flac?") ||
            lowerUrl.contains("discoveryprovider.audius.co/") ||
            lowerUrl.contains("aac.saavncdn.com/") ||
            lowerUrl.contains("archive.org/download/") ||
            lowerUrl.startsWith("content://") ||
            lowerUrl.startsWith("file://")
        ) {
            return@withContext track
        }

        // MusicDel MP3 post resolution (National Net mode)
        if (lowerUrl.contains("musicdel.ir") || lowerUrl.contains("single-tracks")) {
            val directMp3 = resolveMusicDelMp3(track.url)
            if (directMp3 != null) {
                return@withContext track.copy(url = directMp3)
            }
            return@withContext track
        }

        // YouTube video stream resolution via pure on-device NewPipeExtractor
        val videoId = if (track.id.startsWith("yt-")) {
            track.id.removePrefix("yt-")
        } else if (track.url.contains("v=")) {
            track.url.substringAfter("v=").substringBefore("&")
        } else {
            track.id
        }

        val streamUrl = StreamResolver.resolveStreamUrl(videoId, forceRefresh)
        if (!streamUrl.isNullOrEmpty()) {
            return@withContext track.copy(url = streamUrl)
        }

        track
    }

    private fun filterVerifiedIranCatalog(query: String): List<Track> {
        val q = query.lowercase().trim()
        return VERIFIED_IRAN_TRACKS.filter {
            it.title.lowercase().contains(q) ||
            it.artist.lowercase().contains(q) ||
            it.album.lowercase().contains(q)
        }
    }

    val VERIFIED_IRAN_TRACKS = listOf(
        Track(
            id = "iran-verified-1",
            title = "Bi To Hargez",
            artist = "Shadmehr Aghili",
            album = "Golden Hits",
            duration = 254,
            url = "https://archive.org/download/ShadmehrAghili-BiToHargez_12/ShadmehrAghili-BiToHargez.mp3",
            mood = MoodType.FEELS_GOOD,
            coverUrl = "https://archive.org/services/img/ShadmehrAghili-BiToHargez_12",
            isNationalNet = true,
            collection = "National Net"
        ),
        Track(
            id = "iran-verified-2",
            title = "Kheyli Delam Azat Pore",
            artist = "Mohsen Yeganeh",
            album = "Rage Khab",
            duration = 242,
            url = "https://archive.org/download/MohsenYeganeh-KheyliDelamAzatPore/MohsenYeganeh-KheyliDelamAzatPore.mp3",
            mood = MoodType.CHILL,
            coverUrl = "https://archive.org/services/img/MohsenYeganeh-KheyliDelamAzatPore",
            isNationalNet = true,
            collection = "National Net"
        ),
        Track(
            id = "iran-verified-3",
            title = "Ghorshaye Khab Avar",
            artist = "Mohsen Yeganeh",
            album = "Hobab",
            duration = 218,
            url = "https://archive.org/download/MohsenYeganeh-GhorshayeKhabAvar/MohsenYeganeh-GhorshayeKhabAvar.mp3",
            mood = MoodType.FOCUS,
            coverUrl = "https://archive.org/services/img/MohsenYeganeh-GhorshayeKhabAvar",
            isNationalNet = true,
            collection = "National Net"
        ),
        Track(
            id = "iran-verified-4",
            title = "Pare Parvaz",
            artist = "Shadmehr Aghili",
            album = "Pare Parvaz",
            duration = 236,
            url = "https://archive.org/download/Shadmehr_Aghili_-_Pare_Parvaz/01_Pare_Parvaz.mp3",
            mood = MoodType.CHILL,
            coverUrl = "https://archive.org/services/img/Shadmehr_Aghili_-_Pare_Parvaz",
            isNationalNet = true,
            collection = "National Net"
        )
    )
}
