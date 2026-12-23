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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.wsalahe.xtreamplayer.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Kasb {
    // base: deeper than before, so the glass surfaces have something to sit on
    val Ink = Color(0xFF050507)
    val Ink2 = Color(0xFF0A0A10)
    val Card = Color(0xFF12121B)
    val Card2 = Color(0xFF171722)
    val Line = Color(0xFF24242F)
    val Txt = Color(0xFFF7F7FA)
    val Mut = Color(0xFF8E8EA0)
    // one saturated accent per section
    val Vio = Color(0xFF7C5CFF)
    val Blue = Color(0xFF3B82F6)
    val Teal = Color(0xFF2FE3C4)
    val Red = Color(0xFFFF6B6B)
    val Gold = Color(0xFFF5B93B)

    /** Radii: every surface uses one of these three. */
    object R {
        val card = 24.dp
        val inner = 16.dp
        val chip = 12.dp
    }

    /** Spacing: 8-point rhythm. */
    object Space {
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 24.dp
        val xxl = 32.dp
        val bottomBar = 108.dp
    }

    object Elev {
        val rest = 6.dp
        val pressed = 1.dp
        val sheet = 14.dp
    }

    val Accent = Brush.linearGradient(listOf(Vio, Blue))
    val AccentSoft = Brush.linearGradient(listOf(Vio.copy(alpha = 0.22f), Blue.copy(alpha = 0.14f)))
}

private val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_regular, FontWeight.Medium),
    Font(R.font.cairo_bold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
    Font(R.font.cairo_bold, FontWeight.Black)
)

private val typography = Typography(
    displayLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp, color = Kasb.Txt),
    headlineMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp, color = Kasb.Txt),
    titleLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = Kasb.Txt),
    titleMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, color = Kasb.Txt),
    bodyLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp, color = Kasb.Txt),
    bodyMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp, color = Kasb.Mut),
    labelLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Kasb.Txt),
    labelSmall = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Kasb.Mut)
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
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun XtreamTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
