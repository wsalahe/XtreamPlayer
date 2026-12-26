package com.wsalahe.xtreamplayer.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.wsalahe.xtreamplayer.AppVm
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Episode
import com.wsalahe.xtreamplayer.data.HistoryEntry
import com.wsalahe.xtreamplayer.data.Downloads
import com.wsalahe.xtreamplayer.data.MediaItem
import com.wsalahe.xtreamplayer.data.Repo
import com.wsalahe.xtreamplayer.data.Server
import com.wsalahe.xtreamplayer.data.Tab
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.delay

private fun fmtTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
fun PlayerScreen(
    vm: AppVm,
    server: Server,
    item: MediaItem,
    episode: Episode?,
    queue: List<MediaItem>,
    startIndex: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var index by remember { mutableStateOf(if (queue.isEmpty()) -1 else startIndex.coerceIn(0, queue.lastIndex)) }
    var current by remember { mutableStateOf(item) }
    var currentEp by remember { mutableStateOf(episode) }
    /* a finished download plays from the phone, no network at all */
    var url by remember {
        mutableStateOf(Downloads.doneUri(item, episode) ?: Repo.streamUrl(server, item, episode, vm.liveFormat))
    }
    var triedTs by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableStateOf(0) }
    var fullscreen by remember { mutableStateOf(false) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var tracks by remember { mutableStateOf<Tracks?>(null) }
    var dialog by remember { mutableStateOf(0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        com.wsalahe.xtreamplayer.data.Playback.active = true
        onDispose { com.wsalahe.xtreamplayer.data.Playback.active = false }
    }

    val isLive = current.tab == Tab.LIVE && currentEp == null
    val exo = remember { ExoPlayer.Builder(context).build().apply { playWhenReady = true } }
    val focusRequester = remember { FocusRequester() }

    fun poke() {
        controlsTick += 1
        showControls = true
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            exo.release()
        }
    }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    duration = if (exo.duration == C.TIME_UNSET) 0L else exo.duration
                }
            }

            override fun onTracksChanged(t: Tracks) {
                tracks = t
            }

            override fun onPlayerError(e: PlaybackException) {
                if (isLive && !triedTs && url.endsWith(".m3u8")) {
                    triedTs = true
                    url = Repo.streamUrl(server, current, null, "ts")
                } else {
                    errorText = e.errorCodeName
                }
            }
        }
        exo.addListener(listener)
        onDispose { exo.removeListener(listener) }
    }

    LaunchedEffect(url) {
        errorText = null
        exo.setMediaItem(androidx.media3.common.MediaItem.fromUri(url))
        exo.prepare()
        exo.playWhenReady = true
        if (current.tab != Tab.LIVE || currentEp != null) {
            val saved = vm.resumeFor(current, currentEp)
            if (saved > 5000) exo.seekTo(saved)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        while (true) {
            position = exo.currentPosition.coerceAtLeast(0)
            if (exo.duration != C.TIME_UNSET && exo.duration > 0) duration = exo.duration
            if (exo.isPlaying && position > 5000) {
                vm.saveResume(current, currentEp, position)
            }
            if (exo.isPlaying && position > 5000 && current.tab != Tab.LIVE) {
                vm.saveHistory(
                    HistoryEntry(
                        serverId = server.id,
                        key = if (currentEp != null) "E:${currentEp!!.id}" else vm.favKey(current),
                        name = current.name,
                        icon = current.icon,
                        tab = current.tab.name,
                        episodeId = currentEp?.id,
                        episodeTitle = currentEp?.title,
                        season = currentEp?.season ?: 0,
                        number = currentEp?.number ?: 0,
                        positionMs = position,
                        durationMs = duration,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            delay(1000)
        }
    }

    LaunchedEffect(controlsTick, showControls) {
        if (showControls) {
            delay(4000)
            showControls = false
        }
    }

    LaunchedEffect(fullscreen) {
        val act = activity ?: return@LaunchedEffect
        val window = act.window
        WindowCompat.setDecorFitsSystemWindows(window, !fullscreen)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (fullscreen) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun playAt(i: Int) {
        if (queue.isEmpty()) return
        val idx = ((i % queue.size) + queue.size) % queue.size
        index = idx
        current = queue[idx]
        currentEp = null
        triedTs = false
        url = Downloads.doneUri(queue[idx], null) ?: Repo.streamUrl(server, queue[idx], null, vm.liveFormat)
        poke()
    }

    fun togglePlay() {
        if (exo.isPlaying) exo.pause() else exo.play()
    }

    fun seekBy(delta: Long) {
        val target = (exo.currentPosition + delta).coerceIn(0, if (duration > 0) duration else Long.MAX_VALUE)
        exo.seekTo(target)
        poke()
    }

    BackHandler {
        if (fullscreen) {
            fullscreen = false
        } else {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onKeyEvent false
                val native = ev.nativeKeyEvent.keyCode
                when {
                    native == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                        native == android.view.KeyEvent.KEYCODE_MEDIA_PAUSE ||
                        native == android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        togglePlay(); poke(); true
                    }
                    ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter -> {
                        togglePlay(); poke(); true
                    }
                    ev.key == Key.Spacebar -> {
                        togglePlay(); poke(); true
                    }
                    ev.key == Key.DirectionLeft -> {
                        if (isLive && queue.isNotEmpty()) playAt(index - 1) else seekBy(-10000)
                        true
                    }
                    ev.key == Key.DirectionRight -> {
                        if (isLive && queue.isNotEmpty()) playAt(index + 1) else seekBy(10000)
                        true
                    }
                    ev.key == Key.DirectionUp || ev.key == Key.DirectionDown -> {
                        poke(); false
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exo
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { if (showControls) showControls = false else poke() }
        )

        androidx.compose.animation.AnimatedVisibility(
            visible = showControls,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(320))
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color(0xE6000000), Color(0x00000000))
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundIconButton(onClick = { if (fullscreen) fullscreen = false else onBack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (currentEp != null) "${current.name} · ${currentEp!!.title}" else current.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = Kasb.Type.card,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            currentEp != null -> "الموسم ${currentEp!!.season} · الحلقة ${currentEp!!.number}"
                            isLive && current.num > 0 -> "قناة ${current.num}"
                            else -> server.name
                        }
                        Text(sub, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro)
                    }
                }

                Spacer(Modifier.weight(1f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isLive && queue.isNotEmpty()) {
                        RoundIconButton(size = 46, onClick = { playAt(index - 1) }) {
                            Text("⏮", color = Color.White, fontSize = Kasb.Type.card)
                        }
                        Spacer(Modifier.width(20.dp))
                    } else if (!isLive) {
                        RoundIconButton(size = 46, onClick = { seekBy(-10000) }) {
                            Text("-10", color = Color.White, fontSize = Kasb.Type.body)
                        }
                        Spacer(Modifier.width(20.dp))
                    }

                    RoundIconButton(size = 64, onClick = { togglePlay(); poke() }) {
                        if (isPlaying) PauseGlyph(Modifier.size(24.dp)) else PlayGlyph(Modifier.size(24.dp))
                    }

                    if (isLive && queue.isNotEmpty()) {
                        Spacer(Modifier.width(20.dp))
                        RoundIconButton(size = 46, onClick = { playAt(index + 1) }) {
                            Text("⏭", color = Color.White, fontSize = Kasb.Type.card)
                        }
                    } else if (!isLive) {
                        Spacer(Modifier.width(20.dp))
                        RoundIconButton(size = 46, onClick = { seekBy(10000) }) {
                            Text("+10", color = Color.White, fontSize = Kasb.Type.body)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color(0x00000000), Color(0xE6000000))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (!isLive && duration > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(fmtTime(position), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Color.White)
                            Slider(
                                value = position.toFloat().coerceIn(0f, duration.toFloat()),
                                onValueChange = { exo.seekTo(it.toLong()); poke() },
                                valueRange = 0f..duration.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = Kasb.Vio,
                                    activeTrackColor = Kasb.Vio,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                            Text(fmtTime(duration), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Color.White)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLive) {
                            Text(stringResource(R.string.live), style = MaterialTheme.typography.labelSmall, color = Kasb.Amber, fontSize = Kasb.Type.micro)
                            Spacer(Modifier.weight(1f))
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        GhostButton(text = stringResource(R.string.audio), modifier = Modifier.height(36.dp)) { dialog = 1 }
                        GhostButton(text = stringResource(R.string.subtitles), modifier = Modifier.height(36.dp)) { dialog = 2 }
                        RoundIconButton(size = 40, onClick = { fullscreen = !fullscreen }) {
                            FullscreenGlyph(exit = fullscreen, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (errorText != null) {
            Box(Modifier.fillMaxSize().background(Color(0xE6000000)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val info = vm.statusOf(server)
                    Text(
                        text = if (info != null && info.limitReached)
                            stringResource(R.string.conn_limit_fmt, info.activeCons, info.maxConnections)
                        else stringResource(R.string.server_error),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(errorText ?: "", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(14.dp))
                    GradientButton(stringResource(R.string.retry), modifier = Modifier.width(160.dp)) {
                        triedTs = false
                        url = Repo.streamUrl(server, current, currentEp, vm.liveFormat) + "?r=" + System.currentTimeMillis()
                    }
                }
            }
        }
    }

    if (dialog != 0) {
        val groups = when (dialog) {
            1 -> tracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO } ?: emptyList()
            else -> tracks?.groups?.filter { it.type == C.TRACK_TYPE_TEXT } ?: emptyList()
        }
        AlertDialog(
            onDismissRequest = { dialog = 0 },
            containerColor = Kasb.Card,
            title = {
                Text(
                    stringResource(if (dialog == 1) R.string.audio else R.string.subtitles),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (groups.isEmpty()) {
                        Text(stringResource(R.string.no_results), style = MaterialTheme.typography.bodyMedium)
                    }
                    groups.forEach { group ->
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            val label = format.label ?: format.language ?: "${if (dialog == 1) "Track" else "Sub"} ${i + 1}"
                            TextButton(onClick = {
                                val builder = exo.trackSelectionParameters.buildUpon()
                                if (dialog == 1) {
                                    builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                                } else {
                                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                                }
                                exo.trackSelectionParameters = builder.build()
                                dialog = 0
                            }) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = Kasb.Txt)
                            }
                        }
                    }
                    if (dialog == 2) {
                        TextButton(onClick = {
                            val builder = exo.trackSelectionParameters.buildUpon()
                            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            exo.trackSelectionParameters = builder.build()
                            dialog = 0
                        }) {
                            Text(stringResource(R.string.off), style = MaterialTheme.typography.labelLarge, color = Kasb.Red)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dialog = 0 }) {
                    Text(stringResource(R.string.close), color = Kasb.Amber)
                }
            }
        )
    }
}
