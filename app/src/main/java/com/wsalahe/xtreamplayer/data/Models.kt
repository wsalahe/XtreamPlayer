package com.wsalahe.xtreamplayer.data

import java.net.URLEncoder

enum class ServerKind { XTREAM, M3U }

enum class Tab { LIVE, MOVIES, SERIES }

data class Server(
    val id: String,
    val name: String,
    val kind: ServerKind = ServerKind.XTREAM,
    val host: String = "",
    val username: String = "",
    val password: String = "",
    val m3uUrl: String = "",
    val liveFormat: String = "auto"
) {
    val base: String
        get() {
            var h = host.trim()
            if (h.isEmpty()) return ""
            if (!h.startsWith("http://") && !h.startsWith("https://")) h = "http://$h"
            return h.trimEnd('/')
        }
}

fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

fun encPath(s: String): String = enc(s).replace("+", "%20")

data class Category(val id: String, val name: String)

data class MediaItem(
    val id: String,
    val name: String,
    val icon: String? = null,
    val categoryId: String? = null,
    val num: Int = 0,
    val ext: String? = null,
    val tab: Tab = Tab.LIVE,
    val plot: String? = null,
    val rating: String? = null,
    val year: String? = null,
    val url: String? = null,
    val genre: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val duration: String? = null
)

data class Episode(
    val id: String,
    val title: String,
    val season: Int,
    val number: Int,
    val ext: String,
    val plot: String? = null,
    val icon: String? = null
)

data class SeriesDetail(val seasons: List<Pair<Int, List<Episode>>>)

fun firstNonEmpty(vararg s: String): String = s.firstOrNull { it.isNotEmpty() } ?: ""

data class UserInfo(
    val status: String = "",
    val expDate: Long = 0,
    val activeCons: Int = 0,
    val maxConnections: Int = 0,
    val formats: List<String> = emptyList(),
    val username: String = "",
    val isTrial: Boolean = false
) {
    val daysLeft: Int
        get() = if (expDate <= 0) 0 else (((expDate * 1000L) - System.currentTimeMillis()) / 86400000L).toInt()

    val expired: Boolean
        get() = expDate > 0 && expDate * 1000L < System.currentTimeMillis()

    val limitReached: Boolean
        get() = maxConnections > 0 && activeCons >= maxConnections

    val active: Boolean
        get() = status.equals("Active", true) && !expired
}

data class HistoryEntry(
    val serverId: String,
    val key: String,
    val name: String,
    val icon: String? = null,
    val tab: String = "MOVIES",
    val episodeId: String? = null,
    val episodeTitle: String? = null,
    val season: Int = 0,
    val number: Int = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val updatedAt: Long = 0
) {
    val progress: Float
        get() = if (durationMs <= 0) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

data class VodInfo(
    val id: String,
    val name: String,
    val icon: String? = null,
    val plot: String? = null,
    val year: String? = null,
    val genre: String? = null,
    val cast: String? = null,
    val director: String? = null,
    val duration: String? = null,
    val rating: String? = null,
    val ext: String = "mp4"
)
