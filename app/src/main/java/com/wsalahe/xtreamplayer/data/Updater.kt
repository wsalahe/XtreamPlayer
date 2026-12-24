package com.wsalahe.xtreamplayer.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.FileProvider
import com.wsalahe.xtreamplayer.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Updates from the project's own releases.
 *
 * The check is one small request to the latest-release endpoint and its answer is kept for six
 * hours, so opening the app does not hammer GitHub. The comparison uses the version code, not the
 * name, because a name can be rewritten while the code is what Android actually enforces.
 */
object Updater {

    private const val REPO = "wsalahe/XtreamPlayer"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"
    private const val PREFS = "update"
    private const val CACHE_MS = 6L * 60 * 60 * 1000

    data class Release(
        val versionCode: Int,
        val versionName: String,
        val notes: String,
        val sizeBytes: Long,
        val apkUrl: String,
        val pageUrl: String
    )

    class NotMetered(val metered: Boolean)

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun metered(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    /** Returns a newer release, or null when the installed build is current. */
    fun check(context: Context, force: Boolean): Release? {
        val p = prefs(context)
        val cachedAt = p.getLong("checked_at", 0L)
        if (!force && System.currentTimeMillis() - cachedAt < CACHE_MS) {
            p.getString("cached", null)?.let { return parseCached(it) }
        }
        val body = Http.get(API, 15000)
        val root = JSONObject(body)
        val tag = root.optString("tag_name").removePrefix("v")
        val page = root.optString("html_url")
        val notes = root.optString("body")
        var code = 0
        var name = tag
        var size = 0L
        var apk = ""

        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val an = a.optString("name")
                when {
                    an == "version.json" -> {
                        val info = runCatching { JSONObject(Http.get(a.optString("browser_download_url"), 15000)) }.getOrNull()
                        if (info != null) {
                            code = info.optInt("versionCode", 0)
                            name = info.optString("versionName", tag)
                        }
                    }
                    an.endsWith(".apk") -> {
                        apk = a.optString("browser_download_url")
                        size = a.optLong("size", 0L)
                    }
                }
            }
        }
        // a release without version.json still counts if its tag is newer than what we run
        if (code <= 0) code = tagCode(tag)
        val release = Release(code, name, notes, size, apk, page)
        p.edit().putLong("checked_at", System.currentTimeMillis())
            .putString("cached", encode(release)).apply()
        return release.takeIf { it.versionCode > BuildConfig.VERSION_CODE && it.apkUrl.isNotEmpty() }
    }

    private fun tagCode(tag: String): Int {
        val parts = tag.split('.', '-')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return major * 10000 + minor * 100 + patch
    }

    private fun encode(r: Release) = JSONObject()
        .put("versionCode", r.versionCode).put("versionName", r.versionName)
        .put("notes", r.notes).put("sizeBytes", r.sizeBytes)
        .put("apkUrl", r.apkUrl).put("pageUrl", r.pageUrl).toString()

    private fun parseCached(raw: String): Release? = runCatching {
        val o = JSONObject(raw)
        Release(
            o.optInt("versionCode"), o.optString("versionName"), o.optString("notes"),
            o.optLong("sizeBytes"), o.optString("apkUrl"), o.optString("pageUrl")
        )
    }.getOrNull()

    /**
     * Downloads the APK to a .part file and only renames it once every byte is there, so a broken
     * download can never be mistaken for a valid update.
     */
    fun download(context: Context, release: Release, onProgress: (Int, Long) -> Unit): File {
        val dir = File(context.cacheDir, "update").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val part = File(dir, "update.apk.part")
        val done = File(dir, "update.apk")
        val conn = URL(release.apkUrl).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 20000
        conn.readTimeout = 30000
        conn.setRequestProperty("User-Agent", Http.userAgent)
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            val total = release.sizeBytes.takeIf { it > 0 } ?: conn.contentLengthLong
            var read = 0L
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        read += n
                        onProgress(if (total > 0) ((read * 100) / total).toInt() else -1, read)
                    }
                }
            }
            if (total > 0 && read != total) throw IllegalStateException("short download")
            if (!part.renameTo(done)) throw IllegalStateException("cannot keep the file")
            return done
        } catch (e: Exception) {
            part.delete()
            done.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openPage(context: Context, url: String) {
        if (url.isEmpty()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
