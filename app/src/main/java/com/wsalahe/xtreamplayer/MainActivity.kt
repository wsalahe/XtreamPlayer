package com.wsalahe.xtreamplayer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wsalahe.xtreamplayer.data.Episode
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.ServerKind
import com.wsalahe.xtreamplayer.ui.AddServerScreen
import com.wsalahe.xtreamplayer.ui.MainShell
import com.wsalahe.xtreamplayer.ui.SplashOverlay
import com.wsalahe.xtreamplayer.ui.PlayerScreen
import com.wsalahe.xtreamplayer.ui.SearchScreen
import com.wsalahe.xtreamplayer.ui.SeriesScreen
import com.wsalahe.xtreamplayer.ui.ServersManagerScreen
import com.wsalahe.xtreamplayer.ui.ShellTab
import com.wsalahe.xtreamplayer.ui.XtreamTheme

class MainActivity : ComponentActivity() {


    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val deep = intent
        setContent {
            val vm: AppVm = viewModel()
            XtreamTheme {
                var splash by remember { mutableStateOf(true) }
                Box(Modifier.fillMaxSize()) {
                    AppRoot(vm, deep)
                    if (splash) SplashOverlay { splash = false }
                }
            }
        }
    }
}

sealed interface Route {
    data object Servers : Route
    data class AddServer(val existing: Server? = null) : Route
    data object Shell : Route
    data class Series(val item: MediaItem) : Route
    data class Play(
        val item: MediaItem,
        val episode: Episode?,
        val queue: List<MediaItem>,
        val index: Int
    ) : Route
    data object Search : Route
}

private fun serverFromIntent(uri: Uri?, vm: AppVm): Server? {
    if (uri == null || uri.host != "add") return null
    val kind = uri.getQueryParameter("kind") ?: "xtream"
    val name = uri.getQueryParameter("name") ?: "Server"
    val server = if (kind == "m3u") {
        Server(id = vm.newId(), name = name, kind = ServerKind.M3U, m3uUrl = uri.getQueryParameter("url") ?: "")
    } else {
        Server(
            id = vm.newId(),
            name = name,
            kind = ServerKind.XTREAM,
            host = uri.getQueryParameter("host") ?: "",
            username = uri.getQueryParameter("user") ?: "",
            password = uri.getQueryParameter("pass") ?: ""
        )
    }
    val ok = if (server.kind == ServerKind.M3U) server.m3uUrl.isNotEmpty() else server.host.isNotEmpty()
    if (!ok) return null
    val existing = vm.servers.firstOrNull {
        if (server.kind == ServerKind.M3U) it.m3uUrl.trim() == server.m3uUrl.trim()
        else it.host.trim().equals(server.host.trim(), true) && it.username.trim() == server.username.trim()
    }
    if (existing != null) return existing
    vm.addServer(server)
    return server
}

@Composable
fun AppRoot(vm: AppVm, intent: Intent?) {
    val stack = remember { mutableStateListOf<Route>(if (vm.current == null) Route.Servers else Route.Shell) }
    var shellTab by remember { mutableStateOf(ShellTab.HOME) }
    val deep = remember { serverFromIntent(intent?.data, vm) }

    LaunchedEffect(deep) {
        val s = deep ?: return@LaunchedEffect
        vm.openServer(s)
        vm.refreshStatus(s)
        stack.clear()
        stack.add(Route.Shell)
    }

    BackHandler(enabled = stack.size > 1) {
        stack.removeAt(stack.lastIndex)
    }

    val server = vm.current
    when (val route = stack.last()) {
        is Route.Servers -> ServersManagerScreen(
            vm = vm,
            onOpen = { s ->
                vm.openServer(s)
                vm.refreshStatus(s)
                stack.clear()
                stack.add(Route.Shell)
            },
            onAdd = { stack.add(Route.AddServer()) },
            onEdit = { s -> stack.add(Route.AddServer(s)) },
            onBack = if (server != null) ({ stack.removeAt(stack.lastIndex) }) else null
        )

        is Route.AddServer -> AddServerScreen(
            vm = vm,
            existing = route.existing,
            onBack = { stack.removeAt(stack.lastIndex) },
            onSaved = { s ->
                vm.openServer(s)
                vm.refreshStatus(s)
                stack.clear()
                stack.add(Route.Shell)
            }
        )

        is Route.Shell -> {
            if (server == null) {
                stack.clear()
                stack.add(Route.Servers)
            } else {
                MainShell(
                    vm = vm,
                    tab = shellTab,
                    onTab = { shellTab = it },
                    onOpenServers = { stack.add(Route.Servers) },
                    onAddServer = { stack.add(Route.AddServer()) },
                    onPlay = { item, queue, index -> stack.add(Route.Play(item, null, queue, index)) },
                    onOpenSeries = { item -> stack.add(Route.Series(item)) },
                    onPlayEpisode = { item, ep -> stack.add(Route.Play(item, ep, emptyList(), 0)) },
                    onResume = { entry ->
                        val item = MediaItem(
                            id = entry.key.substringAfter(":"),
                            name = entry.name,
                            icon = entry.icon,
                            tab = runCatching { com.wsalahe.xtreamplayer.data.Tab.valueOf(entry.tab) }
                                .getOrDefault(com.wsalahe.xtreamplayer.data.Tab.MOVIES),
                            ext = "mp4"
                        )
                        val ep = if (entry.episodeId != null) Episode(
                            id = entry.episodeId,
                            title = entry.episodeTitle ?: "",
                            season = entry.season,
                            number = entry.number,
                            ext = "mp4"
                        ) else null
                        stack.add(Route.Play(item, ep, emptyList(), 0))
                    },
                    onRestart = { entry ->
                        vm.clearResume(entry)
                        val item = MediaItem(
                            id = entry.key.substringAfter(":"),
                            name = entry.name,
                            icon = entry.icon,
                            tab = runCatching { com.wsalahe.xtreamplayer.data.Tab.valueOf(entry.tab) }
                                .getOrDefault(com.wsalahe.xtreamplayer.data.Tab.MOVIES),
                            ext = "mp4"
                        )
                        val ep = if (entry.episodeId != null) Episode(
                            id = entry.episodeId,
                            title = entry.episodeTitle ?: "",
                            season = entry.season,
                            number = entry.number,
                            ext = "mp4"
                        ) else null
                        stack.add(Route.Play(item, ep, emptyList(), 0))
                    },
                    onSearch = { stack.add(Route.Search) },
                    onPlayFile = { task ->
                        val path = task.filePath
                        if (path != null) {
                            stack.add(
                                Route.Play(
                                    MediaItem(
                                        id = task.key,
                                        name = task.name,
                                        icon = task.poster,
                                        tab = com.wsalahe.xtreamplayer.data.Tab.MOVIES,
                                        url = "file://" + path
                                    ),
                                    null,
                                    emptyList(),
                                    0
                                )
                            )
                        }
                    }
                )
            }
        }

        is Route.Series -> {
            if (server != null) {
                SeriesScreen(
                    vm = vm,
                    server = server,
                    item = route.item,
                    onBack = { stack.removeAt(stack.lastIndex) },
                    onPlay = { ep -> stack.add(Route.Play(route.item, ep, emptyList(), 0)) }
                )
            }
        }

        is Route.Play -> {
            if (server != null) {
                PlayerScreen(
                    vm = vm,
                    server = server,
                    item = route.item,
                    episode = route.episode,
                    queue = route.queue,
                    startIndex = route.index,
                    onBack = { stack.removeAt(stack.lastIndex) }
                )
            }
        }

        is Route.Search -> SearchScreen(
            vm = vm,
            onBack = { stack.removeAt(stack.lastIndex) },
            onPlay = { item, queue, index -> stack.add(Route.Play(item, null, queue, index)) },
            onOpenSeries = { item -> stack.add(Route.Series(item)) }
        )
    }
}
