package com.wsalahe.xtreamplayer.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Repo {

    private val catCache = HashMap<String, List<Category>>()
    private val itemCache = HashMap<String, List<MediaItem>>()
    private val m3uCache = HashMap<String, List<MediaItem>>()
    private val indexCache = HashMap<String, List<MediaItem>>()

    fun clear() {
        DiskCache.trim()
        catCache.clear()
        itemCache.clear()
        m3uCache.clear()
        indexCache.clear()
    }

    private suspend fun playlist(server: Server): List<MediaItem> = withContext(Dispatchers.IO) {
        m3uCache[server.id]?.let { return@withContext it }
        val body = Http.get(server.m3uUrl.trim(), 40000)
        val list = M3uParser.parse(body)
        if (list.isEmpty()) throw IllegalStateException("empty playlist")
        m3uCache[server.id] = list
        list
    }

    private fun catKey(server: Server, tab: Tab) = "cat|${server.id}|$tab"
    private fun itemKey(server: Server, tab: Tab, categoryId: String?) = "it|${server.id}|$tab|${categoryId ?: ""}"
    private fun countKey(server: Server, tab: Tab) = "n|${server.id}|$tab"

    private const val FRESH_MS = 6L * 60 * 60 * 1000

    private fun encodeCategories(list: List<Category>): String {
        val arr = org.json.JSONArray()
        for (c in list) arr.put(org.json.JSONArray().put(c.id).put(c.name))
        return arr.toString()
    }

    private fun decodeCategories(raw: String): List<Category> {
        val arr = org.json.JSONArray(raw)
        val out = ArrayList<Category>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONArray(i) ?: continue
            out.add(Category(o.optString(0), o.optString(1)))
        }
        return out
    }

    private fun encodeItems(list: List<MediaItem>): String {
        val arr = org.json.JSONArray()
        for (i in list) {
            arr.put(
                org.json.JSONArray()
                    .put(i.id).put(i.name).put(i.icon ?: "").put(i.categoryId ?: "")
                    .put(i.num).put(i.ext ?: "")
            )
        }
        return arr.toString()
    }

    private fun decodeItems(raw: String, tab: Tab): List<MediaItem> {
        val arr = org.json.JSONArray(raw)
        val out = ArrayList<MediaItem>(arr.length())
        for (k in 0 until arr.length()) {
            val o = arr.optJSONArray(k) ?: continue
            val id = o.optString(0)
            if (id.isEmpty()) continue
            out.add(
                MediaItem(
                    id = id,
                    name = o.optString(1),
                    icon = o.optString(2).ifEmpty { null },
                    categoryId = o.optString(3).ifEmpty { null },
                    num = o.optInt(4),
                    ext = o.optString(5).ifEmpty { null },
                    tab = tab
                )
            )
        }
        return out
    }

    /** What is on disk right now, however old: used to paint the screen before the network answers. */
    fun peekCategories(server: Server, tab: Tab): List<Category>? =
        DiskCache.get(catKey(server, tab))?.let { runCatching { decodeCategories(it) }.getOrNull() }

    fun peekItems(server: Server, tab: Tab, categoryId: String?): List<MediaItem>? =
        DiskCache.get(itemKey(server, tab, categoryId))?.let { runCatching { decodeItems(it, tab) }.getOrNull() }

    fun peekCount(server: Server, tab: Tab): Int? =
        DiskCache.get(countKey(server, tab))?.toIntOrNull()

    suspend fun categories(server: Server, tab: Tab): List<Category> = withContext(Dispatchers.IO) {
        val key = "${server.id}|$tab"
        catCache[key]?.let { return@withContext it }
        DiskCache.get(catKey(server, tab), FRESH_MS)?.let { raw ->
            runCatching { decodeCategories(raw) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                catCache[key] = it
                return@withContext it
            }
        }
        val list = if (server.kind == ServerKind.M3U) {
            playlist(server).mapNotNull { it.categoryId }.distinct().sorted()
                .mapIndexed { i, name -> Category("g$i", name) }
        } else {
            XtreamApi(server).categories(tab)
        }
        catCache[key] = list
        if (list.isNotEmpty()) DiskCache.put(catKey(server, tab), encodeCategories(list))
        list
    }

    suspend fun items(server: Server, tab: Tab, categoryId: String?): List<MediaItem> = withContext(Dispatchers.IO) {
        val key = "${server.id}|$tab|${categoryId ?: ""}"
        itemCache[key]?.let { return@withContext it }
        DiskCache.get(itemKey(server, tab, categoryId), FRESH_MS)?.let { raw ->
            runCatching { decodeItems(raw, tab) }.getOrNull()?.takeIf { it.isNotEmpty() }?.let {
                itemCache[key] = it
                return@withContext it
            }
        }
        val list = if (server.kind == ServerKind.M3U) {
            val all = playlist(server)
            if (categoryId.isNullOrEmpty()) {
                all
            } else {
                val name = categories(server, tab).firstOrNull { it.id == categoryId }?.name
                all.filter { it.categoryId == name }
            }
        } else {
            XtreamApi(server).items(tab, categoryId)
        }
        itemCache[key] = list
        if (list.isNotEmpty()) DiskCache.put(itemKey(server, tab, categoryId), encodeItems(list))
        list
    }

    /** Names and ids for the whole catalogue, read without building the JSON object graph. */
    suspend fun index(server: Server, tab: Tab): List<MediaItem> = withContext(Dispatchers.IO) {
        val key = "${server.id}|idx|$tab"
        indexCache[key]?.let { return@withContext it }
        val list = if (server.kind == ServerKind.M3U) playlist(server).filter { it.tab == tab }
        else XtreamApi(server).itemsLite(tab)
        indexCache[key] = list
        list
    }

    private fun countsKey(server: Server, tab: Tab) = "cc|${server.id}|$tab"

    private fun artKey(server: Server, tab: Tab) = "ca|${server.id}|$tab"

    /** One poster per folder, taken from the first entry in it; empty until the first scan lands. */
    fun peekCategoryArt(server: Server, tab: Tab): Map<String, String> =
        DiskCache.get(artKey(server, tab))?.let { raw ->
            runCatching {
                val o = org.json.JSONObject(raw)
                val m = HashMap<String, String>(o.length())
                for (k in o.keys()) o.optString(k).takeIf { it.isNotEmpty() }?.let { m[k] = it }
                m
            }.getOrNull()
        } ?: emptyMap()

    fun peekCategoryCounts(server: Server, tab: Tab): Map<String, Int>? =
        DiskCache.get(countsKey(server, tab))?.let { raw ->
            runCatching {
                val o = org.json.JSONObject(raw)
                val m = HashMap<String, Int>(o.length())
                for (k in o.keys()) m[k] = o.optInt(k)
                m
            }.getOrNull()
        }

    /** Total entries and per-folder counts from a single pass, kept on disk for six hours. */
    suspend fun stats(server: Server, tab: Tab): Pair<Int, Map<String, Int>> = withContext(Dispatchers.IO) {
        val cachedMap = peekCategoryCounts(server, tab)
        val cachedTotal = DiskCache.get(countKey(server, tab), FRESH_MS)?.toIntOrNull()
        if (cachedMap != null && cachedMap.isNotEmpty() && cachedTotal != null && cachedTotal > 0) {
            return@withContext cachedTotal to cachedMap
        }
        if (server.kind == ServerKind.M3U) {
            val all = playlist(server)
            val m = HashMap<String, Int>()
            for (i in all) {
                val k = i.categoryId ?: continue
                m[k] = (m[k] ?: 0) + 1
            }
            val art = HashMap<String, String>()
            for (i in all) {
                val k = i.categoryId ?: continue
                if (!art.containsKey(k)) i.icon?.let { art[k] = it }
            }
            if (art.isNotEmpty()) {
                val o = org.json.JSONObject()
                for ((k, v) in art) o.put(k, v)
                DiskCache.put(artKey(server, tab), o.toString())
            }
            return@withContext all.size to m
        }
        val st = XtreamApi(server).stats(tab)
        val total = st.total
        val m = st.counts
        if (st.art.isNotEmpty()) {
            val o = org.json.JSONObject()
            for ((k, v) in st.art) o.put(k, v)
            DiskCache.put(artKey(server, tab), o.toString())
        }
        if (m.isNotEmpty()) {
            val o = org.json.JSONObject()
            for ((k, v) in m) o.put(k, v)
            DiskCache.put(countsKey(server, tab), o.toString())
        }
        if (total > 0) DiskCache.put(countKey(server, tab), total.toString())
        total to m
    }

    suspend fun count(server: Server, tab: Tab): Int = withContext(Dispatchers.IO) {
        val cached = DiskCache.get(countKey(server, tab), FRESH_MS)?.toIntOrNull()
        if (cached != null && cached > 0) return@withContext cached
        val n = if (server.kind == ServerKind.M3U) playlist(server).count { it.tab == tab }
        else XtreamApi(server).countItems(tab)
        if (n > 0) DiskCache.put(countKey(server, tab), n.toString())
        n
    }

    suspend fun seriesDetail(server: Server, seriesId: String): SeriesDetail = withContext(Dispatchers.IO) {
        XtreamApi(server).seriesDetail(seriesId)
    }

    suspend fun vodInfo(server: Server, streamId: String): VodInfo? = withContext(Dispatchers.IO) {
        runCatching { XtreamApi(server).vodInfo(streamId) }.getOrNull()
    }

    suspend fun seriesInfo(server: Server, seriesId: String): MediaItem? = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.get(
                XtreamApi(server).let { it.seriesInfoUrl(seriesId) }
            )
            val root = org.json.JSONObject(body)
            val info = root.optJSONObject("info") ?: return@runCatching null
            MediaItem(
                id = seriesId,
                name = info.optString("name"),
                icon = info.optString("cover").ifEmpty { null },
                tab = Tab.SERIES,
                plot = info.optString("plot").ifEmpty { null },
                rating = info.optString("rating").ifEmpty { null },
                year = info.optString("releaseDate").take(4).ifEmpty { null },
                genre = info.optString("genre").ifEmpty { null },
                cast = info.optString("cast").ifEmpty { null },
                director = info.optString("director").ifEmpty { null }
            )
        }.getOrNull()
    }

    fun streamUrl(server: Server, item: MediaItem, episode: Episode?, format: String): String {
        item.url?.let { return it }
        val api = XtreamApi(server)
        return when {
            episode != null -> api.seriesUrl(episode.id, episode.ext)
            item.tab == Tab.MOVIES -> api.vodUrl(item.id, item.ext ?: "mp4")
            else -> api.liveUrl(item.id, if (format == "ts") "ts" else "m3u8")
        }
    }
}
