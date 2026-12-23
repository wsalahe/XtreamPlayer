package com.wsalahe.xtreamplayer.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Repo {

    private val catCache = HashMap<String, List<Category>>()
    private val itemCache = HashMap<String, List<MediaItem>>()
    private val m3uCache = HashMap<String, List<MediaItem>>()
    private val indexCache = HashMap<String, List<MediaItem>>()

    fun clear() {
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

    suspend fun categories(server: Server, tab: Tab): List<Category> = withContext(Dispatchers.IO) {
        val key = "${server.id}|$tab"
        catCache[key]?.let { return@withContext it }
        val list = if (server.kind == ServerKind.M3U) {
            playlist(server).mapNotNull { it.categoryId }.distinct().sorted()
                .mapIndexed { i, name -> Category("g$i", name) }
        } else {
            XtreamApi(server).categories(tab)
        }
        catCache[key] = list
        list
    }

    suspend fun items(server: Server, tab: Tab, categoryId: String?): List<MediaItem> = withContext(Dispatchers.IO) {
        val key = "${server.id}|$tab|${categoryId ?: ""}"
        itemCache[key]?.let { return@withContext it }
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

    suspend fun count(server: Server, tab: Tab): Int = withContext(Dispatchers.IO) {
        if (server.kind == ServerKind.M3U) playlist(server).count { it.tab == tab }
        else XtreamApi(server).countItems(tab)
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
