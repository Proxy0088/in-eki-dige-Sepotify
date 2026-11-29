package com.music.app.core.network.newpipe

import com.music.app.core.network.VpnResilientHttp
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException
import java.util.concurrent.TimeUnit

class NewPipeOkHttpDownloader private constructor(
    private val client: OkHttpClient
) : Downloader() {

    companion object {
        @Volatile
        private var instance: NewPipeOkHttpDownloader? = null

        fun getInstance(): NewPipeOkHttpDownloader {
            return instance ?: synchronized(this) {
                instance ?: NewPipeOkHttpDownloader(
                    VpnResilientHttp.newBuilder()
                        .connectTimeout(20, TimeUnit.SECONDS)
                        .readTimeout(25, TimeUnit.SECONDS)
                        .build()
                ).also { instance = it }
            }
        }
    }

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requestBuilder = okhttp3.Request.Builder()
            .url(url)

        // Transfer headers
        headers?.forEach { (name, values) ->
            values.forEach { value ->
                requestBuilder.addHeader(name, value)
            }
        }

        // Set User-Agent if not present (case-insensitive check)
        val hasUserAgent = headers?.keys?.any { it.equals("User-Agent", ignoreCase = true) } == true
        if (!hasUserAgent) {
            requestBuilder.header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            )
        }

        val requestBody = if (dataToSend != null) {
            val contentType = headers?.get("Content-Type")?.firstOrNull()?.toMediaTypeOrNull()
            dataToSend.toRequestBody(contentType)
        } else if (httpMethod.equals("POST", ignoreCase = true)) {
            ByteArray(0).toRequestBody(null)
        } else {
            null
        }

        requestBuilder.method(httpMethod, requestBody)

        val response = try {
            client.newCall(requestBuilder.build()).execute()
        } catch (e: IOException) {
            android.util.Log.w("NewPipeDownloader", "Request failed [$httpMethod $url]: ${e.javaClass.simpleName}: ${e.message}")
            VpnResilientHttp.evictConnections()
            throw e
        }
        android.util.Log.d("NewPipeDownloader", "HTTP ${response.code} for $url")

        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("reCaptcha Challenge requested", url)
        }

        val responseBody: ResponseBody? = response.body
        val responseBodyString = responseBody?.string() ?: ""
        val latestUrl = response.request.url.toString()

        return Response(
            response.code,
            response.message,
            response.headers.toMultimap(),
            responseBodyString,
            latestUrl
        )
    }
}
