package com.liquidcode7.hearthcraft.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import com.liquidcode7.hearthcraft.R
import com.liquidcode7.hearthcraft.ui.theme.DoorColors
import com.liquidcode7.hearthcraft.ui.theme.HearthCraftTheme
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Night
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Darker, foggier and icier with each barrow.
private val GROUND = listOf(Color(0xFF14232C), Color(0xFF0D1820), Color(0xFF070D13))
private val FOG_THICKNESS = listOf(0.12f, 0.20f, 0.16f)     // the second barrow is the one with the fog
private val FROST_REACH = listOf(0.16f, 0.24f, 0.36f)       // how far in from the corners, as a share of the width

private val Stone = Color(0xCC1B2C37)       // see-through, so the fog drifts behind it
private val StoneEdge = Color(0xFF3B5563)
private val Ice = Color(0xFFBFDFEC)
private val Mist = Color(0xFFA9BDC7)
private val Ember = Color(0xFFE2813C)

private val BarrowColors = DoorColors.copy(
    primary = Ice, onPrimary = Color(0xFF0B161D), background = GROUND[0], surface = GROUND[0],
    surfaceContainerHigh = GROUND[0], surfaceVariant = Stone, onSurfaceVariant = Mist, secondary = Mist, outline = StoneEdge, outlineVariant = StoneEdge
)

/** Somewhere with a picture of its own. [depth] counts from 0. The pictures were made with PixelLab, which lets us use and share them. */
internal enum class Scenery(val id: String, @DrawableRes val picture: Int, val depth: Int) {
    DOWNS("barrow_downs", R.drawable.barrow_downs, 0),
    MOUTH("barrow_mouth", R.drawable.barrow_mouth, 0),
    ROOM("barrow_room", R.drawable.barrow_room, 1),
    CHAMBER("barrow_chamber", R.drawable.barrow_chamber, 2)
}

private const val SHADE = 0.78f             // over the picture behind a busy screen, so it can still be read
private const val STORY_SHADE = 0.88f       // behind the words of a story page, fading out below them
private const val STORY_SHADE_UNTIL = 0.62f // of the way down

private const val FOG_DRIFTS_MS = 40_000
private const val EMBER_BREATHES_MS = 2_600
private const val FROST_SEED = 11           // the same frost every time

/** How the screen looks at [picture], or as it always does if that isn't anywhere special. */
@Composable
internal fun Surroundings(picture: String, isStory: Boolean = false, hasFire: Boolean = false, isDarkHour: Boolean = false, content: @Composable () -> Unit) {
    val scenery = Scenery.entries.find { it.id == picture }
    if (scenery == null) content() else BarrowTheme(scenery, isStory, hasFire, isDarkHour, content)
}

/** Inside the barrows. A story page shows the picture clearly, and the rest darken it. */
@Composable
private fun BarrowTheme(scenery: Scenery, isStory: Boolean, hasFire: Boolean, isDarkHour: Boolean, content: @Composable () -> Unit) {
    val depth = scenery.depth
    val ground by animateColorAsState(if (isDarkHour) Night else GROUND[depth], tween(600), label = "ground")
    HearthCraftTheme(BarrowColors) {
        Surface(modifier = Modifier.fillMaxSize(), color = ground, contentColor = Milk) {
            Box {
                Image(
                    ImageBitmap.imageResource(scenery.picture), contentDescription = null, modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter, filterQuality = FilterQuality.None
                )
                val shade = if (isStory) Brush.verticalGradient(0f to ground.copy(alpha = STORY_SHADE), 0.35f to ground.copy(alpha = STORY_SHADE * 0.8f), STORY_SHADE_UNTIL to Color.Transparent)
                else SolidColor(ground.copy(alpha = SHADE))
                Box(Modifier.fillMaxSize().background(shade))
                Weather(depth, hasFire)
                content()
            }
        }
    }
}

/** Fog, frost and firelight, behind everything else. */
@Composable
private fun Weather(depth: Int, hasFire: Boolean) {
    val moving = rememberInfiniteTransition(label = "weather")
    val drift by moving.animateFloat(0f, 1f, infiniteRepeatable(tween(FOG_DRIFTS_MS, easing = LinearEasing)), label = "fog")
    val glow by moving.animateFloat(0.22f, 0.32f, infiniteRepeatable(tween(EMBER_BREATHES_MS), RepeatMode.Reverse), label = "fire")
    val frost = remember { List(4) { corner -> frostFrom(Random(FROST_SEED + corner)) } }
    Canvas(Modifier.fillMaxSize()) {
        drawFog(drift, FOG_THICKNESS[depth])
        if (hasFire) drawRect(Brush.radialGradient(
            listOf(Ember.copy(alpha = glow), Color.Transparent), center = Offset(size.width / 2, size.height), radius = size.width * 0.9f
        ))
        frost.forEachIndexed { corner, lines ->
            drawFrost(lines, FROST_REACH[depth] * size.width, right = corner % 2 == 1, bottom = corner >= 2)
        }
    }
}

/** Wide, flat banks of it. Each one goes all the way across and comes round again. */
private fun DrawScope.drawFog(drift: Float, thickness: Float) {
    val banks = 6
    repeat(banks) { bank ->
        val radius = size.width * (0.7f + 0.12f * (bank % 3))
        val across = size.width + 2 * radius
        val passes = 1 + bank % 2           // a whole number, so nothing jumps when the drift starts over
        val along = (drift * passes + bank * 0.37f) % 1f
        val x = (if (bank % 2 == 0) along else 1f - along) * across - radius
        val center = Offset(x, size.height * (bank + 0.5f) / banks)
        scale(scaleX = 1f, scaleY = 0.38f, pivot = center) {
            drawCircle(Brush.radialGradient(listOf(Mist.copy(alpha = thickness), Color.Transparent), center, radius), radius, center)
        }
    }
}

private data class FrostLine(val from: Offset, val to: Offset, val alpha: Float)

/** Needles of ice growing out of a corner, each with smaller ones along it. Measured in shares of how far the frost reaches. */
private fun frostFrom(random: Random): List<FrostLine> = List(9) { needle ->
    val angle = (needle + random.nextFloat()) / 9f * (PI / 2).toFloat()
    val length = 0.45f + 0.55f * random.nextFloat()
    val tip = Offset(cos(angle), sin(angle)) * length
    val barbs = (2..5).flatMap { step ->
        val along = step / 6f
        listOf(-1, 1).map { side ->
            val turned = angle + side * (PI / 3).toFloat()
            FrostLine(tip * along, tip * along + Offset(cos(turned), sin(turned)) * (length * 0.28f * (1f - along)), alpha = 0.30f * (1f - along))
        }
    }
    barbs + FrostLine(Offset.Zero, tip, alpha = 0.34f)
}.flatten()

private fun DrawScope.drawFrost(lines: List<FrostLine>, reach: Float, right: Boolean, bottom: Boolean) {
    val corner = Offset(if (right) size.width else 0f, if (bottom) size.height else 0f)
    fun place(at: Offset) = corner + Offset(if (right) -at.x else at.x, if (bottom) -at.y else at.y) * reach
    drawCircle(Brush.radialGradient(listOf(Ice.copy(alpha = 0.22f), Color.Transparent), corner, reach), reach, corner)
    lines.forEach { drawLine(Ice.copy(alpha = it.alpha), place(it.from), place(it.to), strokeWidth = 2f) }
}
