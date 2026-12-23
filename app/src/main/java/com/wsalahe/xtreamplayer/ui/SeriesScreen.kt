package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Episode
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Repo
import com.wsalahe.xtreamplayer.data.SeriesDetail
import com.wsalahe.xtreamplayer.data.Server
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SeriesScreen(
    vm: AppVm,
    server: Server,
    item: MediaItem,
    onBack: () -> Unit,
    onPlay: (Episode) -> Unit
) {
    var detail by remember { mutableStateOf<SeriesDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var seasonIndex by remember { mutableStateOf(0) }

    LaunchedEffect(item.id) {
        loading = true
        error = null
        try {
            detail = withContext(Dispatchers.IO) { Repo.seriesDetail(server, item.id) }
        } catch (e: Exception) {
            error = e.message
        }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(Kasb.Ink)) {
        TopBar(title = item.name, onBack = onBack)
        when {
            loading -> LoadingBox()
            error != null -> ErrorBox(error) { }
            else -> {
                val seasons = detail?.seasons ?: emptyList()
                if (seasons.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_episodes), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Box(
                            Modifier
                                .size(width = 96.dp, height = 132.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Kasb.Card2)
                        ) {
                            if (item.icon != null) {
                                AsyncImage(model = item.icon, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            if (item.plot != null) {
                                Text(item.plot, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(seasons.indices.toList()) { i ->
                            Chip(
                                "${stringResource(R.string.season)} ${seasons[i].first}",
                                seasonIndex == i
                            ) { seasonIndex = i }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val episodes = seasons.getOrNull(seasonIndex)?.second ?: emptyList()
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(episodes, key = { it.id }) { ep ->
                            EpisodeRow(ep) { onPlay(ep) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(ep: Episode, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Kasb.Card)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Kasb.AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Kasb.Amber, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("${ep.number}. ${ep.title}", style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GhostButton(text = stringResource(R.string.play), modifier = Modifier.width(84.dp), onClick = onClick)
    }
}
