package com.wsalahe.xtreamplayer.ui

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
import androidx.compose.ui.res.stringResource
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
    LaunchedEffect(server?.id) { vm.loadCounts() }
    val info = server?.let { vm.statusOf(it) }
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> stringResource(R.string.good_morning)
        in 12..16 -> stringResource(R.string.good_afternoon)
        in 17..21 -> stringResource(R.string.good_evening)
        else -> stringResource(R.string.good_night)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        // 1. header card: who you are, what time it is, whether the line is up
        KasbCard(accent = Kasb.Vio, contentPadding = PaddingValues(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Kasb.Accent)
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        (vm.profileName.ifBlank { "W" }).take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelSmall, color = Kasb.Teal, fontSize = 11.sp)
                    Text(
                        "$greeting ${vm.profileName.ifBlank { "Waleed" }}",
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 20.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(clock, style = MaterialTheme.typography.labelSmall)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (info?.active == true) Kasb.Teal.copy(alpha = 0.14f) else Kasb.Red.copy(alpha = 0.14f))
                        .border(
                            1.dp,
                            if (info?.active == true) Kasb.Teal.copy(alpha = 0.35f) else Kasb.Red.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (info == null) stringResource(R.string.status_unknown) else stringResource(R.string.connected_ok),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = if (info?.active == true) Kasb.Teal else Kasb.Red
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 2. server card: the line, its connections, and the way to another one
        KasbCard(accent = Kasb.Blue) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionGlyph(Glyph.SERVERS, Kasb.Blue, Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(server?.name ?: "—", style = MaterialTheme.typography.titleMedium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (info?.active == true) Kasb.Teal else Kasb.Red)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (info == null) stringResource(R.string.status_unknown)
                            else stringResource(R.string.connected_ok) + " · " + info.activeCons + "/" + info.maxConnections,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = if (info?.limitReached == true) Kasb.Gold else Kasb.Teal
                        )
                    }
                }
                GhostButton(
                    text = stringResource(R.string.switch_server),
                    modifier = Modifier.height(34.dp),
                    onClick = onOpenServers
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF101017))
                    .border(1.dp, Kasb.Line, RoundedCornerShape(12.dp))
                    .clickable { onOpenServers() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.saved_servers) + " · " + vm.servers.size,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 12.sp,
                    color = Kasb.Txt
                )
                Spacer(Modifier.weight(1f))
                Text("‹", style = MaterialTheme.typography.titleMedium, color = Kasb.Mut)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 3. search
        KasbCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp), onClick = onSearch) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionGlyph(Glyph.SEARCH, Kasb.Mut, Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.search_all), style = MaterialTheme.typography.bodyMedium)
            }
        }

        // 4. continue watching
        if (vm.history.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(R.string.continue_watching), vm.history.size.toString())
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(vm.history.take(12), key = { it.serverId + it.key }) { entry ->
                    WideContinueCard(entry, onResume = { onResume(entry) }, onRestart = { onRestart(entry) })
                }
            }
        }

        // 5. categories
        Spacer(Modifier.height(20.dp))
        SectionTitle(stringResource(R.string.categories), "")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(
                name = stringResource(R.string.live),
                count = vm.counts[Tab.LIVE],
                accent = Kasb.Teal,
                glyph = Glyph.LIVE,
                modifier = Modifier.weight(1f)
            ) { onGoTab(ShellTab.LIVE) }
            CategoryTile(
                name = stringResource(R.string.movies),
                count = vm.counts[Tab.MOVIES],
                accent = Kasb.Blue,
                glyph = Glyph.MOVIES,
                modifier = Modifier.weight(1f)
            ) { onGoTab(ShellTab.MOVIES) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(
                name = stringResource(R.string.series),
                count = vm.counts[Tab.SERIES],
                accent = Kasb.Vio,
                glyph = Glyph.SERIES,
                modifier = Modifier.weight(1f)
            ) { onGoTab(ShellTab.SERIES) }
            CategoryTile(
                name = stringResource(R.string.favourites),
                count = vm.favItems.size,
                accent = Kasb.Gold,
                glyph = Glyph.FAV,
                modifier = Modifier.weight(1f)
            ) {
                vm.updateFavOnly(true)
                onGoTab(ShellTab.LIVE)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(
                name = stringResource(R.string.servers),
                count = vm.servers.size,
                accent = Kasb.Red,
                glyph = Glyph.SERVERS,
                modifier = Modifier.weight(1f)
            ) { onOpenServers() }
            CategoryTile(
                name = stringResource(R.string.settings),
                count = null,
                accent = Kasb.Mut,
                glyph = Glyph.SETTINGS,
                modifier = Modifier.weight(1f)
            ) { onGoTab(ShellTab.SETTINGS) }
        }
        Spacer(Modifier.height(Kasb.Space.bottomBar))
    }
}

@Composable
fun SectionTitle(title: String, count: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 3.dp, height = 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Kasb.Teal)
        )
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (count.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            CountChip(count, Kasb.Teal)
        }
    }
}

@Composable
private fun CategoryTile(
    name: String,
    count: Int?,
    accent: Color,
    glyph: Glyph,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    KasbCard(modifier = modifier.height(134.dp), accent = accent, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.26f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            SectionGlyph(glyph, accent, Modifier.size(20.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(name, style = MaterialTheme.typography.titleMedium, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        CountChip(count?.toString() ?: "—", accent)
    }
}

@Composable
private fun WideContinueCard(entry: HistoryEntry, onResume: () -> Unit, onRestart: () -> Unit) {
    KasbCard(
        modifier = Modifier.width(304.dp),
        accent = Kasb.Teal,
        contentPadding = PaddingValues(10.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(width = 66.dp, height = 96.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Kasb.Ink2)
            ) {
                if (entry.icon != null) {
                    AsyncImage(
                        model = entry.icon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (entry.episodeTitle != null) {
                    Text(entry.episodeTitle, style = MaterialTheme.typography.labelSmall, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = fmt(entry.positionMs) + " / " + fmt(entry.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(entry.progress.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(Kasb.Teal)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("${(entry.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Kasb.Teal)
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GhostButton(text = stringResource(R.string.resume), modifier = Modifier.weight(1f).height(34.dp), onClick = onResume)
            GhostButton(text = stringResource(R.string.restart), modifier = Modifier.weight(1f).height(34.dp), onClick = onRestart)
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
