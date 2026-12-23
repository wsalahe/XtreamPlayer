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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.DownloadTask
import com.wsalahe.xtreamplayer.data.Downloads
import com.wsalahe.xtreamplayer.data.STATE_DONE
import com.wsalahe.xtreamplayer.data.STATE_FAILED
import com.wsalahe.xtreamplayer.data.STATE_PAUSED
import com.wsalahe.xtreamplayer.data.STATE_RUNNING

@Composable
fun DownloadsScreen(vm: com.wsalahe.xtreamplayer.AppVm, onPlayFile: (DownloadTask) -> Unit, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val tasks = Downloads.tasks
    val totalBytes = tasks.filter { it.state == STATE_DONE }.sumOf { it.bytes }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF15151F))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) { Text("›", style = MaterialTheme.typography.titleLarge, color = Kasb.Txt) }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.downloads), style = MaterialTheme.typography.displayLarge, fontSize = Kasb.Type.screen)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (tasks.isEmpty()) stringResource(R.string.downloads_empty_sub)
                    else "${tasks.count { it.state == STATE_DONE }} · " + humanSize(totalBytes),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.meta,
                    color = Kasb.Mut
                )
            }
        }

        if (tasks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Kasb.Vio.copy(alpha = 0.14f))
                            .border(1.dp, Kasb.Vio.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        SectionGlyph(Glyph.MOST, Kasb.Vio, Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.downloads_empty), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.downloads_empty_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = Kasb.Type.body,
                        color = Kasb.Mut
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = Kasb.Space.bottomBar),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tasks, key = { it.key }) { task ->
                    DownloadRow(
                        task = task,
                        onPlay = { onPlayFile(task) },
                        onPause = { Downloads.pause(task.key) },
                        onResume = { vm.current?.let { srv -> Downloads.start(context, srv, task.toItem(), task.toTier()) } },
                        onDelete = { Downloads.remove(context, task.key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    task: DownloadTask,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    Glass(accent = if (task.state == STATE_DONE) Kasb.Amber else Kasb.Vio, padding = PaddingValues(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 58.dp, height = 80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Kasb.Ink2)
            ) {
                if (task.poster != null) {
                    AsyncImage(
                        model = task.poster,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(task.name, style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Kasb.Vio.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(task.quality, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Vio)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        humanSize(if (task.state == STATE_DONE) task.bytes else task.totalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = Kasb.Type.micro,
                        color = Kasb.Mut
                    )
                }
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(if (task.state == STATE_DONE) 1f else task.progress)
                            .height(3.dp)
                            .background(Brush.horizontalGradient(listOf(Kasb.Vio, Kasb.Blue)))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    when (task.state) {
                        STATE_DONE -> stringResource(R.string.download_done)
                        STATE_PAUSED -> stringResource(R.string.download_paused)
                        STATE_FAILED -> task.error ?: stringResource(R.string.download_failed)
                        else -> "${(task.progress * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = Kasb.Type.micro,
                    color = when (task.state) {
                        STATE_DONE -> Kasb.Amber
                        STATE_FAILED -> Kasb.Red
                        else -> Kasb.Mut
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (task.state == STATE_DONE) Kasb.Amber.copy(alpha = 0.16f) else Kasb.Vio.copy(alpha = 0.16f))
                        .clickable { if (task.state == STATE_DONE) onPlay() else if (task.state == STATE_RUNNING) onPause() else onResume() },
                    contentAlignment = Alignment.Center
                ) {
                    when (task.state) {
                        STATE_DONE -> PlayGlyph(Modifier.size(12.dp), Kasb.Amber)
                        STATE_RUNNING -> PauseGlyph(Modifier.size(11.dp), Kasb.Vio)
                        else -> PlayGlyph(Modifier.size(12.dp), Kasb.Vio)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, color = Kasb.Mut)
                }
            }
        }
    }
}

fun humanSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> String.format("%.1f GB", gb)
        mb >= 1 -> String.format("%.0f MB", mb)
        else -> String.format("%.0f KB", kb)
    }
}

private fun DownloadTask.toItem() = com.wsalahe.xtreamplayer.data.MediaItem(
    id = key.split(":").getOrNull(1) ?: key,
    name = name,
    icon = poster,
    tab = runCatching { com.wsalahe.xtreamplayer.data.Tab.valueOf(tab) }
        .getOrDefault(com.wsalahe.xtreamplayer.data.Tab.MOVIES)
)

private fun DownloadTask.toTier() = com.wsalahe.xtreamplayer.data.QualityTier(quality, "")
