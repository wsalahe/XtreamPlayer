package com.wsalahe.xtreamplayer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ServerStore(context: Context) {

    private val prefs = context.getSharedPreferences("xtream", Context.MODE_PRIVATE)

    // ---- servers ----

    fun servers(): List<Server> {
        val raw = prefs.getString("servers_enc", null)?.let { Crypto.decrypt(it) }
            ?: prefs.getString("servers", null)
            ?: return emptyList()
        val out = ArrayList<Server>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Server(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        kind = if (o.optString("kind") == "M3U") ServerKind.M3U else ServerKind.XTREAM,
                        host = o.optString("host"),
                        username = o.optString("username"),
                        password = o.optString("password"),
                        m3uUrl = o.optString("m3uUrl"),
                        liveFormat = o.optString("liveFormat", "auto")
                    )
                )
            }
        }
        return out
    }

    fun saveAll(list: List<Server>) {
        val arr = JSONArray()
        for (s in list) {
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("name", s.name)
                    .put("kind", s.kind.name)
                    .put("host", s.host)
                    .put("username", s.username)
                    .put("password", s.password)
                    .put("m3uUrl", s.m3uUrl)
                    .put("liveFormat", s.liveFormat)
            )
        }
        val plain = arr.toString()
        val enc = Crypto.encrypt(plain)
        prefs.edit()
            .apply {
                if (enc != null) putString("servers_enc", enc) else putString("servers", plain)
                remove("servers")
            }
            .apply()
    }

    fun upsert(server: Server): List<Server> {
        val list = servers().toMutableList()
        val idx = list.indexOfFirst { it.id == server.id }
        if (idx >= 0) list[idx] = server else list.add(server)
        saveAll(list)
        return list
    }

    fun delete(id: String): List<Server> {
        val list = servers().filterNot { it.id == id }
        saveAll(list)
        prefs.edit().remove("favs_$id").remove("status_$id").apply()
        return list
    }

    // ---- per server status ----

    fun status(serverId: String): UserInfo? {
        val raw = prefs.getString("status_$serverId", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val formats = ArrayList<String>()
            o.optJSONArray("formats")?.let { for (i in 0 until it.length()) formats.add(it.optString(i)) }
            UserInfo(
                status = o.optString("status"),
                expDate = o.optLong("expDate"),
                activeCons = o.optInt("activeCons"),
                maxConnections = o.optInt("maxConnections"),
                formats = formats,
                username = o.optString("username"),
                isTrial = o.optBoolean("isTrial")
            )
        }.getOrNull()
    }

    fun setStatus(serverId: String, info: UserInfo?) {
        if (info == null) return
        val o = JSONObject()
            .put("status", info.status)
            .put("expDate", info.expDate)
            .put("activeCons", info.activeCons)
            .put("maxConnections", info.maxConnections)
            .put("username", info.username)
            .put("isTrial", info.isTrial)
            .put("formats", JSONArray(info.formats))
        prefs.edit().putString("status_$serverId", o.toString()).apply()
    }

    // ---- favourites (full items, so they render without a network call) ----

    private fun itemToJson(item: MediaItem): JSONObject = JSONObject()
        .put("id", item.id)
        .put("name", item.name)
        .put("icon", item.icon ?: "")
        .put("categoryId", item.categoryId ?: "")
        .put("num", item.num)
        .put("ext", item.ext ?: "")
        .put("tab", item.tab.name)
        .put("plot", item.plot ?: "")
        .put("rating", item.rating ?: "")
        .put("year", item.year ?: "")
        .put("url", item.url ?: "")

    private fun jsonToItem(o: JSONObject): MediaItem = MediaItem(
        id = o.optString("id"),
        name = o.optString("name"),
        icon = o.optString("icon").ifEmpty { null },
        categoryId = o.optString("categoryId").ifEmpty { null },
        num = o.optInt("num"),
        ext = o.optString("ext").ifEmpty { null },
        tab = runCatching { Tab.valueOf(o.optString("tab")) }.getOrDefault(Tab.LIVE),
        plot = o.optString("plot").ifEmpty { null },
        rating = o.optString("rating").ifEmpty { null },
        year = o.optString("year").ifEmpty { null },
        url = o.optString("url").ifEmpty { null }
    )

    fun favourites(serverId: String): List<MediaItem> {
        val raw = prefs.getString("favs_$serverId", null) ?: return emptyList()
        val out = ArrayList<MediaItem>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) out.add(jsonToItem(arr.getJSONObject(i)))
        }
        return out
    }

    fun toggleFavourite(serverId: String, item: MediaItem): Boolean {
        val list = favourites(serverId).toMutableList()
        val idx = list.indexOfFirst { it.id == item.id && it.tab == item.tab }
        val added: Boolean
        if (idx >= 0) {
            list.removeAt(idx)
            added = false
        } else {
            list.add(item)
            added = true
        }
        val arr = JSONArray()
        for (i in list) arr.put(itemToJson(i))
        prefs.edit().putString("favs_$serverId", arr.toString()).apply()
        return added
    }

    fun isFavourite(serverId: String, item: MediaItem): Boolean =
        favourites(serverId).any { it.id == item.id && it.tab == item.tab }

    // ---- favourite servers ----

    fun favouriteServers(): Set<String> =
        HashSet(prefs.getStringSet("fav_servers", emptySet()) ?: emptySet())

    fun toggleFavouriteServer(id: String): Set<String> {
        val set = favouriteServers().toMutableSet()
        if (!set.add(id)) set.remove(id)
        prefs.edit().putStringSet("fav_servers", set).apply()
        return set
    }

    // ---- continue watching ----

    fun history(): List<HistoryEntry> {
        val raw = prefs.getString("history", null) ?: return emptyList()
        val out = ArrayList<HistoryEntry>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    HistoryEntry(
                        serverId = o.optString("serverId"),
                        key = o.optString("key"),
                        name = o.optString("name"),
                        icon = o.optString("icon").ifEmpty { null },
                        tab = o.optString("tab", "MOVIES"),
                        episodeId = o.optString("episodeId").ifEmpty { null },
                        episodeTitle = o.optString("episodeTitle").ifEmpty { null },
                        season = o.optInt("season"),
                        number = o.optInt("number"),
                        positionMs = o.optLong("positionMs"),
                        durationMs = o.optLong("durationMs"),
                        updatedAt = o.optLong("updatedAt")
                    )
                )
            }
        }
        return out.sortedByDescending { it.updatedAt }
    }

    fun putHistory(entry: HistoryEntry) {
        val list = history().filterNot { it.serverId == entry.serverId && it.key == entry.key }.toMutableList()
        list.add(0, entry)
        val trimmed = list.sortedByDescending { it.updatedAt }.take(40)
        val arr = JSONArray()
        for (h in trimmed) {
            arr.put(
                JSONObject()
                    .put("serverId", h.serverId)
                    .put("key", h.key)
                    .put("name", h.name)
                    .put("icon", h.icon ?: "")
                    .put("tab", h.tab)
                    .put("episodeId", h.episodeId ?: "")
                    .put("episodeTitle", h.episodeTitle ?: "")
                    .put("season", h.season)
                    .put("number", h.number)
                    .put("positionMs", h.positionMs)
                    .put("durationMs", h.durationMs)
                    .put("updatedAt", h.updatedAt)
            )
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    fun removeHistory(serverId: String, key: String) {
        val list = history().filterNot { it.serverId == serverId && it.key == key }
        val arr = JSONArray()
        for (h in list) {
            arr.put(JSONObject().put("serverId", h.serverId).put("key", h.key).put("name", h.name)
                .put("icon", h.icon ?: "").put("tab", h.tab).put("episodeId", h.episodeId ?: "")
                .put("episodeTitle", h.episodeTitle ?: "").put("season", h.season).put("number", h.number)
                .put("positionMs", h.positionMs).put("durationMs", h.durationMs).put("updatedAt", h.updatedAt))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    // ---- settings ----

    fun resume(serverId: String, key: String): Long = prefs.getLong("resume_${serverId}_$key", 0L)

    fun setResume(serverId: String, key: String, ms: Long) {
        prefs.edit().putLong("resume_${serverId}_$key", ms).apply()
    }

    fun lastPlayed(serverId: String): String? = prefs.getString("last_$serverId", null)

    fun setLastPlayed(serverId: String, key: String) {
        prefs.edit().putString("last_$serverId", key).apply()
    }

    fun language(): String = prefs.getString("lang", "ar") ?: "ar"

    fun applyLanguage(code: String) {
        prefs.edit().putString("lang", code).apply()
    }

    fun liveFormat(): String = prefs.getString("liveFormat", "auto") ?: "auto"

    fun applyLiveFormat(f: String) {
        prefs.edit().putString("liveFormat", f).apply()
    }

    fun deviceId(): String {
        val existing = prefs.getString("device_id", null)
        if (existing != null) return existing
        val id = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        prefs.edit().putString("device_id", id).apply()
        return id
    }

    fun lastServerId(): String? = prefs.getString("last_server_id", null)

    fun setLastServerId(id: String) {
        prefs.edit().putString("last_server_id", id).apply()
    }

    fun profileName(): String = prefs.getString("profile_name", "") ?: ""

    fun applyProfileName(n: String) {
        prefs.edit().putString("profile_name", n).apply()
    }
}
