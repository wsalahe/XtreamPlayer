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
    val name = vm.profileName.ifBlank { "Waleed" }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))

        // 1. who, when, and whether the line is up
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                    .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Color.White, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "$greeting $name",
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = 25.sp,
                    lineHeight = 30.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(clock + " · " + stringResource(R.string.app_name), style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Mut)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(Kasb.R.chip))
                    .background(if (info?.active == true) Kasb.Teal.copy(alpha = 0.14f) else Kasb.Red.copy(alpha = 0.14f))
                    .border(
                        1.dp,
                        if (info?.active == true) Kasb.Teal.copy(alpha = 0.4f) else Kasb.Red.copy(alpha = 0.4f),
                        RoundedCornerShape(Kasb.R.chip)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    if (info == null) stringResource(R.string.status_unknown) else stringResource(R.string.connected_ok),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = if (info?.active == true) Kasb.Teal else Kasb.Red
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2. the line
        Glass(accent = Kasb.Blue, onClick = onOpenServers, padding = PaddingValues(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(Kasb.R.inner))
                        .background(Kasb.Blue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    SectionGlyph(Glyph.SERVERS, Kasb.Blue, Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        server?.name ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (info?.active == true) Kasb.Teal else Kasb.Red)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (info == null) stringResource(R.string.status_unknown)
                            else "${info.activeCons}/${info.maxConnections} " + stringResource(R.string.connections),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = if (info?.limitReached == true) Kasb.Gold else Kasb.Mut
                        )
                    }
                }
                Text("‹", style = MaterialTheme.typography.titleLarge, color = Kasb.Mut)
            }
        }

        Spacer(Modifier.height(16.dp))

        // 3. hero: what he came for
        val featured = vm.history.firstOrNull()
        HeroCard(
            title = featured?.name ?: stringResource(R.string.app_name),
            subtitle = if (featured != null) stringResource(R.string.continue_watching) else
                "${vm.counts[Tab.LIVE] ?: 0} · ${vm.counts[Tab.MOVIES] ?: 0} · ${vm.counts[Tab.SERIES] ?: 0}",
            image = featured?.icon,
            accent = Kasb.Vio,
            buttonText = if (featured != null) stringResource(R.string.resume) else stringResource(R.string.live)
        ) {
            if (featured != null) onResume(featured) else onGoTab(ShellTab.LIVE)
        }

        // 4. continue watching, peeking the next card at the edge
        if (vm.history.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            SectionHeading(stringResource(R.string.continue_watching), stringResource(R.string.all)) { onGoTab(ShellTab.LIVE) }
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

        // 5. search
        Spacer(Modifier.height(24.dp))
        Glass(padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), onClick = onSearch) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionGlyph(Glyph.SEARCH, Kasb.Mut, Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.search_all), style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp)
            }
        }

        // 6. categories
        Spacer(Modifier.height(24.dp))
        SectionHeading(stringResource(R.string.categories))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(0, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.live), vm.counts[Tab.LIVE], Kasb.Teal, Glyph.LIVE) { onGoTab(ShellTab.LIVE) }
            }
            StaggeredIn(1, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.movies), vm.counts[Tab.MOVIES], Kasb.Blue, Glyph.MOVIES) { onGoTab(ShellTab.MOVIES) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(2, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.series), vm.counts[Tab.SERIES], Kasb.Vio, Glyph.SERIES) { onGoTab(ShellTab.SERIES) }
            }
            StaggeredIn(3, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.favourites), vm.favItems.size, Kasb.Gold, Glyph.FAV) {
                    vm.updateFavOnly(true)
                    onGoTab(ShellTab.LIVE)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            StaggeredIn(4, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.servers), vm.servers.size, Kasb.Red, Glyph.SERVERS) { onOpenServers() }
            }
            StaggeredIn(5, Modifier.weight(1f)) {
                CategoryTile(stringResource(R.string.settings), null, Kasb.Mut, Glyph.SETTINGS) { onGoTab(ShellTab.SETTINGS) }
            }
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
    onClick: () -> Unit
) {
    Glass(
        accent = accent,
        radius = Kasb.R.card,
        onClick = onClick,
        padding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth().height(142.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            SectionGlyph(glyph, accent, Modifier.size(21.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = count?.toString() ?: "—",
            style = MaterialTheme.typography.displayLarge,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueCard(entry: HistoryEntry, onResume: () -> Unit, onRestart: () -> Unit) {
    Glass(
        modifier = Modifier.width(288.dp),
        accent = Kasb.Vio,
        padding = PaddingValues(10.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .size(width = 72.dp, height = 100.dp)
                    .clip(RoundedCornerShape(12.dp))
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
                Text(entry.name, style = MaterialTheme.typography.labelLarge, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (entry.episodeTitle != null) {
                    Text(entry.episodeTitle, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
                            .background(Brush.horizontalGradient(listOf(Kasb.Vio, Kasb.Blue)))
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    "${(entry.progress * 100).toInt()}% · " + fmt(entry.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = Kasb.Teal
                )
            }
        }
        Spacer(Modifier.height(10.dp))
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
