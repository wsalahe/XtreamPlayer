package com.wsalahe.xtreamplayer.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.HistoryEntry
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Tab
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    vm: AppVm,
    onOpenServers: () -> Unit,
    onPlay: (MediaItem, List<MediaItem>, Int) -> Unit,
    onOpenSeries: (MediaItem) -> Unit,
    onResume: (HistoryEntry) -> Unit,
    onRestart: (HistoryEntry) -> Unit,
    onSearch: () -> Unit,
    onGoTab: (ShellTab) -> Unit
) {
    val server = vm.current
    var clock by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(20000)
        }
    }
    LaunchedEffect(server?.id) {
        vm.loadCounts()
        vm.loadFeatured()
    }
    val info = server?.let { vm.statusOf(it) }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> stringResource(R.string.good_morning)
        in 12..16 -> stringResource(R.string.good_afternoon)
        in 17..21 -> stringResource(R.string.good_evening)
        else -> stringResource(R.string.good_night)
    }
    val name = vm.profileName.ifBlank { "Waleed" }
    val hero = vm.featured ?: vm.history.firstOrNull()?.let {
        MediaItem(id = it.key, name = it.name, icon = it.icon, tab = Tab.MOVIES, plot = null)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        // ---- header: avatar with presence, two-line greeting, status pill, bell
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White, fontSize = 18.sp)
                }
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(Kasb.Ink)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(if (info?.active == true) Color(0xFF34D399) else Kasb.Red)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "$greeting $name",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    color = Kasb.Mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
                    .clickable { onOpenServers() }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (info?.active == true) Color(0xFF34D399) else Kasb.Red)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.connected_now),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = Kasb.Txt,
                    maxLines = 1
                )
                Spacer(Modifier.width(3.dp))
                Text("‹", style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Mut)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                    .semantics { contentDescription = "بحث" }
                    .clickable { onSearch() },
                contentAlignment = Alignment.Center
            ) {
                SectionGlyph(Glyph.SEARCH, Kasb.Mut, Modifier.size(17.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---- server card
        Glass(accent = Kasb.Vio, onClick = onOpenServers, padding = PaddingValues(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Kasb.Vio.copy(alpha = 0.45f), Kasb.Blue.copy(alpha = 0.25f))))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    SectionGlyph(Glyph.SERVERS, Color.White, Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            server?.name ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (info?.active == true) Color(0xFF34D399) else Kasb.Red)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (info?.limitReached == true) stringResource(R.string.status_unknown) else stringResource(R.string.connected_ok),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.5.sp,
                        color = Kasb.Mut,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionGlyph(Glyph.FAV, Kasb.Teal, Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${info?.activeCons ?: 0}",
                            style = MaterialTheme.typography.displayLarge,
                            fontSize = 19.sp,
                            color = Kasb.Txt
                        )
                    }
                    Text(
                        stringResource(R.string.users_now),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = Kasb.Mut
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("‹", style = MaterialTheme.typography.titleLarge, color = Kasb.Mut)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---- hero
        if (hero != null) {
            HeroBanner(
                item = hero,
                onPlay = {
                    if (hero.tab == Tab.SERIES) onOpenSeries(hero) else onPlay(hero, emptyList(), 0)
                }
            )
        }

        // ---- continue watching
        if (vm.history.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SectionHead(stringResource(R.string.continue_watching)) { onGoTab(ShellTab.MOVIES) }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(end = 36.dp)
            ) {
                items(vm.history.take(12), key = { it.serverId + it.key }) { entry ->
                    ContinueCard(entry, onResume = { onResume(entry) }, onRestart = { onRestart(entry) })
                }
            }
        }

        // ---- categories
        Spacer(Modifier.height(24.dp))
        SectionHead(stringResource(R.string.categories)) { onSearch() }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(0, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.live), vm.counts[Tab.LIVE], stringResource(R.string.cap_live),
                    Kasb.Teal, Glyph.LIVE
                ) { onGoTab(ShellTab.LIVE) }
            }
            StaggeredIn(1, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.movies), vm.counts[Tab.MOVIES], stringResource(R.string.cap_movies),
                    Kasb.Blue, Glyph.MOVIES
                ) { onGoTab(ShellTab.MOVIES) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(2, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.series), vm.counts[Tab.SERIES], stringResource(R.string.cap_series),
                    Kasb.Vio, Glyph.SERIES
                ) { onGoTab(ShellTab.SERIES) }
            }
            StaggeredIn(3, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.favourites), vm.favItems.size, stringResource(R.string.cap_fav),
                    Kasb.Gold, Glyph.FAV
                ) {
                    vm.updateFavOnly(true)
                    onGoTab(ShellTab.LIVE)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(4, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.downloads),
                    com.wsalahe.xtreamplayer.data.Downloads.tasks.count { it.state == com.wsalahe.xtreamplayer.data.STATE_DONE },
                    stringResource(R.string.downloads_empty_sub),
                    Kasb.Teal, Glyph.MOST
                ) { onGoTab(ShellTab.DOWNLOADS) }
            }
            StaggeredIn(5, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.settings), null, stringResource(R.string.cap_settings),
                    Kasb.Mut, Glyph.SETTINGS
                ) { onGoTab(ShellTab.SETTINGS) }
            }
        }
        Spacer(Modifier.height(Kasb.Space.bottomBar))
    }
}

@Composable
private fun SectionHead(title: String, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clickable { onSeeAll() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Mut)
            Spacer(Modifier.width(3.dp))
            Text("‹", style = MaterialTheme.typography.labelSmall, fontSize = 13.sp, color = Kasb.Mut)
        }
    }
}

@Composable
private fun HeroBanner(item: MediaItem, onPlay: () -> Unit) {
    var shown by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        delay(90)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(480), label = "heroA")
    val rise by animateDpAsState(if (shown) 0.dp else 16.dp, tween(480), label = "heroR")
    Box(
        Modifier
            .fillMaxWidth()
            .height(210.dp)
            .padding(top = rise)
            .graphicsLayer { this.alpha = alpha }
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(Kasb.R.card),
                clip = false,
                ambientColor = Kasb.Vio.copy(alpha = 0.35f),
                spotColor = Kasb.Vio.copy(alpha = 0.4f)
            )
            .clip(RoundedCornerShape(Kasb.R.card))
    ) {
        if (item.icon != null) {
            AsyncImage(
                model = item.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1C1B2C), Color(0xFF0A0A12)))))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Kasb.Ink.copy(alpha = 0.92f), Kasb.Ink.copy(alpha = 0.35f), Color.Transparent)))
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Kasb.Ink.copy(alpha = 0.85f))))
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                stringResource(R.string.tag_new),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.5.sp,
                color = Kasb.Teal
            )
            Spacer(Modifier.height(4.dp))
            Text(
                item.name,
                style = MaterialTheme.typography.displayLarge,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val synopsis = item.plot ?: item.genre
            if (!synopsis.isNullOrBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    synopsis,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = Kasb.Txt.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayGlyph(Modifier.size(11.dp), Color.White)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.watch_now), style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, color = Color.White)
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(if (i == 0) 7.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == 0) Color.White else Color.White.copy(alpha = 0.35f))
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    name: String,
    count: Int?,
    caption: String,
    accent: Color,
    glyph: Glyph,
    onClick: () -> Unit
) {
    Glass(
        accent = accent,
        radius = Kasb.R.card,
        onClick = onClick,
        padding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth().height(140.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                SectionGlyph(glyph, accent, Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            Text("‹", style = MaterialTheme.typography.titleLarge, color = Kasb.Mut.copy(alpha = 0.7f), fontSize = 18.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = count?.toString() ?: "—",
            style = MaterialTheme.typography.displayLarge,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(name, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(caption, style = MaterialTheme.typography.labelSmall, fontSize = 10.5.sp, color = Kasb.Mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueCard(entry: HistoryEntry, onResume: () -> Unit, onRestart: () -> Unit) {
    val remaining = ((entry.durationMs - entry.positionMs) / 60000L).coerceAtLeast(0).toInt()
    Box(
        Modifier
            .width(300.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(Kasb.R.card))
            .background(Color(0xFF101018))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(Kasb.R.card))
            .clickable(onClick = onResume)
    ) {
        if (entry.icon != null) {
            AsyncImage(
                model = entry.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Kasb.Ink.copy(alpha = 0.95f), Kasb.Ink.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable(onClick = onResume),
            contentAlignment = Alignment.Center
        ) {
            PlayGlyph(Modifier.size(11.dp), Color.White)
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .width(190.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                entry.name,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (entry.episodeTitle != null) {
                Text(
                    entry.episodeTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    color = Kasb.Mut,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(Kasb.Vio, Kasb.Blue)))
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.remaining_min, remaining),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.5.sp,
                color = Kasb.Mut
            )
        }
    }
}

private fun fmt(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun expiryText(expSeconds: Long): String {
    if (expSeconds <= 0) return "—"
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return fmt.format(Date(expSeconds * 1000L))
}
