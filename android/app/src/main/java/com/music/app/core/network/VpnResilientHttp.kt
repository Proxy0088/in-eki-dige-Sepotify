package com.music.app.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.music.app.core.network.vpn.SpiderVpnManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

/**
 * Centralized VPN-resilient HTTP client and DNS resolver.
 *
 * Handles:
 * 1. Poisoned/sinkhole system DNS responses (e.g. 10.10.34.x, 0.0.0.0, 127.0.0.1) by falling back to DoH.
 * 2. IPv4-first address ordering to avoid IPv6 blackholing on IPv4-only VPN tunnels.
 * 3. Direct-IP DoH endpoints (1.1.1.1, 8.8.8.8, 1.0.0.1) so DNS works even when system DNS is dead.
 * 4. System ProxySelector support for proxy-mode VPNs (V2Ray/Nekobox/Clash/etc.).
 * 5. Automatic connection pool eviction & cache invalidation when switching VPNs or networks.
 */
object VpnResilientHttp {
    private const val TAG = "VpnResilientHttp"
    private const val DOH_CACHE_TTL_MS = 60_000L

    private data class CachedDns(
        val addresses: List<InetAddress>,
        val timestamp: Long = System.currentTimeMillis()
    )

    private val dohCache = ConcurrentHashMap<String, CachedDns>()
    private val networkChangeListeners = CopyOnWriteArrayList<() -> Unit>()
    @Volatile
    private var monitorRegistered = false
    @Volatile
    private var lastVpnState: Boolean? = null

    private val dohClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .proxySelector(ProxySelector.getDefault())
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    val dns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            // 1. Try system DNS first (fast path for TUN/Clash fake-ip/working VPN DNS)
            try {
                val systemResult = Dns.SYSTEM.lookup(hostname)
                val valid = filterAndPrioritize(systemResult)
                if (valid.isNotEmpty()) {
                    return valid
                }
            } catch (_: Exception) {
            }

            // 2. Check short-lived DoH cache
            val cached = dohCache[hostname]
            if (cached != null && (System.currentTimeMillis() - cached.timestamp) < DOH_CACHE_TTL_MS) {
                return cached.addresses
            }

            // 3. Fallback to direct-IP DoH (does not depend on system DNS)
            val dohEndpoints = listOf(
                "https://1.1.1.1/dns-query?name=$hostname&type=A",
                "https://8.8.8.8/resolve?name=$hostname&type=A",
                "https://1.0.0.1/dns-query?name=$hostname&type=A",
                "https://dns.google/resolve?name=$hostname&type=A"
            )

            for (url in dohEndpoints) {
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("Accept", "application/dns-json")
                        .build()
                    dohClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use
                        val body = resp.body?.string().orEmpty()
                        if (body.isBlank()) return@use
                        val answers = JSONObject(body).optJSONArray("Answer") ?: return@use
                        val ips = mutableListOf<InetAddress>()
                        for (i in 0 until answers.length()) {
                            val ans = answers.optJSONObject(i) ?: continue
                            // Type 1 = A record
                            if (ans.has("type") && ans.optInt("type", 1) != 1) continue
                            val data = ans.optString("data")
                            if (data.isBlank()) continue
                            try {
                                ips.add(InetAddress.getByName(data))
                            } catch (_: Exception) {
                            }
                        }
                        val valid = filterAndPrioritize(ips)
                        if (valid.isNotEmpty()) {
                            dohCache[hostname] = CachedDns(valid)
                            return valid
                        }
                    }
                } catch (_: Exception) {
                }
            }

            // 4. Final fallback to InetAddress.getAllByName
            val fallback = filterAndPrioritize(InetAddress.getAllByName(hostname).toList())
            if (fallback.isNotEmpty()) return fallback
            throw UnknownHostException("Unable to resolve host: $hostname")
        }
    }

    /**
     * In-memory CookieJar that preserves session cookies and pre-seeds YouTube consent cookies
     * to prevent `Too many follow-up requests: 21` redirect loops on European/VPN IPs.
     */
    private val cookieJar: CookieJar = object : CookieJar {
        private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host
            val list = store.getOrPut(host) { mutableListOf() }
            synchronized(list) {
                for (cookie in cookies) {
                    list.removeAll { it.name == cookie.name }
                    list.add(cookie)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val host = url.host
            val result = mutableListOf<Cookie>()
            store[host]?.let { list ->
                synchronized(list) {
                    result.addAll(list.filter { it.expiresAt > System.currentTimeMillis() })
                }
            }
            if (host.endsWith("youtube.com") || host.endsWith("google.com")) {
                if (result.none { it.name == "CONSENT" }) {
                    result.add(
                        Cookie.Builder()
                            .domain(host)
                            .path("/")
                            .name("CONSENT")
                            .value("YES+cb.20210328-17-p0.en+FX+478")
                            .build()
                    )
                }
                if (result.none { it.name == "SOCS" }) {
                    result.add(
                        Cookie.Builder()
                            .domain(host)
                            .path("/")
                            .name("SOCS")
                            .value("CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg")
                            .build()
                    )
                }
            }
            return result
        }
    }

    private val dynamicProxySelector = object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> {
            val host = uri?.host?.lowercase().orEmpty()
            if (host == "127.0.0.1" || host == "localhost" || host == "::1") {
                return listOf(Proxy.NO_PROXY)
            }
            val spiderProxy = SpiderVpnManager.activeProxy()
            if (spiderProxy != null) {
                return listOf(spiderProxy)
            }
            return ProxySelector.getDefault()?.select(uri) ?: listOf(Proxy.NO_PROXY)
        }

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
            ProxySelector.getDefault()?.connectFailed(uri, sa, ioe)
        }
    }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(dns)
            .cookieJar(cookieJar)
            .proxySelector(dynamicProxySelector)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun newBuilder(): OkHttpClient.Builder = client.newBuilder()

    fun addNetworkChangeListener(listener: () -> Unit) {
        networkChangeListeners.addIfAbsent(listener)
    }

    fun evictConnections() {
        try {
            client.connectionPool.evictAll()
            dohClient.connectionPool.evictAll()
        } catch (_: Exception) {
        }
    }

    fun onNetworkChanged() {
        dohCache.clear()
        evictConnections()
        networkChangeListeners.forEach { listener ->
            try {
                listener()
            } catch (_: Exception) {
            }
        }
    }

    fun registerNetworkMonitor(context: Context) {
        if (monitorRegistered) return
        monitorRegistered = true
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    Log.d(TAG, "Network available, refreshing connection pool & DNS cache")
                    onNetworkChanged()
                }

                override fun onLost(network: Network) {
                    Log.d(TAG, "Network lost, evicting stale connections")
                    onNetworkChanged()
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    val isVpn = networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                    if (lastVpnState != null && lastVpnState != isVpn) {
                        Log.d(TAG, "VPN transport state changed ($lastVpnState -> $isVpn), resetting caches")
                        onNetworkChanged()
                    }
                    lastVpnState = isVpn
                }
            })
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register network monitor: ${e.message}")
        }
    }

    private fun filterAndPrioritize(addresses: List<InetAddress>): List<InetAddress> {
        val valid = addresses.filterNot { isPoisonedOrInvalid(it) }
        if (valid.isEmpty()) return emptyList()
        // Prefer IPv4 first to avoid IPv6 blackholing on IPv4-only VPN tunnels
        val ipv4 = valid.filterIsInstance<Inet4Address>()
        val others = valid.filter { it !is Inet4Address }
        return ipv4 + others
    }

    private fun isPoisonedOrInvalid(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isMulticastAddress) {
            return true
        }
        val host = addr.hostAddress ?: return true
        // Filter known ISP DNS sinkhole / DPI redirect ranges (e.g. 10.10.34.x)
        // Note: 198.18.0.0/15 is intentionally allowed because Clash/Sing-box TUN fake-ip uses it.
        if (host.startsWith("10.10.34.")) return true
        return false
    }
}
