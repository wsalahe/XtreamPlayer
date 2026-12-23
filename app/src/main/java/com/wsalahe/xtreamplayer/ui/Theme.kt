package com.wsalahe.xtreamplayer.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Kasb {
    val Ink = Color(0xFF050507)
    val Ink2 = Color(0xFF0A0A0E)
    val Card = Color(0xFF0C0C11)
    val Card2 = Color(0xFF111118)
    val Line = Color(0xFF20202A)
    val Txt = Color(0xFFF5F5F7)
    val Mut = Color(0xFF8B8B98)
    val Vio = Color(0xFF6D5EFC)
    val Blue = Color(0xFF3B82F6)
    val Teal = Color(0xFF5EEAD4)
    val Red = Color(0xFFF87171)
    val Gold = Color(0xFFFBBF24)

    // spacing scale: every gutter, pad and stack comes from here
    object Space {
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 20.dp
        val xxl = 28.dp
        val bottomBar = 96.dp
    }

    // elevation levels, so depth is a decision rather than a number per screen
    object Elev {
        val rest = 6.dp
        val pressed = 1.dp
        val sheet = 14.dp
    }

    val Accent = Brush.linearGradient(listOf(Vio, Blue))
    val AccentSoft = Brush.linearGradient(listOf(Vio.copy(alpha = 0.22f), Blue.copy(alpha = 0.14f)))
}

private val typography = Typography(
    displayLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, color = Kasb.Txt),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Kasb.Txt),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Kasb.Txt),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Kasb.Txt),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, color = Kasb.Txt),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, color = Kasb.Mut),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Kasb.Txt),
    labelSmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 11.sp, color = Kasb.Mut)
)

private val colors = darkColorScheme(
    primary = Kasb.Blue,
    onPrimary = Color.White,
    secondary = Kasb.Teal,
    onSecondary = Kasb.Ink,
    background = Kasb.Ink,
    onBackground = Kasb.Txt,
    surface = Kasb.Card,
    onSurface = Kasb.Txt,
    surfaceVariant = Kasb.Card2,
    onSurfaceVariant = Kasb.Mut,
    outline = Kasb.Line,
    error = Kasb.Red
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun XtreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
