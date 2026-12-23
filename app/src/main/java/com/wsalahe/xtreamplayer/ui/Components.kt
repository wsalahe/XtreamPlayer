package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .height(52.dp)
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
            fontSize = 15.sp,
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
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) Kasb.Card2 else Kasb.Card)
            .border(1.dp, if (focused) Kasb.Teal else Kasb.Line, RoundedCornerShape(14.dp))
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
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) Kasb.Accent else androidx.compose.ui.graphics.SolidColor(Kasb.Card2))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> Kasb.Teal
                    selected -> Color.Transparent
                    else -> Kasb.Line
                },
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 12.5.sp,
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
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Kasb.Teal, strokeWidth = 2.dp, modifier = Modifier.size(34.dp))
    }
}

@Composable
fun ErrorBox(message: String?, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Text(
                text = message ?: stringResource(R.string.server_error),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            GradientButton(stringResource(R.string.retry), modifier = Modifier.width(160.dp), onClick = onRetry)
        }
    }
}

@Composable
fun EmptyState(title: String, subtitle: String? = null) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Kasb.AccentSoft),
                contentAlignment = Alignment.Center
            ) {
                PlayGlyph(Modifier.size(22.dp), Kasb.Teal)
            }
            Spacer(Modifier.height(14.dp))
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
            .border(if (focused) 2.dp else 1.dp, if (focused) Kasb.Teal else Kasb.Line, shape)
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
                    Text("${item.num}", style = MaterialTheme.typography.labelSmall, color = Kasb.Teal)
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
            fontSize = 12.sp,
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
            .border(if (focused) 2.dp else 0.dp, if (focused) Kasb.Teal else Color.Transparent, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}
