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

    fun get(url: String, timeoutMs: Int = 20000): String {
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
            if (code !in 200..299) throw IOException("HTTP $code")
            return body
        } finally {
            conn.disconnect()
        }
    }
}
