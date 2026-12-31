package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.data.model.Relic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val RAYS = 9
private val MoonLight = Color(0xFFB9D3DE)       // cold, like where they were found

/** Each one's picture. They were made with PixelLab, which lets us use and share them. */
@DrawableRes
private fun pictureOf(relic: Relic): Int = when (relic.id) {
    "barrow_blade"         -> R.drawable.relic_blade_captain
    "barrow_blade_warden"  -> R.drawable.relic_blade_warden
    "barrow_blade_fighter" -> R.drawable.relic_blade_fighter
    "barrow_bow"           -> R.drawable.relic_bow
    "elven_blade"          -> R.drawable.relic_elven_blade
    "elven_axe"            -> R.drawable.relic_elven_axe
    "elven_bow"            -> R.drawable.relic_elven_bow
    "elven_knives"         -> R.drawable.relic_elven_knives
    "elven_stone"          -> R.drawable.relic_elven_stone
    else                   -> R.drawable.relic_runes
}

/** The relic itself. [light] is how brightly it shines, 0 to 1, and [turn] moves the light behind it, in degrees. */
@Composable
internal fun RelicPicture(relic: Relic, modifier: Modifier = Modifier, light: Float = 0.5f, turn: Float = 0f, edge: Dp = 20.dp) {
    Box(modifier.aspectRatio(1f).drawBehind {
        drawCircle(Brush.radialGradient(0f to MoonLight.copy(alpha = 0.34f * light), 0.6f to MoonLight.copy(alpha = 0.10f * light), 1f to Color.Transparent, center = center, radius = size.minDimension / 2))
        rotate(turn) { rays(light) }
    }) {
        Image(
            ImageBitmap.imageResource(pictureOf(relic)), contentDescription = relic.name,
            modifier = Modifier.fillMaxSize().padding(edge), filterQuality = FilterQuality.None
        )
    }
}

/** Uneven, so it looks like light through dust and not a sunburst. */
private fun DrawScope.rays(light: Float) {
    if (light <= 0f) return
    val reach = size.minDimension / 2
    repeat(RAYS) { i ->
        val angle = 2 * PI * i / RAYS + 0.35 * sin(i * 2.4)
        val half = 0.05 + 0.07 * (i % 3)
        fun at(a: Double) = Offset(center.x + (reach * cos(a)).toFloat(), center.y + (reach * sin(a)).toFloat())
        val ray = Path().apply { moveTo(center.x, center.y); at(angle - half).let { lineTo(it.x, it.y) }; at(angle + half).let { lineTo(it.x, it.y) }; close() }
        drawPath(ray, Brush.radialGradient(0f to MoonLight.copy(alpha = 0.12f * light), 1f to Color.Transparent, center = center, radius = reach))
    }
}
