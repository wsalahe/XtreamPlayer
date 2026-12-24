package com.wsalahe.xtreamplayer

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wsalahe.xtreamplayer.data.Category
import com.wsalahe.xtreamplayer.data.Episode
import com.wsalahe.xtreamplayer.data.HistoryEntry
import com.wsalahe.xtreamplayer.data.Http
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Repo
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.ServerKind
import com.wsalahe.xtreamplayer.data.ServerStore
import com.wsalahe.xtreamplayer.data.Tab
import com.wsalahe.xtreamplayer.data.UserInfo
import com.wsalahe.xtreamplayer.data.XtreamApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AppVm(app: Application) : AndroidViewModel(app) {

    val store = ServerStore(app)

    var servers by mutableStateOf(store.servers())
        private set
    var current by mutableStateOf<Server?>(null)
        private set
    var tab by mutableStateOf(Tab.LIVE)
        private set
    var categories by mutableStateOf<List<Category>>(emptyList())
        private set
    var items by mutableStateOf<List<MediaItem>>(emptyList())
        private set
    var selectedCategory by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var query by mutableStateOf("")
    var favOnly by mutableStateOf(false)
        private set
    var favs by mutableStateOf<Set<String>>(emptySet())
        private set
    var favItems by mutableStateOf<List<MediaItem>>(emptyList())
        private set
    var favServers by mutableStateOf(store.favouriteServers())
        private set
    var history by mutableStateOf(store.history())
        private set
    var statuses by mutableStateOf<Map<String, UserInfo?>>(emptyMap())
        private set
    var pings by mutableStateOf<Map<String, Long>>(emptyMap())
        private set
    var counts by mutableStateOf<Map<Tab, Int>>(emptyMap())

    /** The folder the viewer has open in the current section, and the last one per section. */
    var openCategory by mutableStateOf<String?>(null)
    var lastCategory by mutableStateOf<Map<Tab, String?>>(emptyMap())
    var categoryCounts by mutableStateOf<Map<String, Int>>(emptyMap())
    var categoryArt by mutableStateOf<Map<String, String>>(emptyMap())

    // ---- updates
    var updateRelease by mutableStateOf<com.wsalahe.xtreamplayer.data.Updater.Release?>(null)
    var updateProgress by mutableStateOf(-1)      // -1 idle, 0..100 while downloading
    var updateBusy by mutableStateOf(false)
    var updateMessage by mutableStateOf<String?>(null)  // update_ready / update_none / update_error / update_nonet / update_signature
    var updatePermissionNeeded by mutableStateOf(false)

    /** One strong title for the home hero: real art, real plot, straight from the provider. */
    var featured by mutableStateOf<MediaItem?>(null)

    /** True while a detail sheet covers the screen, so the shell can step out of its way. */
    var detailOpen by mutableStateOf(false)
    var catCounts by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var language by mutableStateOf(store.language())
        private set
    var liveFormat by mutableStateOf(store.liveFormat())
        private set
    var profileName by mutableStateOf(store.profileName())
        private set

    init {
        val last = store.lastServerId()
        val reopen = servers.firstOrNull { it.id == last } ?: servers.firstOrNull()
        if (reopen != null) {
            current = reopen
            refreshFavourites(reopen)
            load()
        }
        refreshAllStatus()
    }

    fun favKey(item: MediaItem): String = "${item.tab.name}:${item.id}"

    fun isFav(item: MediaItem): Boolean = favItems.any { it.id == item.id && it.tab == item.tab }

    fun toggleFav(item: MediaItem) {
        val server = current ?: return
        store.toggleFavourite(server.id, item)
        refreshFavourites(server)
    }

    private fun refreshFavourites(server: Server) {
        favItems = store.favourites(server.id)
        favs = favItems.map { favKey(it) }.toSet()
    }

    fun updateQuery(q: String) {
        query = q
    }

    fun updateFavOnly(v: Boolean) {
        favOnly = v
    }

    fun openServer(server: Server) {
        if (current?.id != server.id) {
            counts = emptyMap()
            countsLoaded = false
            featuredLoaded = false
            featured = null
        }
        current = server
        store.setLastServerId(server.id)
        refreshFavourites(server)
        selectedCategory = null
        query = ""
        favOnly = false
        tab = Tab.LIVE
        load()
    }

    fun selectTab(t: Tab) {
        if (tab == t) return
        tab = t
        // a section always opens on its folders
        selectedCategory = null
        openCategory = null
        query = ""
        load()
    }

    /** Opening a folder: remembered per section so the viewer can see where they were. */
    fun openFolder(id: String) {
        openCategory = id
        selectedCategory = id
        lastCategory = lastCategory + (tab to id)
        load()
    }

    fun openFavourites() {
        openCategory = "__fav"
        selectedCategory = null
        favOnly = true
        lastCategory = lastCategory + (tab to "__fav")
        load()
    }

    fun closeFolder() {
        openCategory = null
        selectedCategory = null
        favOnly = false
        items = emptyList()
        error = null
        loading = false
    }

    fun selectCategory(id: String?) {
        if (id == null) closeFolder() else if (openCategory != id) openFolder(id)
    }

    private var loadToken = 0

    fun load() {
        val server = current ?: return
        val myToken = ++loadToken
        error = null
        // paint from disk first: folders and the open grid appear at once, the network corrects later
        val peekCats = Repo.peekCategories(server, tab)
        if (peekCats != null) categories = peekCats
        Repo.peekCategoryCounts(server, tab)?.let { categoryCounts = it }
        categoryArt = Repo.peekCategoryArt(server, tab)
        val folder = openCategory
        if (folder == null) {
            items = emptyList()
            loading = peekCats == null
        } else {
            val peek = Repo.peekItems(server, tab, folder)
            if (peek != null) {
                items = peek
                loading = false
            } else {
                items = emptyList()
                loading = true
            }
        }
        viewModelScope.launch {
            try {
                val cats = Repo.categories(server, tab)
                if (myToken != loadToken) return@launch
                categories = cats
                if (folder == "__fav") {
                    val all = Repo.index(server, tab)
                    if (myToken != loadToken) return@launch
                    items = all.filter { isFav(it) }
                } else if (folder != null) {
                    val list = Repo.items(server, tab, folder)
                    if (myToken != loadToken) return@launch
                    items = list
                    catCounts = mapOf(folder to list.size)
                }
                loading = false
                // the folder cards carry a count each; this is one pass over the list we already
                // fetch, and it is kept on disk so the next visit is instant
                if (folder == null && categoryCounts.isEmpty()) {
                    runCatching { Repo.stats(server, tab) }.getOrNull()?.let { (_, per) ->
                        if (myToken == loadToken && per.isNotEmpty()) categoryCounts = per
                        if (myToken == loadToken) categoryArt = Repo.peekCategoryArt(server, tab)
                    }
                }
            } catch (e: Exception) {
                if (myToken != loadToken) return@launch
                loading = false
                if (folder != null) error = describeError(server, e)
            }
        }
    }

    private fun describeError(server: Server, e: Exception): String {
        val info = statuses[server.id]
        if (info != null && info.limitReached) {
            return "connection_limit:${info.activeCons}:${info.maxConnections}"
        }
        val msg = e.message ?: "error"
        if (msg.contains("401") || msg.contains("403")) return "auth_rejected"
        if (msg.contains("458")) return "connection_busy"
        return msg
    }

    fun addServer(server: Server): Server {
        servers = store.upsert(server)
        return server
    }

    fun newId(): String = UUID.randomUUID().toString().take(8)

    fun deleteServer(id: String) {
        servers = store.delete(id)
        Repo.clear()
        counts = emptyMap()
        if (current?.id == id) current = null
    }

    fun applyLanguage(code: String) {
        store.applyLanguage(code)
        language = code
    }

    fun applyLiveFormat(f: String) {
        store.applyLiveFormat(f)
        liveFormat = f
    }

    fun applyProfileName(n: String) {
        store.applyProfileName(n)
        profileName = n
    }

    fun visibleItems(): List<MediaItem> {
        // a list from another tab must never render under this tab's header
        var list = items.filter { it.tab == tab }
        if (favOnly) list = list.filter { isFav(it) }
        val q = query.trim()
        if (q.isNotEmpty()) list = list.filter { it.name.contains(q, ignoreCase = true) }
        return list
    }

    fun supportsTabs(): Boolean = current?.kind != ServerKind.M3U

    // ---- status / health ----

    fun refreshAllStatus() {
        val list = servers
        viewModelScope.launch {
            for (s in list) {
                if (s.kind == ServerKind.XTREAM) refreshStatus(s)
            }
        }
    }

    fun refreshStatus(server: Server) {
        if (server.kind == ServerKind.M3U) {
            val started = System.currentTimeMillis()
            viewModelScope.launch {
                val ms = withContext(Dispatchers.IO) {
                    runCatching { Http.get(server.m3uUrl.trim(), 15000) }.map { System.currentTimeMillis() - started }.getOrNull()
                }
                pings = pings + (server.id to (ms ?: -1L))
            }
            return
        }
        viewModelScope.launch {
            val started = System.currentTimeMillis()
            val info = withContext(Dispatchers.IO) {
                runCatching { XtreamApi(server).userInfo() }.getOrNull()
            }
            val ms = System.currentTimeMillis() - started
            if (info != null) {
                store.setStatus(server.id, info)
                statuses = statuses + (server.id to info)
                pings = pings + (server.id to ms)
            } else {
                pings = pings + (server.id to -1L)
            }
        }
    }

    private var countsLoaded = false

    /** Loads the real counts for the home tiles without waiting for the user to open each tab. */
    fun loadCounts() {
        val server = current ?: return
        if (countsLoaded) return
        countsLoaded = true
        val stored = HashMap<Tab, Int>()
        for (t in listOf(Tab.LIVE, Tab.MOVIES, Tab.SERIES)) {
            Repo.peekCount(server, t)?.let { if (it > 0) stored[t] = it }
        }
        if (stored.isNotEmpty()) counts = counts + stored
        viewModelScope.launch {
            for (t in listOf(Tab.LIVE, Tab.MOVIES, Tab.SERIES)) {
                runCatching { Repo.stats(server, t) }.getOrNull()?.let { (n, per) ->
                    if (n > 0) counts = counts + (t to n)
                    if (t == tab && per.isNotEmpty()) categoryCounts = per
                    if (t == tab) categoryArt = Repo.peekCategoryArt(server, t)
                }
            }
        }
    }

    private var featuredLoaded = false

    fun loadFeatured() {
        val server = current ?: return
        if (featuredLoaded) return
        featuredLoaded = true
        viewModelScope.launch {
            val first = runCatching { Repo.categories(server, Tab.MOVIES) }.getOrNull()?.firstOrNull()?.id
            val list = runCatching { Repo.items(server, Tab.MOVIES, first) }.getOrNull() ?: return@launch
            featured = list.firstOrNull { !it.icon.isNullOrBlank() }
                ?: list.firstOrNull()
        }
    }

    fun clearResume(entry: HistoryEntry) {
        val item = MediaItem(
            id = entry.key.substringAfter(":"),
            name = entry.name,
            icon = entry.icon,
            tab = runCatching { Tab.valueOf(entry.tab) }.getOrDefault(Tab.MOVIES)
        )
        val ep = if (entry.episodeId != null) Episode(
            id = entry.episodeId,
            title = entry.episodeTitle ?: "",
            season = entry.season,
            number = entry.number,
            ext = "mp4"
        ) else null
        saveResume(item, ep, 0)
        store.putHistory(entry.copy(positionMs = 0, updatedAt = System.currentTimeMillis()))
        history = store.history()
    }

    fun statusOf(server: Server): UserInfo? = statuses[server.id] ?: store.status(server.id)

    fun pingOf(server: Server): Long? = pings[server.id]

    fun toggleFavouriteServer(id: String) {
        favServers = store.toggleFavouriteServer(id)
    }

    // ---- continue watching ----

    fun saveHistory(entry: HistoryEntry) {
        store.putHistory(entry)
        history = store.history()
    }

    fun removeHistory(entry: HistoryEntry) {
        store.removeHistory(entry.serverId, entry.key)
        history = store.history()
    }

    fun resumeFor(item: MediaItem, episode: Episode?): Long {
        val server = current ?: return 0L
        val key = if (episode != null) "E:${episode.id}" else favKey(item)
        return store.resume(server.id, key)
    }

    fun saveResume(item: MediaItem, episode: Episode?, ms: Long) {
        val server = current ?: return
        val key = if (episode != null) "E:${episode.id}" else favKey(item)
        store.setResume(server.id, key, ms)
    }

    // ---- global search ----

    var searchResults by mutableStateOf<List<MediaItem>>(emptyList())
        private set
    var searching by mutableStateOf(false)
        private set

    fun searchAll(q: String) {
        val server = current ?: return
        if (q.trim().length < 2) {
            searchResults = emptyList()
            return
        }
        searching = true
        viewModelScope.launch {
            val out = ArrayList<MediaItem>()
            for (t in listOf(Tab.MOVIES, Tab.LIVE, Tab.SERIES)) {
                runCatching { Repo.index(server, t) }.getOrNull()?.let { list ->
                    out.addAll(list.filter { it.name.contains(q.trim(), ignoreCase = true) }.take(60))
                }
            }
            searchResults = out
            searching = false
        }
    }

    // ---- updates -------------------------------------------------------------

    fun checkUpdate(force: Boolean = false) {
        val app = getApplication<android.app.Application>()
        viewModelScope.launch {
            updateBusy = true
            updateMessage = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (!force && com.wsalahe.xtreamplayer.data.Updater.metered(app)) return@runCatching null
                    com.wsalahe.xtreamplayer.data.Updater.check(app, force)
                }
            }
            updateBusy = false
            result.onSuccess { r ->
                updateRelease = r
                updateMessage = if (r == null) "update_none" else "update_ready"
            }.onFailure {
                updateMessage = if (it is java.io.IOException) "update_nonet" else "update_error"
            }
        }
    }

    fun downloadUpdate() {
        val app = getApplication<android.app.Application>()
        val release = updateRelease ?: return
        viewModelScope.launch {
            updateBusy = true
            updateProgress = 0
            updateMessage = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    com.wsalahe.xtreamplayer.data.Updater.download(app, release) { pct, _ ->
                        updateProgress = if (pct >= 0) pct else 0
                    }
                }
            }
            updateBusy = false
            updateProgress = -1
            result.onSuccess { file ->
                updateMessage = "update_downloaded"
                if (com.wsalahe.xtreamplayer.data.Updater.canInstall(app)) {
                    runCatching { com.wsalahe.xtreamplayer.data.Updater.install(app, file) }
                        .onFailure { updateMessage = "update_error" }
                } else {
                    updatePermissionNeeded = true
                }
            }.onFailure {
                updateMessage = if (it is java.io.IOException) "update_nonet" else "update_error"
            }
        }
    }

    fun installDownloaded() {
        val app = getApplication<android.app.Application>()
        val file = java.io.File(app.cacheDir, "update/update.apk")
        if (!file.exists()) {
            updateMessage = "update_error"
            return
        }
        if (!com.wsalahe.xtreamplayer.data.Updater.canInstall(app)) {
            updatePermissionNeeded = true
            return
        }
        runCatching { com.wsalahe.xtreamplayer.data.Updater.install(app, file) }
            .onFailure { updateMessage = "update_signature" }
    }

    fun openInstallPermission() {
        com.wsalahe.xtreamplayer.data.Updater.openInstallPermission(getApplication())
    }

    fun openUpdatePage() {
        com.wsalahe.xtreamplayer.data.Updater.openPage(
            getApplication(),
            updateRelease?.pageUrl ?: "https://github.com/wsalahe/XtreamPlayer/releases/latest"
        )
    }
}
