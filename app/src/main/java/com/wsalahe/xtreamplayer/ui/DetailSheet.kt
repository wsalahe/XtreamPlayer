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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Episode
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Repo
import com.wsalahe.xtreamplayer.data.SeriesDetail
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.Tab
import com.wsalahe.xtreamplayer.data.VodInfo

@Composable
fun DetailOverlay(
    server: Server,
    item: MediaItem,
    onClose: () -> Unit,
    onPlay: (Episode?) -> Unit
) {
    var vod by remember(item.id) { mutableStateOf<VodInfo?>(null) }
    var series by remember(item.id) { mutableStateOf<SeriesDetail?>(null) }
    var loading by remember(item.id) { mutableStateOf(item.tab != Tab.LIVE) }
    var seasonIndex by remember(item.id) { mutableStateOf(0) }

    LaunchedEffect(item.id) {
        if (item.tab == Tab.MOVIES) {
            vod = Repo.vodInfo(server, item.id)
        } else if (item.tab == Tab.SERIES) {
            series = runCatching { Repo.seriesDetail(server, item.id) }.getOrNull()
        }
        loading = false
    }

    val title = vod?.name ?: item.name
    val plot = vod?.plot ?: item.plot
    val year = vod?.year ?: item.year
    val rating = vod?.rating ?: item.rating
    val genre = vod?.genre ?: item.genre
    val cast = vod?.cast ?: item.cast
    val director = vod?.director ?: item.director
    val duration = vod?.duration ?: item.duration
    val poster = vod?.icon ?: item.icon

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE6050507))
            .clickable(onClick = onClose)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF141320), Kasb.Ink)))
                .border(1.dp, Kasb.Line, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Kasb.Line)
            )
            Spacer(Modifier.height(14.dp))
            Row {
                Box(
                    Modifier
                        .size(width = 118.dp, height = 168.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Kasb.Card2)
                ) {
                    if (poster != null) {
                        AsyncImage(
                            model = poster,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontSize = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!year.isNullOrBlank()) MetaPill(year!!)
                        if (!duration.isNullOrBlank()) MetaPill(duration!!)
                        if (!rating.isNullOrBlank() && rating != "0") MetaPill("★ $rating", Kasb.Gold)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (!genre.isNullOrBlank()) {
                        Text(genre!!, style = MaterialTheme.typography.labelSmall, color = Kasb.Teal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (item.tab != Tab.SERIES) {
                        GradientButton(
                            text = stringResource(R.string.play),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onPlay(null) }
                        )
                    }
                }
            }
            if (!plot.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.plot), style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                Spacer(Modifier.height(4.dp))
                Text(plot!!, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
            }
            if (!cast.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.cast), style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                Text(cast!!, style = MaterialTheme.typography.bodyMedium, fontSize = 12.5.sp)
            }
            if (!director.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.director), style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                Text(director!!, style = MaterialTheme.typography.bodyMedium, fontSize = 12.5.sp)
            }

            if (item.tab == Tab.SERIES) {
                Spacer(Modifier.height(14.dp))
                val seasons = series?.seasons ?: emptyList()
                if (loading) {
                    Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
                } else if (seasons.isEmpty()) {
                    Text(stringResource(R.string.no_episodes), style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons.indices.toList()) { i ->
                            Chip("${stringResource(R.string.season)} ${seasons[i].first}", seasonIndex == i) { seasonIndex = i }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val episodes = seasons.getOrNull(seasonIndex)?.second ?: emptyList()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        episodes.forEach { ep ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Kasb.Card)
                                    .clickable { onPlay(ep) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${ep.number}. ${ep.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(stringResource(R.string.play), style = MaterialTheme.typography.labelSmall, color = Kasb.Teal)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MetaPill(text: String, color: Color = Kasb.Mut) {
    Box(
        Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0x22FFFFFF))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, color = color, fontWeight = FontWeight.Bold)
    }
}
