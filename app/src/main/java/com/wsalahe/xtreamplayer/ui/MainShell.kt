package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.HistoryEntry
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Tab

enum class ShellTab { LIVE, MOVIES, HOME, SERIES, SETTINGS, DOWNLOADS }

@Composable
fun MainShell(
    vm: AppVm,
    tab: ShellTab,
    onTab: (ShellTab) -> Unit,
    onOpenServers: () -> Unit,
    onAddServer: () -> Unit,
    onPlay: (MediaItem, List<MediaItem>, Int) -> Unit,
    onOpenSeries: (MediaItem) -> Unit,
    onPlayEpisode: (MediaItem, com.wsalahe.xtreamplayer.data.Episode) -> Unit,
    onResume: (HistoryEntry) -> Unit,
    onRestart: (HistoryEntry) -> Unit,
    onSearch: () -> Unit,
    onPlayFile: (com.wsalahe.xtreamplayer.data.DownloadTask) -> Unit
) {
    Aurora(accent = when (tab) {
        ShellTab.LIVE -> Kasb.Amber
        ShellTab.MOVIES -> Kasb.Blue
        ShellTab.SERIES -> Kasb.Vio
        ShellTab.SETTINGS -> Kasb.Mut
        ShellTab.DOWNLOADS -> Kasb.Amber
        ShellTab.HOME -> Kasb.Vio
    }) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            androidx.compose.animation.Crossfade(targetState = tab, label = "tab") { current ->
            when (current) {
                ShellTab.HOME -> HomeScreen(
                    vm = vm,
                    onOpenServers = onOpenServers,
                    onPlay = onPlay,
                    onOpenSeries = onOpenSeries,
                    onResume = onResume,
                    onRestart = onRestart,
                    onSearch = onSearch,
                    onGoTab = onTab
                )
                ShellTab.LIVE -> BrowseScreen(vm, Tab.LIVE, onPlay, onOpenSeries, onPlayEpisode)
                ShellTab.MOVIES -> BrowseScreen(vm, Tab.MOVIES, onPlay, onOpenSeries, onPlayEpisode)
                ShellTab.SERIES -> BrowseScreen(vm, Tab.SERIES, onPlay, onOpenSeries, onPlayEpisode)
                ShellTab.SETTINGS -> SettingsContent(vm, onOpenServers, onAddServer)
                ShellTab.DOWNLOADS -> DownloadsScreen(vm, onPlayFile)
            }
            }
        }
        if (!vm.detailOpen) BottomBar(tab, onTab)
    }
    }
}

@Composable
private fun BottomBar(tab: ShellTab, onTab: (ShellTab) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(Kasb.Card2, Kasb.Ink2)))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.02f))),
                RoundedCornerShape(26.dp)
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BarItem(ShellTab.LIVE, stringResource(R.string.live), tab, onTab, Modifier.weight(1f))
        BarItem(ShellTab.MOVIES, stringResource(R.string.movies), tab, onTab, Modifier.weight(1f))
        HomeBarButton(tab == ShellTab.HOME, Modifier.weight(1f)) { onTab(ShellTab.HOME) }
        BarItem(ShellTab.SERIES, stringResource(R.string.series), tab, onTab, Modifier.weight(1f))
        BarItem(ShellTab.DOWNLOADS, stringResource(R.string.downloads), tab, onTab, Modifier.weight(1f))
    }
    }
}

@Composable
private fun HomeBarButton(selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(54.dp)
                .offset(y = (-18).dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (selected) Kasb.Amber else Kasb.Copper,
                            if (selected) Kasb.Copper else Kasb.Amber
                        )
                    )
                )
                .border(3.dp, Kasb.Ink, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            BarGlyph(ShellTab.HOME, if (selected) Kasb.Ink else Color.White, Modifier.size(24.dp))
        }
        Text(
            text = stringResource(R.string.home),
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.micro,
            color = if (selected) Kasb.Amber else Kasb.Mut,
            modifier = Modifier.offset(y = (-14).dp)
        )
    }
}

@Composable
private fun BarItem(
    item: ShellTab,
    label: String,
    current: ShellTab,
    onTab: (ShellTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = item == current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) { onTab(item) }
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // the pill holds the glyph only: side by side with the label it clipped the Arabic word
        Box(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (selected) Modifier.background(Brush.linearGradient(listOf(Kasb.Copper, Kasb.Amber)))
                    else Modifier
                )
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            BarGlyph(
                item,
                if (selected) Kasb.Ink else if (focused) Kasb.Txt else Kasb.Mut,
                Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.micro,
            color = if (selected) Kasb.Amber else Kasb.Mut,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )

    }
}

@Composable
private fun BarGlyph(tab: ShellTab, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        when (tab) {
            ShellTab.LIVE -> {
                drawRoundRect(color, Offset(w * 0.08f, h * 0.16f), Size(w * 0.84f, h * 0.56f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
                drawRect(Kasb.Ink2, Offset(w * 0.18f, h * 0.26f), Size(w * 0.64f, h * 0.36f))
                drawRect(color, Offset(w * 0.38f, h * 0.78f), Size(w * 0.24f, h * 0.1f))
                drawRect(color, Offset(w * 0.26f, h * 0.88f), Size(w * 0.48f, h * 0.08f))
            }
            ShellTab.MOVIES -> {
                val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.11f)
                drawRoundRect(
                    color,
                    Offset(w * 0.04f, h * 0.16f),
                    Size(w * 0.92f, h * 0.68f),
                    androidx.compose.ui.geometry.CornerRadius(w * 0.14f),
                    style = stroke
                )
                drawRect(color, Offset(w * 0.24f, h * 0.30f), Size(w * 0.10f, h * 0.10f))
                drawRect(color, Offset(w * 0.24f, h * 0.60f), Size(w * 0.10f, h * 0.10f))
                drawRect(color, Offset(w * 0.66f, h * 0.30f), Size(w * 0.10f, h * 0.10f))
                drawRect(color, Offset(w * 0.66f, h * 0.60f), Size(w * 0.10f, h * 0.10f))
            }
            ShellTab.HOME -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.1f)
                    lineTo(w * 0.94f, h * 0.48f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.82f, h * 0.9f)
                    lineTo(w * 0.18f, h * 0.9f)
                    lineTo(w * 0.18f, h * 0.48f)
                    lineTo(w * 0.06f, h * 0.48f)
                    close()
                }
                drawPath(path, color)
            }
            ShellTab.SERIES -> {
                for (i in 0..2) {
                    val y = h * (0.14f + i * 0.26f)
                    drawRoundRect(color, Offset(w * 0.1f, y), Size(w * 0.8f, h * 0.16f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
                }
            }
            ShellTab.SETTINGS -> {
                drawCircle(color, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f))
                drawCircle(Kasb.Ink2, radius = w * 0.15f, center = Offset(w * 0.5f, h * 0.5f))
            }
            ShellTab.DOWNLOADS -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    lineTo(w * 0.5f, h * 0.62f)
                    moveTo(w * 0.30f, h * 0.44f)
                    lineTo(w * 0.5f, h * 0.66f)
                    lineTo(w * 0.70f, h * 0.44f)
                }
                drawPath(p, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.11f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawLine(color, Offset(w * 0.24f, h * 0.84f), Offset(w * 0.76f, h * 0.84f), w * 0.11f, androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}
