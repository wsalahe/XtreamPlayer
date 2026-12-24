package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wsalahe.xtreamplayer.R
import com.wsalahe.xtreamplayer.data.MediaItem
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 1200f),
        label = "btnScale"
    )
    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Kasb.Accent else Kasb.AccentSoft)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) Kasb.Txt else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontSize = Kasb.Type.card,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 22.dp)
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 1200f),
        label = "ghostScale"
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) Kasb.Card2 else Kasb.Card)
            .border(1.dp, if (focused) Kasb.Amber else Kasb.Line, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 18.dp))
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 1000f),
        label = "chipScale"
    )
    Box(
        modifier = Modifier
            .height(38.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(Kasb.R.chip))
            .background(
                if (selected) Brush.linearGradient(listOf(Kasb.Vio, Kasb.Blue))
                else Brush.verticalGradient(listOf(Kasb.Card2, Kasb.Ink2))
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> Kasb.Amber
                    selected -> Color.Transparent
                    else -> Color.White.copy(alpha = 0.10f)
                },
                shape = RoundedCornerShape(Kasb.R.chip)
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.meta,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Color.White else Kasb.Mut,
            maxLines = 1
        )
    }
}

@Composable
fun TopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = Kasb.Txt)
            }
        } else {
            Spacer(Modifier.width(6.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

@Composable
fun LoadingBox() {
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            pulse = !pulse
            kotlinx.coroutines.delay(720)
        }
    }
    val glow by animateFloatAsState(if (pulse) 0.35f else 1f, tween(720), label = "loadPulse")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawArc(
                    color = Kasb.Amber.copy(alpha = glow),
                    startAngle = -90f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(Kasb.Amber.copy(alpha = glow * 0.5f), radius = 2.5.dp.toPx(), center = center)
            }
        }
    }
}

@Composable
fun ErrorBox(message: String?, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Box(
                Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Kasb.Clay.copy(alpha = 0.14f))
                    .border(1.dp, Kasb.Clay.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("!", style = MaterialTheme.typography.titleLarge, color = Kasb.Clay)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = when (message) {
                    "auth_rejected" -> stringResource(R.string.err_auth)
                    "connection_busy" -> stringResource(R.string.err_busy)
                    null -> stringResource(R.string.server_error)
                    else -> message
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Kasb.Copper, Kasb.Amber)))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 26.dp, vertical = 11.dp)
            ) {
                Text(stringResource(R.string.retry), style = MaterialTheme.typography.labelLarge, color = Kasb.Ink)
            }
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String? = null) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Box(
                Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Kasb.Amber.copy(alpha = 0.10f))
                    .border(1.dp, Kasb.Amber.copy(alpha = 0.28f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                PlayGlyph(Modifier.size(20.dp), Kasb.Amber)
            }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (subtitle != null) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun MediaCard(
    item: MediaItem,
    poster: Boolean,
    isFav: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onFavToggle: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (focused) Kasb.Card2 else Kasb.Card)
            .border(if (focused) 2.dp else 1.dp, if (focused) Kasb.Amber else Kasb.Line, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (poster) Modifier.height(200.dp) else Modifier.height(100.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(Kasb.Ink2),
            contentAlignment = Alignment.Center
        ) {
            if (item.icon != null) {
                AsyncImage(
                    model = item.icon,
                    contentDescription = null,
                    contentScale = if (poster) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = item.name.take(2),
                    style = MaterialTheme.typography.titleLarge,
                    color = Kasb.Mut
                )
            }
            if (item.num > 0 && !poster) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text("${item.num}", style = MaterialTheme.typography.labelSmall, color = Kasb.Amber)
                }
            }
            IconButton(
                onClick = onFavToggle,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(30.dp)
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    tint = if (isFav) Kasb.Red else Kasb.Mut,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.labelSmall,
            fontSize = Kasb.Type.meta,
            fontWeight = if (poster) FontWeight.Bold else FontWeight.Normal,
            color = Kasb.Txt,
            maxLines = if (poster) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PlayGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.16f)
            lineTo(size.width * 0.82f, size.height * 0.5f)
            lineTo(size.width * 0.28f, size.height * 0.84f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun PauseGlyph(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val barW = size.width * 0.24f
        val r = CornerRadius(barW * 0.28f, barW * 0.28f)
        drawRoundRect(color, Offset(size.width * 0.2f, size.height * 0.15f), Size(barW, size.height * 0.7f), r)
        drawRoundRect(color, Offset(size.width * 0.56f, size.height * 0.15f), Size(barW, size.height * 0.7f), r)
    }
}

@Composable
fun FullscreenGlyph(exit: Boolean, modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val t = w * 0.09f
        val arm = w * 0.3f
        if (!exit) {
            drawRect(color, Offset(0f, 0f), Size(arm, t))
            drawRect(color, Offset(0f, 0f), Size(t, arm))
            drawRect(color, Offset(w - arm, 0f), Size(arm, t))
            drawRect(color, Offset(w - t, 0f), Size(t, arm))
            drawRect(color, Offset(0f, h - t), Size(arm, t))
            drawRect(color, Offset(0f, h - arm), Size(t, arm))
            drawRect(color, Offset(w - arm, h - t), Size(arm, t))
            drawRect(color, Offset(w - t, h - arm), Size(t, arm))
        } else {
            drawRect(color, Offset(0f, 0f), Size(arm * 0.7f, t))
            drawRect(color, Offset(0f, 0f), Size(t, arm * 0.7f))
            drawRect(color, Offset(w - arm * 0.7f, 0f), Size(arm * 0.7f, t))
            drawRect(color, Offset(w - t, 0f), Size(t, arm * 0.7f))
            drawRect(color, Offset(0f, h - t), Size(arm * 0.7f, t))
            drawRect(color, Offset(0f, h - arm * 0.7f), Size(t, arm * 0.7f))
            drawRect(color, Offset(w - arm * 0.7f, h - t), Size(arm * 0.7f, t))
            drawRect(color, Offset(w - t, h - arm * 0.7f), Size(t, arm * 0.7f))
        }
    }
}

@Composable
fun RoundIconButton(modifier: Modifier = Modifier, size: Int = 44, onClick: () -> Unit, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (focused) Color(0x33FFFFFF) else Color(0x1AFFFFFF))
            .border(if (focused) 2.dp else 0.dp, if (focused) Kasb.Amber else Color.Transparent, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

// ------------------------------------------------------------------ card system
// One card family for the whole app: same radius, a surface with depth instead of a flat
// rectangle, a hairline edge that catches light at the top, and one accent per section.

object CardShape {
    val radius = 20.dp
    val inner = 12.dp
}

enum class Glyph { LIVE, MOVIES, SERIES, FAV, SERVERS, SETTINGS, MOST, SEARCH }

/** Back chevron drawn as a path: "‹" as text is mirrored by the bidi algorithm inside Arabic. */
@Composable
fun ChevronBack(color: Color = Kasb.Mut, size: Dp = 8.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.72f, h * 0.08f)
            lineTo(w * 0.26f, h * 0.5f)
            lineTo(w * 0.72f, h * 0.92f)
        }
        drawPath(path, color, style = Stroke(width = stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun KasbCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    radius: Dp = CardShape.radius,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 1200f),
        label = "cardScale"
    )
    val lift by animateDpAsState(
        targetValue = if (pressed) Kasb.Elev.pressed else Kasb.Elev.rest,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "cardLift"
    )
    val shape = RoundedCornerShape(radius)
    val glow = accent ?: Color.Black
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = lift,
                shape = shape,
                clip = false,
                ambientColor = glow.copy(alpha = 0.45f),
                spotColor = glow.copy(alpha = 0.5f)
            )
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF17171F), Color(0xFF0C0C11))))
                .drawBehind {
                    if (accent != null) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(accent.copy(alpha = 0.13f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.62f
                            )
                        )
                    }
                }
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    brush = if (focused) Brush.verticalGradient(listOf(Kasb.Amber, Kasb.Amber))
                    else Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.04f),
                            Kasb.Line
                        )
                    ),
                    shape = shape
                )
                .then(
                    if (onClick != null)
                        Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                    else Modifier
                )
        ) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun CountChip(text: String, accent: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = accent, fontSize = Kasb.Type.micro, maxLines = 1)
    }
}

/** Line icons drawn here, so no stock icon pack shows through the interface. */
@Composable
fun SectionGlyph(glyph: Glyph, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            Glyph.LIVE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.36f, h * 0.90f), Offset(w * 0.64f, h * 0.90f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.74f), Offset(w * 0.50f, h * 0.90f), stroke.width, StrokeCap.Round)
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.44f))
            }
            Glyph.MOVIES -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.10f, h * 0.18f),
                    size = Size(w * 0.80f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke
                )
                drawLine(tint, Offset(w * 0.34f, h * 0.18f), Offset(w * 0.34f, h * 0.82f), stroke.width * 0.8f, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.66f, h * 0.18f), Offset(w * 0.66f, h * 0.82f), stroke.width * 0.8f, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.44f, h * 0.40f)
                    lineTo(w * 0.58f, h * 0.50f)
                    lineTo(w * 0.44f, h * 0.60f)
                    close()
                }
                drawPath(p, tint)
            }
            Glyph.SERIES -> {
                for (i in 0..2) {
                    val y = h * (0.24f + i * 0.20f)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * (0.14f + i * 0.06f), y),
                        size = Size(w * (0.72f - i * 0.12f), h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        style = stroke
                    )
                }
            }
            Glyph.FAV -> {
                val p = Path()
                val cx = w / 2
                val cy = h * 0.52f
                val outer = w * 0.42f
                val inner = outer * 0.46f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outer else inner
                    val a = (-90.0 + i * 36.0) * Math.PI / 180.0
                    val x = (cx + r * Math.cos(a)).toFloat()
                    val y = (cy + r * Math.sin(a)).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, tint, style = stroke)
            }
            Glyph.SERVERS -> {
                for (i in 0..1) {
                    val y = h * (0.16f + i * 0.40f)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.12f, y),
                        size = Size(w * 0.76f, h * 0.28f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                        style = stroke
                    )
                    drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.28f, y + h * 0.14f))
                }
            }
            Glyph.SETTINGS -> {
                drawCircle(tint, radius = w * 0.27f, center = Offset(w / 2, h / 2), style = stroke)
                drawCircle(tint, radius = w * 0.09f, center = Offset(w / 2, h / 2), style = stroke)
                for (i in 0 until 8) {
                    val a = (i * 45.0 + 22.5) * Math.PI / 180.0
                    val r1 = w * 0.31f
                    val r2 = w * 0.37f
                    drawLine(
                        tint,
                        Offset((w / 2 + r1 * Math.cos(a)).toFloat(), (h / 2 + r1 * Math.sin(a)).toFloat()),
                        Offset((w / 2 + r2 * Math.cos(a)).toFloat(), (h / 2 + r2 * Math.sin(a)).toFloat()),
                        stroke.width,
                        StrokeCap.Round
                    )
                }
            }
            Glyph.MOST -> {
                val barW = w * 0.16f
                val heights = listOf(0.36f, 0.62f, 0.46f)
                heights.forEachIndexed { i, frac ->
                    val x = w * (0.18f + i * 0.24f)
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(x, h * (0.86f - frac)),
                        size = Size(barW, h * frac),
                        cornerRadius = CornerRadius(barW * 0.4f, barW * 0.4f)
                    )
                }
            }
            Glyph.SEARCH -> {
                drawCircle(tint, radius = w * 0.30f, center = Offset(w * 0.44f, h * 0.42f), style = stroke)
                drawLine(tint, Offset(w * 0.64f, h * 0.62f), Offset(w * 0.86f, h * 0.84f), stroke.width, StrokeCap.Round)
            }
        }
    }
}
