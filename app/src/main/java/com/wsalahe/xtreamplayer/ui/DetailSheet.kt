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
import androidx.compose.ui.text.style.TextAlign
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

/**
 * Detail sheet: backdrop art with the title over it, glass metadata, one gradient action,
 * then the content he came for (plot, cast, seasons and episodes).
 */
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
            .background(Color(0xF2050507))
            .clickable(onClick = onClose)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF14121F), Kasb.Ink)))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)),
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
        ) {
            // backdrop
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                if (poster != null) {
                    AsyncImage(
                        model = poster,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1B1B2A), Kasb.Ink))))
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Kasb.Ink.copy(alpha = 0.35f), Color(0xFF14121F))
                            )
                        )
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", style = MaterialTheme.typography.labelLarge, fontSize = 14.sp, color = Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.displayLarge,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (!rating.isNullOrBlank() && rating != "0") MetaPill("★ $rating", Kasb.Gold)
                        if (!year.isNullOrBlank()) MetaPill(year!!)
                        if (!duration.isNullOrBlank()) MetaPill(duration!!)
                    }
                }
            }

            Column(Modifier.padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(6.dp))
                if (!genre.isNullOrBlank()) {
                    Text(genre!!, style = MaterialTheme.typography.labelSmall, fontSize = 12.5.sp, color = Kasb.Teal, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                }

                // actions
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (item.tab != Tab.SERIES) {
                        Box(
                            Modifier
                                .weight(1.6f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                                .clickable { onPlay(null) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlayGlyph(Modifier.size(13.dp), Color.White)
                                Spacer(Modifier.width(9.dp))
                                Text(stringResource(R.string.play), style = MaterialTheme.typography.labelLarge, fontSize = 15.sp, color = Color.White)
                            }
                        }
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A1A26))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.close), style = MaterialTheme.typography.labelLarge, fontSize = 13.5.sp, color = Kasb.Txt)
                    }
                }

                if (!plot.isNullOrBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.plot), style = MaterialTheme.typography.titleLarge, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(plot!!, style = MaterialTheme.typography.bodyMedium, fontSize = 14.sp, lineHeight = 22.sp)
                }

                if (!cast.isNullOrBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.cast), style = MaterialTheme.typography.titleLarge, fontSize = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(end = 36.dp)
                    ) {
                        items(cast!!.split(",", "،").map { it.trim() }.filter { it.isNotEmpty() }.take(14)) { person ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp)) {
                                Box(
                                    Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Kasb.Vio.copy(alpha = 0.55f), Kasb.Blue.copy(alpha = 0.35f))))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        person.take(1),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontSize = 20.sp,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    person,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    color = Kasb.Txt,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (!director.isNullOrBlank()) {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.director), style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Mut)
                        Spacer(Modifier.width(8.dp))
                        Text(director!!, style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (item.tab == Tab.SERIES) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.episodes), style = MaterialTheme.typography.titleLarge, fontSize = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    val seasons = series?.seasons ?: emptyList()
                    if (loading) {
                        Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
                    } else if (seasons.isEmpty()) {
                        Text(stringResource(R.string.no_episodes), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(end = 36.dp)
                        ) {
                            items(seasons.indices.toList()) { i ->
                                Chip("${stringResource(R.string.season)} ${seasons[i].first}", seasonIndex == i) { seasonIndex = i }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val episodes = seasons.getOrNull(seasonIndex)?.second ?: emptyList()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            episodes.forEach { ep ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF15151F))
                                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                                        .clickable { onPlay(ep) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${ep.number}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.sp,
                                        color = Kasb.Vio,
                                        modifier = Modifier.width(26.dp)
                                    )
                                    Text(
                                        ep.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PlayGlyph(Modifier.size(12.dp), Kasb.Teal)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun MetaPill(text: String, color: Color = Kasb.Txt) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontSize = 11.5.sp, color = color, fontWeight = FontWeight.Bold)
    }
}
