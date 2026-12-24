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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.draw.shadow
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
    val items = listOf(ShellTab.LIVE, ShellTab.MOVIES, ShellTab.HOME, ShellTab.SERIES, ShellTab.DOWNLOADS)
    val labels = listOf(
        stringResource(R.string.live),
        stringResource(R.string.movies),
        stringResource(R.string.home),
        stringResource(R.string.series),
        stringResource(R.string.downloads)
    )
    // the bar is a fixed size element: a huge system font must not be allowed to clip it
    val d = LocalDensity.current
    val capped = Density(d.density, minOf(d.fontScale, 1.15f))

    CompositionLocalProvider(LocalDensity provides capped) {
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .shadow(
                        22.dp,
                        RoundedCornerShape(28.dp),
                        clip = false,
                        ambientColor = Color(0x88000000),
                        spotColor = Color(0xAA000000)
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Kasb.Card2.copy(alpha = 0.97f),
                                Kasb.Card.copy(alpha = 0.94f),
                                Kasb.Ink2.copy(alpha = 0.97f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))
                        ),
                        RoundedCornerShape(28.dp)
                    )
            ) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val slot = maxWidth / items.size
                    val index = items.indexOf(tab).coerceAtLeast(0)
                    val slide by animateDpAsState(
                        targetValue = slot * index,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "barPill"
                    )
                    // the moving capsule, with a warm glow under it
                    Box(
                        Modifier
                            .offset(x = slide)
                            .width(slot)
                            .fillMaxHeight()
                            .padding(horizontal = 5.dp, vertical = 6.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Kasb.Amber.copy(alpha = 0.22f), Kasb.Copper.copy(alpha = 0.10f))
                                    )
                                )
                                .border(1.dp, Kasb.Amber.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(Kasb.Amber.copy(alpha = 0.16f), Color.Transparent)
                                    )
                                )
                        )
                    }
                    Row(Modifier.fillMaxSize()) {
                        items.forEachIndexed { i, item ->
                            val selected = item == tab
                            val lift by animateDpAsState(
                                targetValue = if (selected) (-2).dp else 0.dp,
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                label = "barLift"
                            )
                            val tint by animateColorAsState(
                                targetValue = if (selected) Kasb.Amber else Kasb.Mut,
                                animationSpec = tween(200),
                                label = "barTint"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                        onTab(item)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                NavGlyph(item, tint, Modifier.size(21.dp).offset(y = lift))
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = labels[i],
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = Kasb.Type.micro,
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Line icons drawn for this bar: one stroke weight, round caps and joins, and a shared 21 dp box so
 * they line up optically. Nothing here is a stock Material glyph.
 */
@Composable
private fun NavGlyph(tab: ShellTab, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            ShellTab.LIVE -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(w * 0.06f, h * 0.14f),
                    size = Size(w * 0.88f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.16f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.32f, h * 0.90f), Offset(w * 0.68f, h * 0.90f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.74f), Offset(w * 0.50f, h * 0.90f), sw, StrokeCap.Round)
            }
            ShellTab.MOVIES -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(w * 0.06f, h * 0.18f),
                    size = Size(w * 0.88f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.16f),
                    style = stroke
                )
                for (fx in listOf(0.24f, 0.50f, 0.76f)) {
                    drawLine(color, Offset(w * fx, h * 0.18f), Offset(w * fx, h * 0.82f), sw * 0.75f, StrokeCap.Round)
                }
            }
            ShellTab.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.90f, h * 0.50f)
                }
                drawPath(roof, color, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.20f, h * 0.48f)
                    lineTo(w * 0.20f, h * 0.86f)
                    lineTo(w * 0.80f, h * 0.86f)
                    lineTo(w * 0.80f, h * 0.48f)
                }
                drawPath(body, color, style = stroke)
            }
            ShellTab.SERIES -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(w * 0.06f, h * 0.30f),
                    size = Size(w * 0.88f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.16f),
                    style = stroke
                )
                drawLine(color, Offset(w * 0.24f, h * 0.14f), Offset(w * 0.76f, h * 0.14f), sw, StrokeCap.Round)
            }
            ShellTab.DOWNLOADS -> {
                drawLine(color, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.62f), sw, StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.30f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.70f, h * 0.44f)
                }
                drawPath(arrow, color, style = stroke)
                val tray = Path().apply {
                    moveTo(w * 0.12f, h * 0.72f)
                    lineTo(w * 0.12f, h * 0.88f)
                    lineTo(w * 0.88f, h * 0.88f)
                    lineTo(w * 0.88f, h * 0.72f)
                }
                drawPath(tray, color, style = stroke)
            }
            else -> {
                drawCircle(color, radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
            }
        }
    }
}
