package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.Downloads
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
    onPlay: (Episode?) -> Unit,
    suggestions: List<MediaItem> = emptyList(),
    onOpenSuggestion: (MediaItem) -> Unit = {}
) {
    var vod by remember(item.id) { mutableStateOf<VodInfo?>(null) }
    var series by remember(item.id) { mutableStateOf<SeriesDetail?>(null) }
    var loading by remember(item.id) { mutableStateOf(item.tab != Tab.LIVE) }
    var seasonIndex by remember(item.id) { mutableStateOf(0) }
    var pickerFor by remember(item.id) { mutableStateOf<Episode?>(null) }
    var showPicker by remember(item.id) { mutableStateOf(false) }
    var tiers by remember(item.id) { mutableStateOf<List<com.wsalahe.xtreamplayer.data.QualityTier>>(emptyList()) }
    var tiersLoading by remember(item.id) { mutableStateOf(false) }
    var picked by remember(item.id) { mutableStateOf(0) }
    var askConnection by remember(item.id) { mutableStateOf(false) }
    var pendingTier by remember(item.id) { mutableStateOf<com.wsalahe.xtreamplayer.data.QualityTier?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    /* Below Android 10 the public Downloads folder needs a runtime permission;
       from 10 up MediaStore needs none, so nothing is asked there. */
    val startDownload: (com.wsalahe.xtreamplayer.data.QualityTier) -> Unit = { tier ->
        Downloads.start(context, server, item, tier, pickerFor)
    }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        val tier = pendingTier
        pendingTier = null
        if (granted && tier != null) startDownload(tier)
    }
    val beginDownload: (com.wsalahe.xtreamplayer.data.QualityTier) -> Unit = { tier ->
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            pendingTier = tier
            permissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            startDownload(tier)
        }
    }

    /* the warning he gets once, on the tap, before anything starts */
    if (askConnection) {
        val busy = com.wsalahe.xtreamplayer.data.Playback.active
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { askConnection = false; pendingTier = null },
            title = { androidx.compose.material3.Text(stringResource(R.string.download_warn_title)) },
            text = {
                androidx.compose.material3.Text(
                    if (busy) stringResource(R.string.download_busy_playing) else stringResource(R.string.download_warn_body)
                )
            },
            confirmButton = {
                if (!busy) {
                    androidx.compose.material3.TextButton(onClick = {
                        askConnection = false
                        val tier = pendingTier
                        if (tier != null) beginDownload(tier)
                    }) { androidx.compose.material3.Text(stringResource(R.string.download_start)) }
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { askConnection = false; pendingTier = null }) {
                    androidx.compose.material3.Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }

    // the sheet owns the back button while it is open, otherwise back leaves the app
    androidx.activity.compose.BackHandler(enabled = true) {
        if (showPicker) showPicker = false else onClose()
    }
    val shellVm = androidx.lifecycle.viewmodel.compose.viewModel<com.wsalahe.xtreamplayer.AppVm>()
    androidx.compose.runtime.DisposableEffect(item.id) {
        shellVm.detailOpen = true
        onDispose { shellVm.detailOpen = false }
    }

    LaunchedEffect(item.id) {
        if (item.tab == Tab.MOVIES) {
            vod = Repo.vodInfo(server, item.id)
        } else if (item.tab == Tab.SERIES) {
            series = runCatching { Repo.seriesDetail(server, item.id) }.getOrNull()
        }
        loading = false
    }

    LaunchedEffect(showPicker, pickerFor?.id) {
        if (!showPicker) return@LaunchedEffect
        tiersLoading = true
        picked = 0
        tiers = runCatching { Downloads.qualities(server, item, pickerFor) }.getOrDefault(emptyList())
        tiersLoading = false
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
                .wrapContentHeight(Alignment.Bottom)
                .heightIn(max = 760.dp)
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
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                if (poster != null) {
                    Art(poster, ArtShape.WIDE, Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Kasb.Card2, Kasb.Ink))))
                }
                // the poster behind the title is artwork, not a gradient: a noisy one has to be
                // pushed down hard enough that the type wins on any catalogue
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.22f),
                                0.45f to Color.Black.copy(alpha = 0.52f),
                                0.78f to Kasb.Ink.copy(alpha = 0.88f),
                                1f to Color(0xFF14121F)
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
                    Text("✕", style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, color = Color.White)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.displayLarge.copy(
                            shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 2f), 14f)
                        ),
                        fontSize = Kasb.Type.screen,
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
                    Text(genre!!, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Amber, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                                Text(stringResource(R.string.play), style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.card, color = Color.White)
                            }
                        }
                    }
                    Box(
                        Modifier
                            .weight(0.8f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Kasb.Card)
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .clickable {
                                pickerFor = null
                                showPicker = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionGlyph(Glyph.MOST, Kasb.Amber, Modifier.size(14.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(stringResource(R.string.download_start), style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, color = Kasb.Txt)
                        }
                    }
                }

                if (!plot.isNullOrBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.plot), style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section)
                    Spacer(Modifier.height(8.dp))
                    Text(plot!!, style = MaterialTheme.typography.bodyMedium, fontSize = Kasb.Type.body, lineHeight = 22.sp)
                } else if (item.tab != Tab.LIVE && !loading) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        stringResource(R.string.no_plot),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = Kasb.Type.meta,
                        color = Kasb.Mut
                    )
                }

                if (!cast.isNullOrBlank()) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.cast), style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section)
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
                                        fontSize = Kasb.Type.section,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    person,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = Kasb.Type.micro,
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
                        Text(stringResource(R.string.director), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut)
                        Spacer(Modifier.width(8.dp))
                        Text(director!!, style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (item.tab == Tab.SERIES) {
                    Spacer(Modifier.height(20.dp))
                    Text(stringResource(R.string.episodes), style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section)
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
                                        .background(Kasb.Card2)
                                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                                        .clickable { onPlay(ep) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${ep.number}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = Kasb.Type.body,
                                        color = Kasb.Vio,
                                        modifier = Modifier.width(26.dp)
                                    )
                                    Text(
                                        ep.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = Kasb.Type.body,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color.White.copy(alpha = 0.06f))
                                            .clickable {
                                                pickerFor = ep
                                                showPicker = true
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SectionGlyph(Glyph.MOST, Kasb.Mut, Modifier.size(13.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    PlayGlyph(Modifier.size(12.dp), Kasb.Amber)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }

        if (showPicker) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .clickable { showPicker = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF17141F), Color(0xFF0B0B11))))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                        .clickable(enabled = false) {}
                        .padding(18.dp)
                ) {
                    Text(stringResource(R.string.download_choose), style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (pickerFor != null) item.name + " · " + pickerFor!!.title else item.name,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = Kasb.Type.meta,
                        color = Kasb.Mut,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    when {
                        tiersLoading -> Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
                        tiers.isEmpty() -> Text(stringResource(R.string.download_one_quality), style = MaterialTheme.typography.bodyMedium, fontSize = Kasb.Type.body)
                        else -> {
                            if (tiers.size == 1) {
                                Text(stringResource(R.string.download_one_quality), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut)
                                Spacer(Modifier.height(8.dp))
                            }
                            tiers.forEachIndexed { i, t ->
                                val selected = i == picked
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) Kasb.Vio.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                                        .border(
                                            1.dp,
                                            if (selected) Kasb.Vio.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { picked = i }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(t.label, style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, color = if (selected) Kasb.Txt else Kasb.Mut)
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        humanSize(t.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = Kasb.Type.meta,
                                        color = if (selected) Kasb.Amber else Kasb.Mut
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Box(
                                        Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Kasb.Vio else Color.Transparent)
                                            .border(1.5.dp, if (selected) Kasb.Vio else Color.White.copy(alpha = 0.25f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                                    .clickable {
                                        val tier = tiers.getOrNull(picked) ?: return@clickable
                                        pendingTier = tier
                                        showPicker = false
                                        askConnection = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(stringResource(R.string.download_start), style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.card, color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    if (suggestions.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.more_from_folder),
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = Kasb.Type.section
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(end = 30.dp)
                        ) {
                            items(suggestions.take(14), key = { it.id }) { other ->
                                Column(
                                    Modifier
                                        .width(112.dp)
                                        .clickable { onOpenSuggestion(other) }
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(2f / 3f)
                                            .clip(RoundedCornerShape(12.dp))
                                    ) {
                                        Art(other.icon, ArtShape.POSTER, Modifier.fillMaxSize())
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        other.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = Kasb.Type.micro,
                                        color = Kasb.Txt,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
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
        Text(text, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = color, fontWeight = FontWeight.Bold)
    }
}
