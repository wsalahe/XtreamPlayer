package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.HistoryEntry
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.ServerKind
import com.wsalahe.xtreamplayer.data.Tab
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    vm: AppVm,
    onOpenServers: () -> Unit,
    onPlay: (MediaItem, List<MediaItem>, Int) -> Unit,
    onOpenSeries: (MediaItem) -> Unit,
    onResume: (HistoryEntry) -> Unit,
    onSearch: () -> Unit
) {
    val server = vm.current
    var clock by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(20000)
        }
    }
    val info = server?.let { vm.statusOf(it) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.greeting) + " " + (vm.profileName.ifBlank { "Waleed" }),
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = 22.sp
                )
                Text(clock, style = MaterialTheme.typography.bodyMedium)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Kasb.AccentSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = vm.history.firstOrNull()?.let { "${(it.positionMs / 60000)} ${stringResource(R.string.minutes_short)}" } ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = Kasb.Teal
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // status card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF15132B), Color(0xFF0C0C11))))
                .border(1.dp, Kasb.Line, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Kasb.Accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text((vm.profileName.ifBlank { "W" }).take(1).uppercase(), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = info?.username?.ifEmpty { server?.username ?: "" } ?: (server?.name ?: ""),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (info == null) stringResource(R.string.status_unknown)
                        else stringResource(R.string.connected_ok) + " · " + info.activeCons + "/" + info.maxConnections,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (info?.limitReached == true) Kasb.Gold else Kasb.Teal
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (info?.active == true) Color(0x225EEAD4) else Color(0x22F87171))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (info?.active == true) stringResource(R.string.active) else stringResource(R.string.status_unknown),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (info?.active == true) Kasb.Teal else Kasb.Red
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(server?.name ?: "—", style = MaterialTheme.typography.labelLarge, fontSize = 13.sp)
                    Text(
                        text = if (info != null && info.expDate > 0) {
                            stringResource(R.string.days_left_fmt, info.daysLeft) + " · " + expiryText(info.expDate)
                        } else stringResource(R.string.status_unknown),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                GhostButton(text = stringResource(R.string.switch_server), modifier = Modifier.height(38.dp), onClick = onOpenServers)
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Kasb.Card)
                .border(1.dp, Kasb.Line, RoundedCornerShape(14.dp))
                .clickable { onSearch() }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Kasb.Mut, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.search_all), style = MaterialTheme.typography.bodyMedium)
        }

        if (vm.favItems.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            SectionTitle(stringResource(R.string.favourites), "${vm.favItems.size}")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vm.favItems, key = { it.tab.name + it.id }) { item ->
                    Box(Modifier.width(112.dp)) {
                        MediaCard(
                            item = item,
                            poster = item.tab != Tab.LIVE,
                            isFav = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (item.tab == Tab.SERIES) onOpenSeries(item)
                                else onPlay(item, vm.favItems.filter { f -> f.tab == item.tab }, 0)
                            },
                            onFavToggle = { vm.toggleFav(item) }
                        )
                    }
                }
            }
        }

        if (vm.history.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            SectionTitle(stringResource(R.string.continue_watching), "${vm.history.size}")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(vm.history.take(12), key = { it.serverId + it.key }) { entry ->
                    ContinueCard(entry) { onResume(entry) }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle(stringResource(R.string.categories), "")
        Spacer(Modifier.height(8.dp))
        val liveCount = vm.counts[Tab.LIVE]
        val movieCount = vm.counts[Tab.MOVIES]
        val seriesCount = vm.counts[Tab.SERIES]
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(stringResource(R.string.live), liveCount, Kasb.Teal, Modifier.weight(1f))
            CategoryTile(stringResource(R.string.movies), movieCount, Kasb.Blue, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(stringResource(R.string.series), seriesCount, Kasb.Vio, Modifier.weight(1f))
            CategoryTile(stringResource(R.string.favourites), vm.favItems.size, Kasb.Gold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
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
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Kasb.AccentSoft)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(count, style = MaterialTheme.typography.labelSmall, color = Kasb.Teal, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun CategoryTile(name: String, count: Int?, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Kasb.Card)
            .border(1.dp, Kasb.Line, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.18f))
        )
        Spacer(Modifier.height(8.dp))
        Text(name, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
        Text(
            text = if (count != null) count.toString() else "—",
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun ContinueCard(entry: HistoryEntry, onClick: () -> Unit) {
    Column(Modifier.width(150.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Kasb.Card)
                .clickable { onClick() }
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
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color(0x55FFFFFF))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .background(Kasb.Teal)
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("${(entry.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Kasb.Teal, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(entry.name, style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = if (entry.episodeTitle != null) entry.episodeTitle else stringResource(R.string.resume),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun expiryText(expSeconds: Long): String {
    if (expSeconds <= 0) return "—"
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return fmt.format(Date(expSeconds * 1000L))
}
