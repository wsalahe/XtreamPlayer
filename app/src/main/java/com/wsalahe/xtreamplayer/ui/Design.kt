package com.wsalahe.xtreamplayer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.data.MediaItem
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Cinema Noir backdrop: charcoal, one warm light from the top right, and a fine grain so the
 * surface reads as film rather than as a flat panel.
 */
@Composable
fun Aurora(modifier: Modifier = Modifier, accent: Color = Kasb.Amber, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(Kasb.Ink)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(size.width * 0.88f, -size.height * 0.04f),
                    radius = size.width * 1.15f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Kasb.Copper.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.02f, size.height * 0.62f),
                    radius = size.width * 1.1f
                )
            )
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Kasb.Ink.copy(alpha = 0.9f)),
                    startY = size.height * 0.5f,
                    endY = size.height
                )
            )
            // film grain: a fixed, seeded scatter so it never shimmers between frames
            val rnd = Random(7)
            val dots = (size.width * size.height / 2600).toInt().coerceAtMost(2200)
            repeat(dots) {
                val x = rnd.nextFloat() * size.width
                val y = rnd.nextFloat() * size.height
                val a = 0.012f + rnd.nextFloat() * 0.03f
                drawCircle(
                    color = if (rnd.nextBoolean()) Color.White.copy(alpha = a) else Color.Black.copy(alpha = a * 1.6f),
                    radius = 0.7f + rnd.nextFloat() * 0.9f,
                    center = Offset(x, y)
                )
            }
        }
        content()
    }
}

/** Noir surface: charcoal body, a warm hairline along the top edge, a warm shadow under it. */
@Composable
fun Glass(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    radius: Dp = Kasb.R.card,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 900f),
        label = "cardScale"
    )
    val lift by animateDpAsState(
        targetValue = if (pressed) Kasb.Elev.pressed else Kasb.Elev.rest,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "cardLift"
    )
    val shape = RoundedCornerShape(radius)
    val glow = accent ?: Kasb.Amber
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(lift, shape, clip = false, ambientColor = Color(0x66E8A33D), spotColor = glow.copy(alpha = 0.35f))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF15151A), Color(0xFF0C0C0F)))
                )
                .drawBehind {
                    if (accent != null) {
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(size.width * 0.9f, 0f),
                                radius = size.width * 0.95f
                            )
                        )
                    }
                }
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    brush = if (focused) Brush.verticalGradient(listOf(Kasb.Amber, Kasb.Amber))
                    else Brush.verticalGradient(
                        listOf(Color(0x40FFF1DC), Color(0x10FFF1DC), Color(0x08FFF1DC))
                    ),
                    shape = shape
                )
                .then(
                    if (onClick != null)
                        Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                    else Modifier
                )
        ) {
            Column(Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun SectionHeading(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontSize = Kasb.Type.section,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (action != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelSmall,
                fontSize = Kasb.Type.meta,
                color = Kasb.Amber,
                modifier = Modifier.then(if (onAction != null) Modifier.clickable { onAction() } else Modifier)
            )
        }
    }
}

/** Shimmer placeholder while provider art loads. */
@Composable
fun Shimmer(modifier: Modifier = Modifier, radius: Dp = Kasb.R.inner) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(Color(0xFF14141A))
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0x14FFF1DC), Color.Transparent),
                        start = Offset(size.width * (x - 0.4f), 0f),
                        end = Offset(size.width * (x + 0.4f), size.height)
                    )
                )
            }
    )
}

/**
 * Hero: full-bleed art, multi-stop scrim, editorial chip, meta row, one amber pill and one glass
 * action, capsule indicators.
 */
@Composable
fun HeroCard(
    title: String,
    subtitle: String?,
    image: String?,
    accent: Color,
    buttonText: String,
    modifier: Modifier = Modifier,
    meta: List<String> = emptyList(),
    chip: String? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    var loaded by remember(image) { mutableStateOf(image == null) }
    LaunchedEffect(image) {
        delay(90)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(520), label = "heroAlpha")
    val rise by animateDpAsState(if (shown) 0.dp else 16.dp, tween(520), label = "heroRise")
    Box(
        modifier
            .fillMaxWidth()
            .height(340.dp)
            .padding(top = rise)
            .graphicsLayer { this.alpha = alpha }
            .shadow(16.dp, RoundedCornerShape(Kasb.R.card), clip = false, ambientColor = Color(0x55E8A33D), spotColor = Color(0x40C9772E))
            .clip(RoundedCornerShape(Kasb.R.card))
            .clickable(onClick = onClick)
    ) {
        if (image != null && !loaded) {
            Shimmer(Modifier.fillMaxSize(), Kasb.R.card)
        }
        if (image != null) {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1A1712), Color(0xFF0A0A0C)))))
        }
        // multi-stop scrim: nothing at the top, solid at the bottom
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Kasb.Ink.copy(alpha = 0.25f),
                        0.68f to Kasb.Ink.copy(alpha = 0.72f),
                        1f to Kasb.Ink.copy(alpha = 0.98f)
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Kasb.Ink.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            if (chip != null) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(Kasb.Ivory.copy(alpha = 0.14f))
                        .border(1.dp, Kasb.Ivory.copy(alpha = 0.22f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(chip, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Ivory)
                }
                Spacer(Modifier.height(10.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.displayLarge,
                fontSize = Kasb.Type.display,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (meta.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    meta.forEachIndexed { i, m ->
                        if (i > 0) {
                            Text(" · ", style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut)
                        }
                        Text(m, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Ivory.copy(alpha = 0.85f))
                    }
                }
            } else if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.meta, color = Kasb.Mut, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(Kasb.Copper, Kasb.Amber)))
                        .clickable(onClick = onClick)
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayGlyph(Modifier.size(12.dp), Kasb.Ink)
                    Spacer(Modifier.width(9.dp))
                    Text(buttonText, style = MaterialTheme.typography.labelLarge, fontSize = Kasb.Type.body, color = Kasb.Ink)
                }
                if (secondaryText != null && onSecondary != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(onClick = onSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge, fontSize = Kasb.Type.section, color = Kasb.Ivory)
                    }
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(4) { i ->
                Box(
                    Modifier
                        .size(width = if (i == 0) 20.dp else 6.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(if (i == 0) Kasb.Amber else Color.White.copy(alpha = 0.28f))
                )
            }
        }
    }
}

/** Poster card: art bleeding to the edges, title and meta beneath it, press physics. */
@Composable
fun PosterCard(
    item: MediaItem,
    accent: Color,
    modifier: Modifier = Modifier,
    showNumber: Boolean = false,
    isFav: Boolean = false,
    onFavToggle: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 900f),
        label = "posterScale"
    )
    var loaded by remember(item.icon) { mutableStateOf(false) }
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(210.dp)
                .shadow(
                    if (pressed) 2.dp else 10.dp,
                    RoundedCornerShape(Kasb.R.card),
                    clip = false,
                    ambientColor = Color(0x44E8A33D),
                    spotColor = accent.copy(alpha = 0.3f)
                )
                .clip(RoundedCornerShape(Kasb.R.card))
                .background(Color(0xFF131318))
        ) {
            if (item.icon != null && !loaded) {
                Shimmer(Modifier.fillMaxSize(), Kasb.R.card)
            }
            if (item.icon != null) {
                AsyncImage(
                    model = item.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { loaded = true },
                    onError = { loaded = true },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(item.name.take(2), style = MaterialTheme.typography.titleLarge, color = Kasb.Mut)
                }
            }
            // inner shadow so the art sits inside the frame rather than on it
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.28f))
                        )
                    )
            )
            if (showNumber && item.num > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(9.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text("${item.num}", style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Amber)
                }
            }
            if (onFavToggle != null || isFav) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(9.dp)
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.Black.copy(alpha = if (isFav) 0.55f else 0.32f))
                        .then(if (onFavToggle != null) Modifier.clickable { onFavToggle() } else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    SectionGlyph(
                        Glyph.FAV,
                        if (isFav) Kasb.Amber else Color.White.copy(alpha = 0.6f),
                        Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(
            item.name,
            style = MaterialTheme.typography.labelLarge,
            fontSize = Kasb.Type.body,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val meta = listOfNotNull(item.year, item.rating?.takeIf { it != "0" }?.let { "★ $it" }).joinToString(" · ")
        if (meta.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Text(meta, style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Mut, maxLines = 1)
        }
    }
}

/** Entrance helper: cards rise and fade in, staggered by their position. */
@Composable
fun StaggeredIn(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        delay(60L + index * 55L)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(360), label = "stagAlpha")
    val rise by animateDpAsState(if (shown) 0.dp else 22.dp, tween(420), label = "stagRise")
    Box(modifier.graphicsLayer { this.alpha = alpha }.padding(top = rise)) { content() }
}

/** The splash mark: the play mark from the icon, in amber. */
@Composable
fun SplashMark(modifier: Modifier = Modifier) {
    var grow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { grow = true }
    val scale by animateFloatAsState(if (grow) 1f else 0.84f, spring(dampingRatio = 0.6f, stiffness = 320f), label = "markScale")
    val alpha by animateFloatAsState(if (grow) 1f else 0f, tween(460), label = "markAlpha")
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(Kasb.Amber.copy(alpha = 0.45f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = center
            )
        }
        SectionGlyph(Glyph.LIVE, Kasb.Amber, Modifier.size(54.dp))
    }
}

/** Opening animation: the mark breathes in, holds, fades, then the app is underneath. */
@Composable
fun SplashOverlay(onDone: () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(420), label = "splashFade")
    LaunchedEffect(Unit) {
        delay(1050)
        visible = false
        delay(440)
        onDone()
    }
    Aurora(accent = Kasb.Amber) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SplashMark(Modifier.size(132.dp))
                Spacer(Modifier.height(18.dp))
                Text(
                    stringResource(com.wsalahe.xtreamplayer.R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = Kasb.Type.screen,
                    color = Kasb.Txt
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(com.wsalahe.xtreamplayer.R.string.app_tagline), style = MaterialTheme.typography.labelSmall, fontSize = Kasb.Type.micro, color = Kasb.Mut)
            }
        }
    }
}
