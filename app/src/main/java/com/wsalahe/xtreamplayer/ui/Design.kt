package com.wsalahe.xtreamplayer.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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

/**
 * The base every screen sits on: near-black, with two soft ambient glows that give the
 * interface a light source instead of a flat panel.
 */
@Composable
fun Aurora(modifier: Modifier = Modifier, accent: Color = Kasb.Vio, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(Kasb.Ink)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                    center = Offset(size.width * 0.82f, -size.height * 0.02f),
                    radius = size.width * 1.05f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Kasb.Blue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.05f, size.height * 0.45f),
                    radius = size.width * 1.25f
                )
            )
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Kasb.Ink.copy(alpha = 0.85f)),
                    startY = size.height * 0.55f,
                    endY = size.height
                )
            )
        }
        content()
    }
}

/** Glass surface: translucent body, a lit top edge, and the section's own glow. */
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
        label = "glassScale"
    )
    val lift by animateDpAsState(
        targetValue = if (pressed) 1.dp else Kasb.Elev.rest,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 650f),
        label = "glassLift"
    )
    val shape = RoundedCornerShape(radius)
    val glow = accent ?: Kasb.Vio
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(lift, shape, clip = false, ambientColor = glow.copy(alpha = 0.35f), spotColor = glow.copy(alpha = 0.4f))
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF171722), Color(0xFF0E0E16))
                    )
                )
                .drawBehind {
                    if (accent != null) {
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(size.width * 0.85f, 0f),
                                radius = size.width * 1.1f
                            )
                        )
                    }
                    drawRect(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.5f
                        )
                    )
                }
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    brush = if (focused) Brush.verticalGradient(listOf(Kasb.Teal, Kasb.Teal))
                    else Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f), Color.Transparent)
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
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (action != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 12.sp,
                color = Kasb.Teal,
                modifier = Modifier.then(if (onAction != null) Modifier.clickable { onAction() } else Modifier)
            )
        }
    }
}

/** Hero: the one big thing on the home screen, fading in behind its title. */
@Composable
fun HeroCard(
    title: String,
    subtitle: String?,
    image: String?,
    accent: Color,
    buttonText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(520), label = "heroAlpha")
    val rise by animateDpAsState(if (shown) 0.dp else 18.dp, tween(520), label = "heroRise")
    Box(
        modifier
            .fillMaxWidth()
            .height(196.dp)
            .graphicsLayer { this.alpha = alpha }
            .padding(top = rise)
            .shadow(14.dp, RoundedCornerShape(Kasb.R.card), clip = false, ambientColor = accent.copy(alpha = 0.4f), spotColor = accent.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(Kasb.R.card))
            .clickable(onClick = onClick)
    ) {
        if (image != null) {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1B1B2A), Color(0xFF0B0B12)))))
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Kasb.Ink.copy(alpha = 0.55f), Kasb.Ink.copy(alpha = 0.95f))
                    )
                )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.displayLarge,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, fontSize = 12.sp, color = Kasb.Mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue)))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayGlyph(Modifier.size(12.dp), Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(buttonText, style = MaterialTheme.typography.labelLarge, fontSize = 13.sp, color = Color.White)
                }
            }
        }
    }
}

/** Poster card: big art, lifts and glows on press, name on one line under it. */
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
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 900f),
        label = "posterScale"
    )
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(196.dp)
                .shadow(
                    if (pressed) 2.dp else 10.dp,
                    RoundedCornerShape(Kasb.R.inner),
                    clip = false,
                    ambientColor = accent.copy(alpha = 0.35f),
                    spotColor = accent.copy(alpha = 0.4f)
                )
                .clip(RoundedCornerShape(Kasb.R.inner))
                .background(Brush.linearGradient(listOf(Color(0xFF191926), Color(0xFF0C0C12))))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(Kasb.R.inner))
        ) {
            if (item.icon != null) {
                AsyncImage(
                    model = item.icon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(item.name.take(2), style = MaterialTheme.typography.titleLarge, color = Kasb.Mut)
                }
            }
            if (showNumber && item.num > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text("${item.num}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = Kasb.Teal)
                }
            }
            if (onFavToggle != null || isFav) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = if (isFav) 0.55f else 0.35f))
                        .then(if (onFavToggle != null) Modifier.clickable { onFavToggle() } else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    SectionGlyph(
                        Glyph.FAV,
                        if (isFav) Kasb.Gold else Color.White.copy(alpha = 0.55f),
                        Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            item.name,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

/** The splash mark: the app's signature, drawn from the generated icon direction. */
@Composable
fun SplashMark(modifier: Modifier = Modifier) {
    var grow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { grow = true }
    val scale by animateFloatAsState(if (grow) 1f else 0.82f, spring(dampingRatio = 0.6f, stiffness = 320f), label = "markScale")
    val alpha by animateFloatAsState(if (grow) 1f else 0f, tween(420), label = "markAlpha")
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(Kasb.Vio.copy(alpha = 0.55f), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = center
            )
        }
        SectionGlyph(Glyph.LIVE, Color.White, Modifier.size(54.dp))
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
    Aurora(accent = Kasb.Vio) {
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
                    fontSize = 24.sp,
                    color = Kasb.Txt
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(com.wsalahe.xtreamplayer.R.string.app_tagline), style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, color = Kasb.Mut)
            }
        }
    }
}
