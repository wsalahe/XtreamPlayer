package com.wsalahe.xtreamplayer.data

import org.json.JSONArray
import org.json.JSONObject

class XtreamApi(private val server: Server) {

    private fun apiUrl(action: String? = null, extra: String = ""): String {
        val sb = StringBuilder(server.base)
        sb.append("/player_api.php?username=").append(enc(server.username))
            .append("&password=").append(enc(server.password))
        if (action != null) sb.append("&action=").append(action)
        if (extra.isNotEmpty()) sb.append(extra)
        return sb.toString()
    }

    fun userInfo(): UserInfo? {
        val body = Http.get(apiUrl())
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val info = json.optJSONObject("user_info") ?: return null
        val formats = ArrayList<String>()
        info.optJSONArray("allowed_output_formats")?.let { arr ->
            for (i in 0 until arr.length()) formats.add(arr.optString(i))
        }
        return UserInfo(
            status = info.optString("status"),
            expDate = info.optString("exp_date").toLongOrNull() ?: info.optLong("exp_date", 0L),
            activeCons = info.optString("active_cons").toIntOrNull() ?: info.optInt("active_cons", 0),
            maxConnections = info.optString("max_connections").toIntOrNull() ?: info.optInt("max_connections", 0),
            formats = formats,
            username = info.optString("username"),
            isTrial = info.optString("is_trial") == "1"
        )
    }

    fun checkLogin(): Boolean {
        val body = Http.get(apiUrl())
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return false
        val info = json.optJSONObject("user_info") ?: return false
        val auth = info.opt("auth")
        return when (auth) {
            is Boolean -> auth
            is Number -> auth.toInt() == 1
            else -> auth?.toString() == "1"
        }
    }

    private fun toArray(body: String): JSONArray {
        val t = body.trim()
        if (t.startsWith("[")) return JSONArray(t)
        val o = JSONObject(t)
        o.optJSONArray("categories")?.let { return it }
        return JSONArray()
    }

    fun categories(tab: Tab): List<Category> {
        val action = when (tab) {
            Tab.LIVE -> "get_live_categories"
            Tab.MOVIES -> "get_vod_categories"
            Tab.SERIES -> "get_series_categories"
        }
        val arr = toArray(Http.get(apiUrl(action)))
        val out = ArrayList<Category>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("category_id")
            if (id.isEmpty()) continue
            val name = o.optString("category_name").ifEmpty { id }
            out.add(Category(id, name))
        }
        return out.sortedBy { it.name.lowercase() }
    }

    fun items(tab: Tab, categoryId: String?): List<MediaItem> {
        val action = when (tab) {
            Tab.LIVE -> "get_live_streams"
            Tab.MOVIES -> "get_vod_streams"
            Tab.SERIES -> "get_series"
        }
        val extra = if (categoryId.isNullOrEmpty()) "" else "&category_id=" + enc(categoryId)
        val arr = toArray(Http.get(apiUrl(action, extra)))
        val out = ArrayList<MediaItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = when (tab) {
                Tab.SERIES -> o.optString("series_id")
                else -> o.optString("stream_id")
            }
            if (id.isEmpty() || id == "0") continue
            val name = firstNonEmpty(o.optString("name"), o.optString("title"))
            if (name.isEmpty()) continue
            val icon = firstNonEmpty(o.optString("stream_icon"), o.optString("cover"), o.optString("movie_image"))
            out.add(
                MediaItem(
                    id = id,
                    name = name,
                    icon = icon.ifEmpty { null },
                    categoryId = o.optString("category_id").ifEmpty { null },
                    num = o.optString("num").toIntOrNull() ?: 0,
                    ext = o.optString("container_extension").ifEmpty { null },
                    tab = tab,
                    plot = firstNonEmpty(o.optString("plot"), o.optString("description")).ifEmpty { null },
                    rating = o.optString("rating").ifEmpty { null },
                    year = o.optString("releaseDate").take(4).ifEmpty { null }
                )
            )
        }
        return if (tab == Tab.LIVE) out.sortedBy { if (it.num > 0) it.num else Int.MAX_VALUE } else out
    }


    /**
     * The VOD and series catalogues on a real line are 16 MB and 7 MB of JSON. Parsing those with
     * org.json builds half a million strings at once and kills the app on a phone, so a light scan
     * reads the fields we need straight out of the text and never materialises the object graph.
     */
    fun countItems(tab: Tab): Int = stats(tab).total

    /**
     * How many entries each category holds, from one pass over the same list the app already
     * downloads for counts. Nothing is retained except the numbers.
     */
    class Stats(val total: Int, val counts: Map<String, Int>, val art: Map<String, String>)

    fun stats(tab: Tab): Stats {
        val action = when (tab) {
            Tab.LIVE -> "get_live_streams"
            Tab.MOVIES -> "get_vod_streams"
            Tab.SERIES -> "get_series"
        }
        val out = HashMap<String, Int>(1024)
        val art = HashMap<String, String>(256)
        val idKey = if (tab == Tab.SERIES) "\"series_id\"" else "\"stream_id\""
        var total = 0
        Http.scan(apiUrl(action), 60000) { win ->
            var t = win.indexOf(idKey)
            while (t >= 0) {
                total++
                t = win.indexOf(idKey, t + idKey.length)
            }
            var i = win.indexOf("\"category_id\"")
            while (i >= 0) {
                var j = i + 13
                while (j < win.length && (win[j] == ':' || win[j].isWhitespace() || win[j] == '"')) j++
                val start = j
                while (j < win.length && win[j] != '"' && win[j] != ',' && win[j] != '}') j++
                if (j > start) {
                    val id = win.substring(start, j).trim()
                    if (id.isNotEmpty()) {
                        out[id] = (out[id] ?: 0) + 1
                        // the artwork for the folder card is the poster of its first entry
                        if (!art.containsKey(id)) artBefore(win, i)?.let { art[id] = it }
                    }
                }
                i = win.indexOf("\"category_id\"", i + 13)
            }
        }
        return Stats(total, out, art)
    }

    /**
     * The image of the item that ends just before [before]: the API writes stream_icon (or cover on
     * a series) ahead of category_id inside the same object, so the nearest one backwards is the
     * poster of that entry. Bounded to a short window so the scan stays linear.
     */
    private fun artBefore(win: String, before: Int): String? {
        val from = maxOf(0, before - 4000)
        val seg = win.substring(from, before)
        val k = maxOf(seg.lastIndexOf("\"stream_icon\""), seg.lastIndexOf("\"cover\""))
        if (k < 0) return null
        var j = seg.indexOf(':', k)
        if (j < 0) return null
        j++
        while (j < seg.length && (seg[j] == ' ' || seg[j] == '\t')) j++
        if (j >= seg.length || seg[j] != '"') return null
        j++
        val start = j
        while (j < seg.length && seg[j] != '"') j++
        return seg.substring(start, j).takeIf { it.startsWith("http") }
    }

    fun itemsLite(tab: Tab): List<MediaItem> {
        val action = when (tab) {
            Tab.LIVE -> "get_live_streams"
            Tab.MOVIES -> "get_vod_streams"
            Tab.SERIES -> "get_series"
        }
        val body = Http.get(apiUrl(action), 60000).trim()
        if (!body.startsWith("[")) return emptyList()
        val core = body.substring(1, body.length - 1)
        val out = ArrayList<MediaItem>(8192)
        var pos = 0
        while (pos < core.length) {
            val start = core.indexOf('{', pos)
            if (start < 0) break
            val sep = core.indexOf("},{", start)
            val frag = if (sep < 0) core.substring(start) else core.substring(start, sep + 1)
            pos = if (sep < 0) core.length else sep + 2
            val id = if (tab == Tab.SERIES) field(frag, "series_id") else field(frag, "stream_id")
            if (id.isNullOrEmpty() || id == "0") continue
            val name = field(frag, "name")?.takeIf { it.isNotEmpty() } ?: field(frag, "title") ?: continue
            out.add(
                MediaItem(
                    id = id,
                    name = name,
                    icon = field(frag, "stream_icon")?.ifEmpty { null }
                        ?: field(frag, "cover")?.ifEmpty { null },
                    categoryId = field(frag, "category_id")?.ifEmpty { null },
                    ext = field(frag, "container_extension")?.ifEmpty { null },
                    tab = tab
                )
            )
        }
        return out
    }

    private fun field(frag: String, key: String): String? {
        val k = "\"" + key + "\""
        var i = frag.indexOf(k)
        if (i < 0) return null
        i += k.length
        while (i < frag.length && (frag[i] == ':' || frag[i].isWhitespace())) i++
        if (i >= frag.length) return null
        if (frag[i] != '"') {
            val end = frag.indexOfAny(charArrayOf(',', '}'), i)
            return frag.substring(i, if (end < 0) frag.length else end).trim().ifEmpty { null }
        }
        val sb = StringBuilder()
        i++
        while (i < frag.length && frag[i] != '"') {
            val c = frag[i]
            if (c == '\\' && i + 1 < frag.length) {
                i++
                when (val e = frag[i]) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    'r' -> sb.append('\r')
                    else -> sb.append(e)
                }
            } else sb.append(c)
            i++
        }
        return sb.toString()
    }

    fun vodInfo(streamId: String): VodInfo? {
        val body = Http.get(apiUrl("get_vod_info", "&vod_id=" + enc(streamId)))
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val info = root.optJSONObject("info") ?: root
        val movie = root.optJSONObject("movie_data")
        val name = firstNonEmpty(info.optString("name"), info.optString("o_name"), movie?.optString("name") ?: "")
        if (name.isEmpty()) return null
        return VodInfo(
            id = streamId,
            name = name,
            icon = firstNonEmpty(info.optString("movie_image"), info.optString("cover_big")).ifEmpty { null },
            plot = firstNonEmpty(info.optString("plot"), info.optString("description")).ifEmpty { null },
            year = firstNonEmpty(info.optString("releasedate"), info.optString("release_date")).take(4).ifEmpty { null },
            genre = info.optString("genre").ifEmpty { null },
            cast = firstNonEmpty(info.optString("cast"), info.optString("actors")).ifEmpty { null },
            director = info.optString("director").ifEmpty { null },
            duration = firstNonEmpty(info.optString("duration"), info.optString("episode_run_time")).ifEmpty { null },
            rating = firstNonEmpty(info.optString("rating"), info.optString("rating_5based")).ifEmpty { null },
            ext = movie?.optString("container_extension")?.ifEmpty { "mp4" } ?: "mp4"
        )
    }

    fun seriesDetail(seriesId: String): SeriesDetail {
        val body = Http.get(apiUrl("get_series_info", "&series_id=" + enc(seriesId)))
        val json = JSONObject(body)
        val eps = json.optJSONObject("episodes") ?: return SeriesDetail(emptyList())
        val seasons = ArrayList<Pair<Int, List<Episode>>>()
        val keys = eps.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: 0 }
        for (k in keys) {
            val arr = eps.optJSONArray(k) ?: continue
            val list = ArrayList<Episode>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isEmpty()) continue
                val info = o.optJSONObject("info")
                list.add(
                    Episode(
                        id = id,
                        title = o.optString("title").ifEmpty { "Episode ${i + 1}" },
                        season = o.optString("season").toIntOrNull() ?: (k.toIntOrNull() ?: 1),
                        number = o.optString("episode_num").toIntOrNull() ?: (i + 1),
                        ext = o.optString("container_extension").ifEmpty { "mp4" },
                        plot = info?.optString("plot")?.ifEmpty { null },
                        icon = info?.optString("movie_image")?.ifEmpty { null }
                    )
                )
            }
            if (list.isNotEmpty()) {
                seasons.add(Pair(k.toIntOrNull() ?: (seasons.size + 1), list.sortedBy { it.number }))
            }
        }
        return SeriesDetail(seasons)
    }

    fun seriesInfoUrl(seriesId: String): String = apiUrl("get_series_info", "&series_id=" + enc(seriesId))

    fun liveUrl(id: String, ext: String): String =
        "${server.base}/live/${encPath(server.username)}/${encPath(server.password)}/$id.$ext"

    fun vodUrl(id: String, ext: String): String =
        "${server.base}/movie/${encPath(server.username)}/${encPath(server.password)}/$id.$ext"

    fun seriesUrl(episodeId: String, ext: String): String =
        "${server.base}/series/${encPath(server.username)}/${encPath(server.password)}/$episodeId.$ext"
}
