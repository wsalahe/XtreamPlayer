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
        // the line's own numbers (status, connections, expiry) change while the app is open
        while (true) {
            server?.let { vm.refreshStatus(it) }
            delay(60000)
        }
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
                    Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White, fontSize = Kasb.Type.section)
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
                    greeting,
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = Kasb.Type.screen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = Kasb.Type.card,
                    color = Kasb.Amber,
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
                    fontSize = Kasb.Type.micro,
                    color = Kasb.Txt,
                    maxLines = 1
                )
                Spacer(Modifier.width(3.dp))
                Text("‹", style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut)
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
                            fontSize = Kasb.Type.card,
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
                        fontSize = Kasb.Type.micro,
                        color = Kasb.Mut,
                        maxLines = 1
                    )
                    val days = info?.daysLeft ?: 0
                    if (info != null && days > 0) {
                        Text(
                            stringResource(R.string.days_left, days),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = Kasb.Type.micro,
                            color = Kasb.Mut.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }
                val maxCons = info?.maxConnections ?: 0
                val usedCons = info?.activeCons ?: 0
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = when {
                            usedCons > 0 && maxCons > 0 -> "$usedCons / $maxCons"
                            maxCons > 0 -> "$maxCons"
                            else -> "—"
                        },
                        style = MaterialTheme.typography.displayLarge,
                        fontSize = Kasb.Type.section,
                        color = if (usedCons > 0) Kasb.Amber else Kasb.Txt
                    )
                    Text(
                        text = if (usedCons > 0) stringResource(R.string.conn_in_use) else stringResource(R.string.conn_max),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = Kasb.Type.micro,
                        color = Kasb.Mut,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("‹", style = MaterialTheme.typography.titleLarge, color = Kasb.Mut)
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---- hero
        if (hero != null) {
            HeroCard(
                title = hero.name,
                subtitle = hero.plot ?: hero.genre,
                image = hero.icon,
                accent = Kasb.Amber,
                buttonText = stringResource(R.string.watch_now),
                meta = listOfNotNull(
                    hero.year,
                    hero.rating?.takeIf { it != "0" }?.let { "★ $it" },
                    hero.duration,
                    hero.genre
                ).take(3),
                chip = stringResource(R.string.tag_new),
                secondaryText = stringResource(R.string.favourites),
                onSecondary = { vm.toggleFav(hero) },
                onClick = {
                    if (hero.tab == Tab.SERIES) onOpenSeries(hero) else onPlay(hero, emptyList(), 0)
                }
            )
        } else {
            HeroCard(
                title = stringResource(R.string.app_name),
                subtitle = stringResource(R.string.app_tagline),
                image = null,
                accent = Kasb.Amber,
                buttonText = stringResource(R.string.live),
                meta = listOfNotNull(
                    vm.counts[Tab.LIVE]?.let { "$it " + stringResource(R.string.live) },
                    vm.counts[Tab.MOVIES]?.let { "$it " + stringResource(R.string.movies) }
                ),
                chip = stringResource(R.string.tag_new),
                onClick = { onGoTab(ShellTab.LIVE) }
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
                    Kasb.Amber, Glyph.LIVE
                ) { onGoTab(ShellTab.LIVE) }
            }
            StaggeredIn(1, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.movies), vm.counts[Tab.MOVIES], stringResource(R.string.cap_movies),
                    Kasb.Copper, Glyph.MOVIES
                ) { onGoTab(ShellTab.MOVIES) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(2, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.series), vm.counts[Tab.SERIES], stringResource(R.string.cap_series),
                    Kasb.Sand, Glyph.SERIES
                ) { onGoTab(ShellTab.SERIES) }
            }
            StaggeredIn(3, Modifier.weight(1f)) {
                CategoryTile(
                    stringResource(R.string.favourites), vm.favItems.size, stringResource(R.string.cap_fav),
                    Kasb.Ivory, Glyph.FAV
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
                    Kasb.Amber, Glyph.MOST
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
        Text(title, style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clickable { onSeeAll() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.see_all), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut)
            Spacer(Modifier.width(3.dp))
            Text("‹", style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.body, color = Kasb.Mut)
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
        modifier = Modifier.fillMaxWidth().height(162.dp)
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
            Text("‹", style = MaterialTheme.typography.titleLarge, color = Kasb.Mut.copy(alpha = 0.7f), fontSize = Kasb.Type.section)
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = count?.toString() ?: "—",
            style = MaterialTheme.typography.displayLarge,
            fontSize = Kasb.Type.screen,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(name, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(caption, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueCard(entry: HistoryEntry, onResume: () -> Unit, onRestart: () -> Unit) {
    val remaining = ((entry.durationMs - entry.positionMs) / 60000L).coerceAtLeast(0).toInt()
    Column(
        Modifier
            .width(268.dp)
            .clickable(onClick = onResume)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(Kasb.R.card))
                .background(Color(0xFF131318))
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
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
            )
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PlayGlyph(Modifier.size(13.dp), Color.White)
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .fillMaxWidth(0.9f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(Kasb.Copper, Kasb.Amber)))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(entry.name, style = MaterialTheme.typography.titleMedium, fontSize = Kasb.Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(
            buildString {
                entry.episodeTitle?.let { append(it).append(" · ") }
                append(stringResource(R.string.remaining_min, remaining))
            },
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.micro,
            color = Kasb.Mut,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
