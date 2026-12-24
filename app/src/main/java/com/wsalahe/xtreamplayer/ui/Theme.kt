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
import androidx.compose.ui.text.font.FontVariation
import com.wsalahe.xtreamplayer.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Kasb {
    // Cinema Noir: charcoal base, one warm family (amber, copper, sand, ivory), nothing else.
    val Ink = Color(0xFF08080A)
    val Ink2 = Color(0xFF0C0C0E)
    val Card = Color(0xFF101013)
    val Card2 = Color(0xFF16161A)
    val Line = Color(0xFF26262A)
    val Txt = Color(0xFFF7F3EC)
    val Mut = Color(0xFF8C857C)

    val Amber = Color(0xFFE8A33D)
    val Copper = Color(0xFFC9772E)
    val Sand = Color(0xFFE3CFA8)
    val Ivory = Color(0xFFF5EFE6)
    val Clay = Color(0xFFD9694C)

    // kept as the section names the rest of the app uses
    val Vio = Amber
    val Blue = Copper
    val Teal = Sand
    val Red = Clay
    val Gold = Color(0xFFF2C15C)

    object R {
        val card = 22.dp
        val inner = 16.dp
        val chip = 12.dp
    }

    object Space {
        val xs = 4.dp
        val s = 8.dp
        val m = 12.dp
        val l = 16.dp
        val xl = 24.dp
        val xxl = 32.dp
        val bottomBar = 108.dp
        /** Grid padding: the bar's footprint plus a gutter, so the last row scrolls clear of it. */
        val gridBottom = 136.dp
    }

    object Elev {
        val rest = 8.dp
        val pressed = 1.dp
        val sheet = 16.dp
    }

    /** One scale, one weight per role. Nothing else is allowed to set a size. */
    object Type {
        val display = 30.sp      // hero title, splash
        val screen = 26.sp       // screen title
        val section = 21.sp      // section heading
        val card = 15.sp         // card title
        val body = 14.sp         // paragraphs
        val meta = 12.sp         // meta rows, captions
        val micro = 11.sp        // chips, badges
        val button = 14.sp
    }

    val Accent = Brush.linearGradient(listOf(Copper, Amber))
    val AccentSoft = Brush.linearGradient(listOf(Amber.copy(alpha = 0.20f), Copper.copy(alpha = 0.10f)))
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Cairo = FontFamily(
    Font(R.font.cairo_variable, weight = FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(420))),
    Font(R.font.cairo_variable, weight = FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(520))),
    Font(R.font.cairo_variable, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.cairo_variable, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    Font(R.font.cairo_variable, weight = FontWeight.Black, variationSettings = FontVariation.Settings(FontVariation.weight(800)))
)
private val typography = Typography(
    displayLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = Kasb.Type.display, lineHeight = 40.sp, letterSpacing = 0.sp, fontFeatureSettings = "tnum", color = Kasb.Txt),
    headlineMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = Kasb.Type.screen, lineHeight = 36.sp, letterSpacing = 0.sp, color = Kasb.Txt),
    titleLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = Kasb.Type.section, lineHeight = 30.sp, color = Kasb.Txt),
    titleMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = Kasb.Type.card, lineHeight = 23.sp, color = Kasb.Txt),
    bodyLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = Kasb.Type.card, lineHeight = 22.sp, color = Kasb.Txt),
    bodyMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = Kasb.Type.body, lineHeight = 23.sp, color = Kasb.Mut),
    labelLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = Kasb.Type.body, color = Kasb.Txt),
    labelSmall = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = Kasb.Type.meta, lineHeight = 18.sp, color = Kasb.Mut)
)

private val colors = darkColorScheme(
    primary = Kasb.Blue,
    onPrimary = Color.White,
    secondary = Kasb.Amber,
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
