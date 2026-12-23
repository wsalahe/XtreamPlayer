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
