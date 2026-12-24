package com.wsalahe.xtreamplayer.data

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * Small on-disk cache for the lists a line gives us.
 *
 * Without it every cold start re-downloads the categories and the first grid before anything
 * appears, and on a phone that is seconds of waiting and megabytes of data each time. With it the
 * app paints from disk immediately and only goes to the network when what it holds is old.
 */
object DiskCache {

    private const val MAX_ENTRIES = 220
    private var dir: File? = null

    fun init(context: Context) {
        val d = File(context.filesDir, "listcache")
        if (!d.exists()) d.mkdirs()
        dir = d
    }

    private fun fileFor(key: String): File? {
        val d = dir ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(key.toByteArray(Charsets.UTF_8))
        val name = digest.joinToString("") { "%02x".format(it) }.take(32)
        return File(d, name)
    }

    fun put(key: String, body: String) {
        val f = fileFor(key) ?: return
        runCatching {
            val tmp = File(f.parentFile, f.name + ".tmp")
            tmp.writeText(body)
            if (!tmp.renameTo(f)) {
                f.writeText(body)
                tmp.delete()
            }
        }
    }

    /** Age in milliseconds, or -1 when there is nothing stored. */
    fun ageMs(key: String): Long {
        val f = fileFor(key) ?: return -1
        if (!f.exists()) return -1
        return System.currentTimeMillis() - f.lastModified()
    }

    fun get(key: String, maxAgeMs: Long = Long.MAX_VALUE): String? {
        val f = fileFor(key) ?: return null
        if (!f.exists()) return null
        if (ageMs(key) > maxAgeMs) return null
        return runCatching { f.readText() }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun remove(key: String) {
        fileFor(key)?.delete()
    }

    /** Keeps the folder from growing without limit; oldest entries go first. */
    fun trim() {
        val d = dir ?: return
        val files = d.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= MAX_ENTRIES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_ENTRIES)
            .forEach { it.delete() }
    }

    fun clear() {
        dir?.listFiles()?.forEach { it.delete() }
    }
}
