package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.ServerKind
import com.wsalahe.xtreamplayer.data.Tab

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowseScreen(
    vm: AppVm,
    tab: Tab,
    onPlay: (MediaItem, List<MediaItem>, Int) -> Unit,
    onOpenSeries: (MediaItem) -> Unit,
    onPlayEpisode: (MediaItem, com.wsalahe.xtreamplayer.data.Episode) -> Unit
) {
    var detail by remember { mutableStateOf<MediaItem?>(null) }
    LaunchedEffect(tab) { vm.selectTab(tab) }

    val openFolder = vm.openCategory
    if (openFolder == null) {
        FolderScreen(vm, tab)
        return
    }
    androidx.activity.compose.BackHandler { vm.closeFolder() }
    var showKeypad by remember { mutableStateOf(false) }
    val list = vm.visibleItems()
    val poster = tab != Tab.LIVE
    val server = vm.current

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Kasb.Card2)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp))
                    .clickable { vm.closeFolder() },
                contentAlignment = Alignment.Center
            ) {
                ChevronBack(Kasb.Txt, 9.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (vm.openCategory == "__fav") stringResource(R.string.favourites)
                    else vm.categories.firstOrNull { it.id == vm.openCategory }?.name ?: when (tab) {
                        Tab.LIVE -> stringResource(R.string.live)
                        Tab.MOVIES -> stringResource(R.string.movies)
                        Tab.SERIES -> stringResource(R.string.series)
                    },
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = Kasb.Type.screen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = (server?.name ?: "") + " · " + when {
                        vm.loading -> stringResource(R.string.loading)
                        else -> stringResource(R.string.items_count, list.size)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.meta
                )
            }
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Kasb.Card2)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp))
                    .clickable { vm.load() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Kasb.Mut, modifier = Modifier.size(18.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = vm.query,
                onValueChange = { vm.updateQuery(it) },
                placeholder = { Text(stringResource(R.string.search), style = MaterialTheme.typography.labelSmall) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Kasb.Mut, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Kasb.Amber,
                    unfocusedBorderColor = Kasb.Line,
                    focusedContainerColor = Kasb.Card2,
                    unfocusedContainerColor = Kasb.Card2,
                    focusedTextColor = Kasb.Txt,
                    unfocusedTextColor = Kasb.Txt,
                    cursorColor = Kasb.Amber
                ),
                modifier = Modifier.weight(1f)
            )
            if (tab == Tab.LIVE && server?.kind != ServerKind.M3U) {
                Spacer(Modifier.width(8.dp))
                GhostButton(text = "123", modifier = Modifier.width(64.dp)) { showKeypad = true }
            }
        }

        Spacer(Modifier.height(10.dp))

        Spacer(Modifier.height(6.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                vm.loading -> LoadingBox()
                vm.error != null -> ErrorBox(limitMessage(vm, vm.error)) { vm.load() }
                list.isEmpty() -> EmptyState(
                    title = stringResource(R.string.no_results),
                    subtitle = stringResource(R.string.empty_hint)
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = Kasb.Space.bottomBar),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(list, key = { it.id }) { item ->
                        PosterCard(
                            item = item,
                            accent = when (tab) {
                                Tab.LIVE -> Kasb.Amber
                                Tab.MOVIES -> Kasb.Blue
                                Tab.SERIES -> Kasb.Vio
                            },
                            modifier = Modifier.fillMaxWidth(),
                            showNumber = tab == Tab.LIVE,
                            isFav = vm.isFav(item),
                            onFavToggle = { vm.toggleFav(item) },
                            onClick = {
                                if (item.tab == Tab.LIVE) onPlay(item, list, list.indexOf(item))
                                else detail = item
                            }
                        )
                    }
                }
            }
        }
    }

    val opened = detail
    val currentServer = vm.current
    if (opened != null && currentServer != null) {
        DetailOverlay(
            server = currentServer,
            item = opened,
            suggestions = vm.visibleItems().filter { it.id != opened.id },
            onOpenSuggestion = { detail = it },
            onClose = { detail = null },
            onPlay = { ep ->
                detail = null
                if (ep != null) onPlayEpisode(opened, ep) else onPlay(opened, list, list.indexOf(opened))
            }
        )
    }

    if (showKeypad) {
        var digits by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showKeypad = false },
            containerColor = Kasb.Card,
            title = { Text(stringResource(R.string.channel_number), style = MaterialTheme.typography.titleMedium) },
            text = {
                Column {
                    Text(digits.ifEmpty { "—" }, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(10.dp))
                    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        keys.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { k ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Kasb.Card2)
                                            .border(1.dp, Kasb.Line, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TextButton(onClick = {
                                            when (k) {
                                                "C" -> digits = ""
                                                "OK" -> {
                                                    val n = digits.toIntOrNull()
                                                    val all = vm.visibleItems()
                                                    val idx = all.indexOfFirst { it.num == n }
                                                    if (idx >= 0) {
                                                        showKeypad = false
                                                        onPlay(all[idx], all, idx)
                                                    }
                                                }
                                                else -> if (digits.length < 5) digits += k
                                            }
                                        }) {
                                            Text(k, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.card)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeypad = false }) {
                    Text(stringResource(R.string.close), color = Kasb.Amber)
                }
            }
        )
    }
}

/** The section opens here: the folders of the line, each with how much is inside it. */
@Composable
private fun FolderScreen(vm: AppVm, tab: Tab) {
    val cats = vm.categories
    val counts = vm.categoryCounts
    val last = vm.lastCategory[tab]

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = when (tab) {
                        Tab.LIVE -> stringResource(R.string.live)
                        Tab.MOVIES -> stringResource(R.string.movies)
                        Tab.SERIES -> stringResource(R.string.series)
                    },
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = Kasb.Type.screen
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = (vm.current?.name ?: "") + " · " + String.format(java.util.Locale.US, "%d", cats.size) + " " + stringResource(R.string.folders_word),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.meta,
                    color = Kasb.Mut,
                    maxLines = 1
                )
            }
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Kasb.Card2)
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp))
                    .clickable { vm.load() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Kasb.Mut, modifier = Modifier.size(18.dp))
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                cats.isEmpty() && vm.loading -> LoadingBox()
                cats.isEmpty() && vm.error != null -> ErrorBox(limitMessage(vm, vm.error)) { vm.load() }
                cats.isEmpty() -> EmptyState(
                    title = stringResource(R.string.no_results),
                    subtitle = stringResource(R.string.empty_hint)
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = Kasb.Space.bottomBar),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FolderCard(
                            name = stringResource(R.string.favourites),
                            count = vm.favItems.size,
                            accent = Kasb.Clay,
                            marked = false,
                            onClick = { vm.openFavourites() }
                        )
                    }
                    items(cats, key = { it.id }) { cat ->
                        FolderCard(
                            name = cat.name,
                            count = counts[cat.id],
                            accent = when (tab) {
                                Tab.LIVE -> Kasb.Amber
                                Tab.MOVIES -> Kasb.Copper
                                Tab.SERIES -> Kasb.Sand
                            },
                            marked = cat.id == last,
                            onClick = { vm.openFolder(cat.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderCard(name: String, count: Int?, accent: Color, marked: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Kasb.Card2, Kasb.Card)))
            .border(
                if (marked) 1.2.dp else 1.dp,
                if (marked) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontSize = Kasb.Type.card,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            ChevronBack(Kasb.Mut, 8.dp, 1.5.dp)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (count == null) {
                Shimmer(Modifier.width(46.dp).height(12.dp), 5.dp)
            } else {
                Text(
                    text = String.format(java.util.Locale.US, "%d", count) + " " + stringResource(R.string.items_word),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.micro,
                    color = accent
                )
            }
            if (marked) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.last_opened),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.micro,
                    color = Kasb.Mut
                )
            }
        }
    }
}

fun limitMessage(vm: AppVm, raw: String?): String? {
    if (raw == null) return null
    if (raw.startsWith("connection_limit:")) {
        val parts = raw.split(":")
        val used = parts.getOrNull(1) ?: "1"
        val max = parts.getOrNull(2) ?: "1"
        return "connection_limit:$used:$max"
    }
    return raw
}
