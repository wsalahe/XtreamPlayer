package com.wsalahe.xtreamplayer.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Provider artwork is inconsistent: some posters are 1000 px wide, many are 200 px. Stretching a
 * 200 px poster across a 500 px card is what made the art look blown up and blurry, so every image
 * here is requested at a sane decode size and, when the source is genuinely tiny, drawn at its own
 * size on top of a designed placeholder instead of being upscaled.
 */
object Images {

    /** Data saver: smaller decodes, no crossfade. */
    var dataSaver by mutableStateOf(false)

    private const val PREFS = "images"

    fun init(context: Context) {
        dataSaver = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("data_saver", false)
    }

    fun setDataSaver(context: Context, on: Boolean) {
        dataSaver = on
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("data_saver", on).apply()
    }
}

enum class ArtShape { POSTER, WIDE, THUMB }

/**
 * One image, sized properly for its slot.
 *
 * - POSTER is 2:3, WIDE is 16:9, THUMB is the small 2:3 still used in lists.
 * - Crop keeps the centre of the frame, so faces are not cut off and nothing is stretched.
 * - A source narrower than [naturalBelow] of the requested width is drawn at its own size instead.
 */
@Composable
fun Art(
    url: String?,
    shape: ArtShape,
    modifier: Modifier = Modifier,
    corner: Int = 12,
    accent: Color = Kasb.Amber
) {
    val ctx = LocalContext.current
    val (w, h) = when (shape) {
        ArtShape.POSTER -> if (Images.dataSaver) 300 to 450 else 480 to 720
        ArtShape.WIDE -> if (Images.dataSaver) 640 to 360 else 1280 to 720
        ArtShape.THUMB -> if (Images.dataSaver) 150 to 225 else 240 to 360
    }
    var natural by remember(url) { mutableStateOf(0) }
    // a small source is drawn at its own size only where the slot has the same shape as the art.
    // A wide backdrop always fills: a centred poster inside a 16:9 frame leaves a hard-edged box.
    val small = shape != ArtShape.WIDE && natural in 1 until (w * 0.62).toInt()

    Box(modifier, contentAlignment = Alignment.Center) {
        // the placeholder is always underneath, so a card never flashes empty
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Kasb.Card2, Kasb.Card, Kasb.Ink2)
                    )
                )
        )
        if (url != null && small) {
            // a small source: fill the frame with a soft blurred copy so there are no black bars,
            // then draw the real image at its own size on top of it
            // a quarter-size copy, stretched: soft like a blur without a RenderEffect, which
            // crashed the software GPU on the emulator and is not free on cheap phones either
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(url).size(w / 4, h / 4).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.55f,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data(url)
                    .size(w, h)
                    .crossfade(!Images.dataSaver)
                    .allowHardware(true)
                    .build(),
                contentDescription = null,
                contentScale = if (small) ContentScale.None else ContentScale.Crop,
                alignment = Alignment.Center,
                onSuccess = { state -> natural = state.result.drawable?.intrinsicWidth ?: 0 },
                onError = { natural = 0 },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
