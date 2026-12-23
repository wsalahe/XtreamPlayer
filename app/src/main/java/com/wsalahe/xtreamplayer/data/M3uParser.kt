package com.wsalahe.xtreamplayer.data

object M3uParser {

    private val attrRegex = Regex("([a-zA-Z0-9-]+)=\"([^\"]*)\"")

    fun parse(text: String): List<MediaItem> {
        val out = ArrayList<MediaItem>()
        var pending: MediaItem? = null
        var index = 0
        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("\uFEFF")
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val attrs = HashMap<String, String>()
                attrRegex.findAll(line).forEach { attrs[it.groupValues[1].lowercase()] = it.groupValues[2] }
                val name = line.substringAfterLast(",", "").trim()
                index++
                pending = MediaItem(
                    id = "m3u-$index",
                    name = name.ifEmpty { "Channel $index" },
                    icon = attrs["tvg-logo"]?.ifEmpty { null },
                    categoryId = attrs["group-title"]?.ifEmpty { null },
                    num = index,
                    tab = Tab.LIVE
                )
            } else if (!line.startsWith("#")) {
                val p = pending
                if (p != null) {
                    out.add(p.copy(id = "url:" + line.hashCode().toString(16) + "-$index", url = line))
                    pending = null
                }
            }
        }
        return out
    }
}
