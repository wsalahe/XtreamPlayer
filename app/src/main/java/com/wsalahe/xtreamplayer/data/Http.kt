package com.wsalahe.xtreamplayer.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Http {

    /** Stable player identity: one device id per install, kept across restarts. */
    var userAgent: String = "XtreamPlayer/1.2 (Android)"

    fun initIdentity(deviceId: String) {
        val model = android.os.Build.MODEL ?: "Android"
        val release = android.os.Build.VERSION.RELEASE ?: ""
        userAgent = "XtreamPlayer/1.2 (Linux; Android $release; $model) device-$deviceId"
    }

    /**
     * The provider lines most people buy allow a single concurrent connection. When the app fires
     * several player_api calls at once, some come back 401/458 even though the login is fine.
     * So requests are serialized here and a transient rejection is retried a couple of times.
     */
    private val gate = Any()

    private class Retryable(message: String) : IOException(message)

    fun get(url: String, timeoutMs: Int = 20000): String {
        synchronized(gate) {
            var last: IOException? = null
            for (attempt in 0 until 3) {
                try {
                    return getOnce(url, timeoutMs)
                } catch (e: Retryable) {
                    last = e
                    if (attempt < 2) try { Thread.sleep(600L * (attempt + 1)) } catch (_: InterruptedException) {}
                }
            }
            throw last ?: IOException("HTTP failed")
        }
    }

    private fun getOnce(url: String, timeoutMs: Int): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.instanceFollowRedirects = true
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", userAgent)
        conn.setRequestProperty("Accept", "*/*")
        conn.setRequestProperty("Connection", "close")
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                if (code == 401 || code == 403 || code == 429 || code == 458 || code >= 500) {
                    throw Retryable("HTTP $code")
                }
                throw IOException("HTTP $code")
            }
            return body
        } finally {
            conn.disconnect()
        }
    }
}
