package com.wsalahe.xtreamplayer.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads with real quality tiers.
 *
 * A provider that serves HLS publishes a master playlist listing its variants (resolution and
 * bandwidth). Those are the qualities he can actually pick, with the size each one will take,
 * computed from bandwidth times the playlist's own duration. A provider that serves one plain
 * file gets one tier, and the sheet says so instead of showing dead options.
 */
data class QualityTier(
    val label: String,
    val url: String,
    val bandwidth: Long = 0L,
    val height: Int = 0,
    val sizeBytes: Long = 0L
) {
    val isHls: Boolean get() = url.contains(".m3u8", ignoreCase = true)
}

data class DownloadTask(
    val key: String,
    val name: String,
    val poster: String?,
    val quality: String,
    val serverId: String,
    val tab: String,
    val episodeId: String? = null,
    val totalBytes: Long = 0L,
    val bytes: Long = 0L,
    val state: String = STATE_QUEUED,
    val filePath: String? = null,
    val error: String? = null
) {
    val progress: Float
        get() = if (totalBytes > 0) (bytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

const val STATE_QUEUED = "queued"
const val STATE_RUNNING = "running"
const val STATE_PAUSED = "paused"
const val STATE_DONE = "done"
const val STATE_FAILED = "failed"

/** true while the player is on screen: a download takes the only connection */
object Playback {
    var active by mutableStateOf(false)
}

object Downloads {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<String, Job>()
    /* one connection on his line: the queue is the gate */
    private val gate = Mutex()
    private val cancelFlags = HashMap<String, Boolean>()

    var tasks by mutableStateOf<List<DownloadTask>>(emptyList())
        private set

    fun dir(context: Context): File = File(context.filesDir, "downloads").apply { mkdirs() }

    fun isDownloaded(key: String): Boolean = tasks.any { it.key == key && it.state == STATE_DONE }

    fun taskFor(key: String): DownloadTask? = tasks.firstOrNull { it.key == key }

    // ---------------------------------------------------------------- qualities

    suspend fun qualities(
        server: Server,
        item: MediaItem,
        episode: Episode?,
        format: String = "auto"
    ): List<QualityTier> = withContext(Dispatchers.IO) {
        val url = Repo.streamUrl(server, item, episode, format)
        if (url.contains(".m3u8", true)) {
            val master = runCatching { Http.get(url, 20000) }.getOrNull().orEmpty()
            val variants = parseMaster(master, url)
            if (variants.isNotEmpty()) return@withContext variants
            val single = measurePlaylist(url, master)
            return@withContext listOf(QualityTier("الأصلي", url, 0L, 0, single))
        }
        val len = headLength(url)
        val ext = url.substringAfterLast('.', "mp4").uppercase()
        listOf(QualityTier(ext, url, 0L, 0, len))
    }

    private fun parseMaster(body: String, baseUrl: String): List<QualityTier> {
        if (!body.contains("#EXT-X-STREAM-INF")) return emptyList()
        val lines = body.lines()
        val out = ArrayList<QualityTier>()
        var pending: String? = null
        var height = 0
        var bandwidth = 0L
        for (raw in lines) {
            val line = raw.trim()
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                bandwidth = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                height = Regex("RESOLUTION=\\d+x(\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                pending = ""
            } else if (pending != null && line.isNotEmpty() && !line.startsWith("#")) {
                val uri = resolve(baseUrl, line)
                val size = runCatching {
                    val media = Http.get(uri, 20000)
                    measurePlaylist(uri, media, bandwidth)
                }.getOrDefault(0L)
                out += QualityTier(
                    label = if (height > 0) "${height}p" else if (bandwidth > 0) "${bandwidth / 1000} kbps" else "Auto",
                    url = uri,
                    bandwidth = bandwidth,
                    height = height,
                    sizeBytes = size
                )
                pending = null
            }
        }
        return out.sortedByDescending { it.height * 100000L + it.bandwidth }
    }

    /** Size of a media playlist: duration from its EXTINF lines times its bandwidth. */
    private fun measurePlaylist(url: String, body: String, bandwidth: Long = 0L): Long {
        var duration = 0.0
        Regex("#EXTINF:([0-9.]+)").findAll(body).forEach { duration += it.groupValues[1].toDoubleOrNull() ?: 0.0 }
        val bw = if (bandwidth > 0) bandwidth else {
            Regex("BANDWIDTH=(\\d+)").find(body)?.groupValues?.get(1)?.toLongOrNull() ?: 900_000L
        }
        if (duration <= 0.0) return 0L
        return (bw / 8.0 * duration).toLong()
    }

    private fun resolve(baseUrl: String, uri: String): String {
        if (uri.startsWith("http://") || uri.startsWith("https://")) return uri
        val cut = baseUrl.lastIndexOf('/')
        val root = if (cut >= 0) baseUrl.substring(0, cut + 1) else baseUrl
        return root + uri.removePrefix("./")
    }

    /**
     * Size before download. Many IPTV panels answer HEAD with no length, so fall back to a
     * one-byte range request and read the total out of Content-Range. A size he can see is the
     * whole point of the quality sheet.
     */
    private fun headLength(url: String): Long {
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "HEAD"
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", Http.userAgent)
        if (append) {
            val have = runCatching { File(target.absolutePath).length() }.getOrDefault(0L)
            if (have > 0) conn.setRequestProperty("Range", "bytes=$have-")
        }
            val len = conn.contentLengthLong
            conn.disconnect()
            if (len > 0) return len
        }
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", Http.userAgent)
            conn.setRequestProperty("Range", "bytes=0-0")
            val range = conn.getHeaderField("Content-Range")
            val len = conn.contentLengthLong
            conn.disconnect()
            val total = range?.substringAfter('/')?.toLongOrNull()
            if (total != null && total > 0) return total
            if (len > 0) return len
        }
        return 0L
    }

    // ---------------------------------------------------------------- download

    fun start(
        context: Context,
        server: Server,
        item: MediaItem,
        tier: QualityTier,
        episode: Episode? = null
    ) {
        val key = "${item.tab.name}:${item.id}:${episode?.id ?: ""}:${tier.label}"
        if (jobs[key]?.isActive == true) return
        val existing = taskFor(key)
        if (existing != null && existing.state == STATE_DONE) return
        upsert(
            DownloadTask(
                key = key,
                name = if (episode != null) "${item.name} · ${episode.title}" else item.name,
                poster = item.icon,
                quality = tier.label,
                serverId = server.id,
                tab = item.tab.name,
                episodeId = episode?.id,
                totalBytes = tier.sizeBytes,
                state = STATE_QUEUED
            )
        )
        cancelFlags[key] = false
        jobs[key] = scope.launch {
            try {
                runDownload(context, key, item, tier, episode)
            } catch (e: Exception) {
                patch(key) { it.copy(state = STATE_FAILED, error = e.message ?: "download failed") }
            }
        }
    }

    fun pause(key: String) {
        cancelFlags[key] = true
        jobs[key]?.cancel()
        patch(key) { it.copy(state = STATE_PAUSED) }
    }

    fun resume(context: Context, server: Server, item: MediaItem, episode: Episode?, tier: QualityTier) {
        cancelFlags[keyOf(item, episode, tier)] = false
        start(context, server, item, tier, episode)
    }

    fun cancel(context: Context, key: String) {
        cancelFlags[key] = true
        jobs[key]?.cancel()
        val task = taskFor(key)
        task?.filePath?.let { runCatching { File(it).delete() } }
        tasks = tasks.filterNot { it.key == key }
    }

    fun remove(context: Context, key: String) {
        val task = taskFor(key)
        task?.filePath?.let { runCatching { File(it).delete() } }
        tasks = tasks.filterNot { it.key == key }
    }

    private fun keyOf(item: MediaItem, episode: Episode?, tier: QualityTier) =
        "${item.tab.name}:${item.id}:${episode?.id ?: ""}:${tier.label}"

    private suspend fun runDownload(
        context: Context,
        key: String,
        item: MediaItem,
        tier: QualityTier,
        episode: Episode?
    ) = gate.withLock {
        runDownloadLocked(context, key, item, tier, episode)
    }

    private suspend fun runDownloadLocked(
        context: Context,
        key: String,
        item: MediaItem,
        tier: QualityTier,
        episode: Episode?
    ) {
        val safe = (item.name + "_" + (episode?.title ?: "") + "_" + tier.label)
            .replace(Regex("[^A-Za-z0-9\\u0600-\\u06FF._-]"), "_")
            .take(60)
        val target = if (tier.isHls) File(dir(context), "$safe.ts") else File(dir(context), "$safe." + tier.url.substringAfterLast('.', "mp4"))
        patch(key) { it.copy(filePath = target.absolutePath, state = STATE_RUNNING) }

        if (tier.isHls) {
            val playlist = Http.get(tier.url, 20000)
            val segments = playlist.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
                .map { resolve(tier.url, it) }
            val total = if (tier.sizeBytes > 0) tier.sizeBytes else segments.size * 900_000L
            patch(key) { it.copy(totalBytes = total) }
            target.delete()
            segments.forEach { seg ->
                if (cancelFlags[key] == true) return
                copyUrl(seg, target, append = true) { written ->
                    patch(key) { it.copy(bytes = written) }
                }
            }
            val shown = publish(context, target, target.name)
            patch(key) { it.copy(state = STATE_DONE, bytes = target.length(), filePath = shown ?: target.absolutePath) }
            if (shown != null) runCatching { target.delete() }
        } else {
            target.delete()
            /* resume where the provider allows it: ask for the rest of the file */
            val have = if (target.exists()) target.length() else 0L
            copyUrl(tier.url, target, append = have > 0) { written ->
                patch(key) { it.copy(bytes = written) }
            }
            val shown = publish(context, target, target.name)
            patch(key) { it.copy(state = STATE_DONE, bytes = target.length(), filePath = shown ?: target.absolutePath) }
            if (shown != null) runCatching { target.delete() }
        }
    }

    /**
     * Put the finished file where he can see it: the phone's Downloads folder.
     * Returns a uri the player can open, or null when the platform refuses and
     * the app-private copy stays the source.
     */
    private fun publish(context: Context, file: File, name: String): String? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mimeOf(name))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Kasb")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out, 64 * 1024) }
            } ?: return null
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Kasb").apply { mkdirs() }
            val out = File(dir, name)
            file.inputStream().use { input -> FileOutputStream(out).use { input.copyTo(it, 64 * 1024) } }
            MediaScannerConnection.scanFile(context, arrayOf(out.absolutePath), null, null)
            "file://" + out.absolutePath
        }
    }

    private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "ts" -> "video/mp2t"
        "avi" -> "video/x-msvideo"
        "webm" -> "video/webm"
        else -> "application/octet-stream"
    }

    /** the uri of a finished download for this film or episode, if there is one */
    fun doneUri(item: MediaItem, episode: Episode?): String? =
        tasks.firstOrNull {
            it.state == STATE_DONE && it.tab == item.tab.name && it.key.startsWith(item.tab.name + ":" + item.id + ":" + (episode?.id ?: "") + ":")
        }?.filePath

    private fun copyUrl(
        url: String,
        target: File,
        append: Boolean,
        onProgress: (Long) -> Unit
    ): Long {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 20000
        conn.readTimeout = 30000
        conn.setRequestProperty("User-Agent", Http.userAgent)
        conn.inputStream.use { input ->
            RandomAccessFile(target, "rw").use { raf ->
                if (append) raf.seek(raf.length()) else raf.setLength(0)
                val buf = ByteArray(64 * 1024)
                var total = raf.length()
                var last = total
                var n: Int
                while (input.read(buf).also { n = it } > 0) {
                    raf.write(buf, 0, n)
                    total += n
                    if (total - last > 256 * 1024) {
                        last = total
                        onProgress(total)
                    }
                }
                onProgress(total)
                return total
            }
        }
    }

    private fun upsert(task: DownloadTask) {
        tasks = tasks.filterNot { it.key == task.key } + task
    }

    private fun patch(key: String, block: (DownloadTask) -> DownloadTask) {
        tasks = tasks.map { if (it.key == key) block(it) else it }
    }
}
