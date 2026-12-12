package com.music.app.core.network.vpn

import android.content.Context
import android.util.Log
import com.music.app.core.network.VpnResilientHttp
import go.Seq
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mobile.Mobile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL

enum class SpiderVpnStatus {
    OFF,
    CONNECTING,
    CONNECTED,
    NEEDS_LOGIN,
    ERROR
}

data class SpiderVpnState(
    val status: SpiderVpnStatus = SpiderVpnStatus.OFF,
    val proxyAddress: String = "",
    val exitCountry: String = "",
    val accountEmail: String = "",
    val challengeId: String? = null,
    val challengePrompt: String? = null,
    val captchaImageBase64: String? = null,
    val errorMessage: String? = null,
    val isSigningIn: Boolean = false
)

/**
 * Manages the embedded `firefox-spider-vpn` Go core (`libgojni.so`) as an app-local HTTP/SOCKS5
 * proxy on 127.0.0.1:10810 without requiring Android system VpnService permissions.
 */
object SpiderVpnManager {
    private const val TAG = "SpiderVpnManager"
    private const val DASHBOARD_BASE_URL = "http://127.0.0.1:10820"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(SpiderVpnState())
    val state: StateFlow<SpiderVpnState> = _state.asStateFlow()

    @Volatile
    private var dataDir: File? = null

    @Volatile
    private var initialized = false

    @Volatile
    private var activeProxyHost: String? = null

    @Volatile
    private var activeProxyPort: Int = 0

    private var pollJob: Job? = null

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val appCtx = context.applicationContext
                Seq.setContext(appCtx)
                dataDir = File(appCtx.filesDir, "spider_vpn").apply { mkdirs() }
                initialized = true
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to initialize Spider VPN native core", t)
                _state.value = SpiderVpnState(
                    status = SpiderVpnStatus.ERROR,
                    errorMessage = t.message ?: "Native core init failed"
                )
            }
        }
    }

    fun activeProxy(): Proxy? {
        val host = activeProxyHost ?: return null
        val port = activeProxyPort
        if (port <= 0) return null
        return Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
    }

    fun startAndConnect(autoConnect: Boolean = true) {
        val dir = dataDir ?: return
        scope.launch {
            try {
                if (!Mobile.running()) {
                    _state.value = _state.value.copy(
                        status = if (autoConnect) SpiderVpnStatus.CONNECTING else SpiderVpnStatus.OFF,
                        errorMessage = null
                    )
                    Mobile.start(dir.absolutePath, autoConnect)
                    delay(450)
                } else if (autoConnect) {
                    Mobile.setOn(true)
                    Mobile.connect()
                }
                startPolling()
            } catch (t: Throwable) {
                val msg = t.message ?: "Failed to start Spider core"
                if (!msg.contains("already running", ignoreCase = true)) {
                    Log.e(TAG, "startAndConnect error", t)
                    _state.value = _state.value.copy(
                        status = SpiderVpnStatus.ERROR,
                        errorMessage = msg
                    )
                } else {
                    if (autoConnect) {
                        runCatching { Mobile.connect() }
                    }
                    startPolling()
                }
            }
        }
    }

    fun disconnect() {
        scope.launch {
            runCatching { Mobile.setOn(false) }
            clearActiveProxy()
            _state.value = _state.value.copy(
                status = SpiderVpnStatus.OFF,
                proxyAddress = "",
                errorMessage = null
            )
        }
    }

    fun signIn(email: String, password: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || password.isEmpty()) return
        scope.launch {
            _state.value = _state.value.copy(isSigningIn = true, errorMessage = null)
            try {
                // Ensure daemon is running so loopback dashboard API is reachable
                val dir = dataDir
                if (dir != null && !Mobile.running()) {
                    runCatching { Mobile.start(dir.absolutePath, false) }
                    delay(500)
                }
                val payload = JSONObject()
                    .put("email", trimmedEmail)
                    .put("password", password)
                    .toString()
                val resp = apiRequest("POST", "/api/signin", payload)
                Log.i(TAG, "signin start resp=$resp")
                handleSignInResponse(resp)
            } catch (t: Throwable) {
                _state.value = _state.value.copy(
                    isSigningIn = false,
                    errorMessage = t.message ?: "Sign-in failed"
                )
            }
        }
    }

    fun submitVerificationCode(code: String) {
        val cid = _state.value.challengeId ?: return
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return
        val prevUpdated = lastChallengeUpdated
        scope.launch {
            _state.value = _state.value.copy(
                isSigningIn = true,
                challengePrompt = "Checking...",
                captchaImageBase64 = null,
                errorMessage = null
            )
            try {
                val payload = JSONObject().put("value", trimmed).toString()
                val resp = apiRequest("POST", "/api/signin/$cid", payload)
                // If Go returned 409 ("not waiting for input"), it's already processing — poll GET instead
                val errStr = resp.optString("error")
                val initial = if (errStr.contains("not waiting for input", ignoreCase = true)) {
                    apiRequest("GET", "/api/signin/$cid", null)
                } else {
                    resp
                }
                handleSignInResponse(initial, ignoreUpdatedBefore = prevUpdated, fallbackId = cid)
            } catch (t: Throwable) {
                _state.value = _state.value.copy(
                    isSigningIn = false,
                    errorMessage = t.message ?: "Verification failed"
                )
            }
        }
    }

    @Volatile
    private var lastChallengeUpdated: String? = null

    fun cancelSignIn() {
        val cid = _state.value.challengeId
        _state.value = _state.value.copy(
            isSigningIn = false,
            challengeId = null,
            challengePrompt = null,
            captchaImageBase64 = null,
            errorMessage = null
        )
        if (!cid.isNullOrBlank()) {
            scope.launch {
                runCatching { apiRequest("DELETE", "/api/signin/$cid", null) }
            }
        }
    }

    private suspend fun handleSignInResponse(
        initial: JSONObject,
        ignoreUpdatedBefore: String? = null,
        fallbackId: String? = null
    ) {
        var current = initial
        val id = current.optString("id").ifBlank { fallbackId.orEmpty() }
        // Poll up to ~60s while Mozilla processes login / challenge steps
        repeat(90) { attempt ->
            val step = current.optString("step").lowercase()
            val err = current.optString("error").ifBlank { null }
            val errCode = current.optString("error_code").ifBlank { null }
            val captcha = current.optString("captcha").ifBlank { null }
            val msg = current.optString("message").ifBlank { null }
            val updated = current.optString("updated").ifBlank { null }
            Log.i(TAG, "signin poll id=$id step=$step errCode=$errCode err=$err msg=$msg hasCaptcha=${captcha != null}")

            // If we just submitted an answer and Go hasn't updated snapshot timestamp yet, keep polling
            if (attempt < 5 && ignoreUpdatedBefore != null && updated == ignoreUpdatedBefore && step.startsWith("need_")) {
                delay(450)
                if (id.isNotEmpty()) {
                    current = apiRequest("GET", "/api/signin/$id", null)
                }
                return@repeat
            }

            if (step == "done" || step == "complete" || current.optString("account_id").isNotEmpty()) {
                lastChallengeUpdated = null
                val emailNow = fetchFirstAccountEmail().orEmpty()
                Log.i(TAG, "signin done! email=$emailNow")
                _state.value = _state.value.copy(
                    status = SpiderVpnStatus.CONNECTING,
                    accountEmail = emailNow,
                    isSigningIn = false,
                    challengeId = null,
                    challengePrompt = null,
                    captchaImageBase64 = null,
                    errorMessage = null
                )
                startAndConnect(autoConnect = true)
                return
            }
            if (step == "failed" || step == "cancelled") {
                lastChallengeUpdated = null
                dumpDaemonLogs()
                _state.value = _state.value.copy(
                    isSigningIn = false,
                    challengeId = null,
                    challengePrompt = null,
                    captchaImageBase64 = null,
                    errorMessage = err ?: msg ?: "Sign-in failed"
                )
                return
            }
            if (step.startsWith("need_") || step.contains("code") || step.contains("otp") || step.contains("verify") || step.contains("totp") || step.contains("captcha")) {
                lastChallengeUpdated = updated
                _state.value = _state.value.copy(
                    isSigningIn = false,
                    challengeId = id,
                    challengePrompt = msg ?: "Enter verification",
                    captchaImageBase64 = captcha,
                    errorMessage = err
                )
                return
            }
            if (err != null && step != "working" && step != "starting") {
                _state.value = _state.value.copy(
                    isSigningIn = false,
                    errorMessage = err
                )
                return
            }
            if (msg != null) {
                _state.value = _state.value.copy(
                    challengePrompt = msg,
                    captchaImageBase64 = null
                )
            }
            delay(650)
            if (id.isNotEmpty()) {
                current = apiRequest("GET", "/api/signin/$id", null)
            }
        }
        val finalMsg = current.optString("message").ifBlank { current.optString("step") }
        _state.value = _state.value.copy(
            isSigningIn = false,
            challengeId = id.ifBlank { null },
            challengePrompt = finalMsg.ifBlank { null },
            captchaImageBase64 = current.optString("captcha").ifBlank { null },
            errorMessage = current.optString("error").ifBlank { "Timed out waiting for Firefox" }
        )
    }

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                try {
                    val isRunning = runCatching { Mobile.running() }.getOrDefault(false)
                    if (!isRunning) {
                        clearActiveProxy()
                        val err = runCatching { Mobile.lastError() }.getOrDefault("")
                        _state.value = _state.value.copy(
                            status = if (err.isNotBlank()) SpiderVpnStatus.ERROR else SpiderVpnStatus.OFF,
                            proxyAddress = "",
                            errorMessage = err.ifBlank { null }
                        )
                    } else {
                        val isOn = runCatching { Mobile.isOn() }.getOrDefault(false)
                        val pending = runCatching { Mobile.connectPending() }.getOrDefault(false)
                        val proxyAddr = runCatching { Mobile.proxyAddress() }.getOrDefault("")
                        val country = runCatching { Mobile.exitCountry() }.getOrDefault("")
                        val lastErr = runCatching { Mobile.lastError() }.getOrDefault("")
                        val accountEmail = fetchFirstAccountEmail()

                        if (isOn && proxyAddr.isNotBlank() && !pending) {
                            val parts = proxyAddr.split(":")
                            val host = parts.getOrNull(0)?.ifBlank { "127.0.0.1" } ?: "127.0.0.1"
                            val port = parts.getOrNull(1)?.toIntOrNull() ?: 10810
                            val changed = activeProxyHost != host || activeProxyPort != port
                            activeProxyHost = host
                            activeProxyPort = port
                            if (changed) {
                                VpnResilientHttp.onNetworkChanged()
                            }
                            _state.value = _state.value.copy(
                                status = SpiderVpnStatus.CONNECTED,
                                proxyAddress = proxyAddr,
                                exitCountry = country,
                                accountEmail = accountEmail ?: _state.value.accountEmail,
                                errorMessage = null
                            )
                        } else if (isOn && pending) {
                            clearActiveProxy()
                            _state.value = _state.value.copy(
                                status = SpiderVpnStatus.CONNECTING,
                                proxyAddress = proxyAddr,
                                exitCountry = country,
                                accountEmail = accountEmail ?: _state.value.accountEmail
                            )
                        } else if (accountEmail == null && isOn) {
                            clearActiveProxy()
                            _state.value = _state.value.copy(
                                status = SpiderVpnStatus.NEEDS_LOGIN,
                                proxyAddress = "",
                                accountEmail = ""
                            )
                        } else {
                            clearActiveProxy()
                            _state.value = _state.value.copy(
                                status = if (lastErr.isNotBlank()) SpiderVpnStatus.ERROR else SpiderVpnStatus.OFF,
                                proxyAddress = "",
                                accountEmail = accountEmail.orEmpty(),
                                errorMessage = lastErr.ifBlank { null }
                            )
                        }
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Poll tick failed: ${t.message}")
                }
                delay(900)
            }
        }
    }

    private fun clearActiveProxy() {
        val hadProxy = activeProxyHost != null
        activeProxyHost = null
        activeProxyPort = 0
        if (hadProxy) {
            VpnResilientHttp.onNetworkChanged()
        }
    }

    private fun readLocalToken(): String? {
        val dir = dataDir ?: return null
        val tokenFile = File(dir, "local-api.token")
        if (!tokenFile.exists()) return null
        return runCatching { tokenFile.readText().trim().ifBlank { null } }.getOrNull()
    }

    private fun fetchFirstAccountEmail(): String? {
        return try {
            val token = readLocalToken() ?: return null
            val conn = (URL("$DASHBOARD_BASE_URL/api/accounts").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 1500
                readTimeout = 1500
                setRequestProperty("X-Local-Token", token)
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            conn.disconnect()
            val arr = if (text.startsWith("[")) {
                JSONArray(text)
            } else {
                val obj = JSONObject(text)
                obj.optJSONArray("accounts") ?: obj.optJSONArray("items") ?: JSONArray()
            }
            if (arr.length() == 0) null else arr.getJSONObject(0).optString("email").ifBlank { "Firefox Account" }
        } catch (_: Exception) {
            null
        }
    }

    private fun dumpDaemonLogs() {
        runCatching {
            val token = readLocalToken() ?: return
            val conn = (URL("$DASHBOARD_BASE_URL/api/logs").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 1500
                readTimeout = 2000
                setRequestProperty("X-Local-Token", token)
            }
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val lines = text.lines().takeLast(20)
                lines.forEach { line -> Log.e(TAG, "CORE_LOG: $line") }
            }
            conn.disconnect()
        }
    }

    private suspend fun apiRequest(method: String, path: String, jsonBody: String?): JSONObject = withContext(Dispatchers.IO) {
        val token = readLocalToken() ?: throw IllegalStateException("Local API token not ready")
        val conn = (URL("$DASHBOARD_BASE_URL$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("X-Local-Token", token)
            setRequestProperty("Content-Type", "application/json")
            if (jsonBody != null) {
                doOutput = true
                outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            }
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        val obj = runCatching { JSONObject(text) }.getOrElse { JSONObject().put("error", text.ifBlank { "HTTP $code" }) }
        if (code !in 200..299 && obj.optString("error").isBlank()) {
            obj.put("error", "HTTP $code")
        }
        obj
    }
}
