package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.material.icons.filled.Place
import com.liquidcode7.hearthcraft.ui.viewmodel.HiddenSpot
import com.liquidcode7.hearthcraft.data.model.Land
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.OnBrass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.ClosedSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.FightSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.KnownSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.MapSpot
import com.liquidcode7.hearthcraft.ui.viewmodel.MistySpot

private val Mist = Color(0xFFE9E2CC)
private const val THIN_MIST = 0.55f     // once they've been partway in
private const val FRAME = 0.03f         // the parchment edge, which the mist stays inside

private const val PAGE_SHAPE = 306f / 384f      // width over height of a map that just fits across the phone, like Bree-land's

// One bank of mist: how far each puff sits from the middle, and how wide it is, as shares of a page's width.
// Together they hide a whole place.
private val PUFFS = listOf(
    Triple(0f, 0f, 0.21f), Triple(-0.10f, 0.03f, 0.15f), Triple(0.10f, 0.04f, 0.16f),
    Triple(-0.04f, -0.09f, 0.15f), Triple(0.07f, -0.07f, 0.14f), Triple(0f, 0.09f, 0.15f)
)

/** The picture of a land. The mist is drawn over it, so finding a place uncovers it. */
@Composable
internal fun MapPicture(land: Land, mist: List<MistySpot>, modifier: Modifier = Modifier, onTop: @Composable () -> Unit) {
    val picture = ImageBitmap.imageResource(land.look.map)
    Box(modifier = modifier.fillMaxWidth().aspectRatio(picture.width.toFloat() / picture.height).clip(RoundedCornerShape(8.dp))) {
        Image(picture, contentDescription = "Map of ${land.nameInText}", contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None, modifier = Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val page = minOf(size.width, size.height * PAGE_SHAPE)      // a wide map is more than one page, and the mist is the same size on it
            val frame = FRAME * page
            clipRect(frame, frame, size.width - frame, size.height - frame) {
                mist.forEach { spot ->
                    val thick = if (spot.isPartway) THIN_MIST else 1f
                    PUFFS.forEach { (dx, dy, reach) ->
                        val center = Offset(spot.x * size.width + dx * page, spot.y * size.height + dy * page)
                        val radius = reach * page
                        val fade = Brush.radialGradient(0f to Mist.copy(alpha = thick), 1f to Mist.copy(alpha = 0f), center = center, radius = radius)
                        drawCircle(fade, radius, center)
                    }
                }
            }
        }
        onTop()
    }
}

/** The map, with everything on it that can be tapped. A wide one slides sideways, and starts at what they're looking for, a fight they can go to, or home. */
@Composable
fun <T : MapSpot> LandMap(land: Land, spots: List<T>, onOpen: (T) -> Unit) {
    val picture = ImageBitmap.imageResource(land.look.map)
    // The hardest fight they can take on is usually the one they've come for.
    val nextFight = spots.filterIsInstance<FightSpot>().filterNot { it.isLocked }.maxByOrNull { it.fight.recLevel }
    val lookAt = (spots.find { it.isWanted } ?: nextFight)?.x ?: land.home.x
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxOf(maxWidth, maxWidth / PAGE_SHAPE * picture.width / picture.height)
        val start = with(LocalDensity.current) { (wide * lookAt - maxWidth / 2).coerceIn(0.dp, wide - maxWidth).roundToPx() }
        key(land.id, lookAt) {
            Box(Modifier.clip(RoundedCornerShape(8.dp)).horizontalScroll(rememberScrollState(start))) {
                MarkedMap(land, spots, onOpen, Modifier.requiredWidth(wide))
            }
        }
    }
}

@Composable
private fun <T : MapSpot> MarkedMap(land: Land, spots: List<T>, onOpen: (T) -> Unit, modifier: Modifier) {
    MapPicture(land, spots.filterIsInstance<MistySpot>(), modifier) {
        // Each mark is centered on its place, then nudged in if it would hang over the edge.
        Layout(modifier = Modifier.fillMaxSize(), content = { FixedTextSize { spots.forEach { Mark(it, onOpen = { onOpen(it) }) } } }) { marks, constraints ->
            val placed = marks.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placed.zip(spots).forEach { (mark, spot) ->
                    val left = (spot.x * constraints.maxWidth).toInt() - mark.width / 2
                    val top = (spot.y * constraints.maxHeight).toInt() - MARK_SIZE.roundToPx() / 2
                    mark.place(
                        left.coerceIn(0, (constraints.maxWidth - mark.width).coerceAtLeast(0)),
                        top.coerceIn(0, (constraints.maxHeight - mark.height).coerceAtLeast(0))
                    )
                }
            }
        }
    }
}

private val MARK_SIZE = 48.dp   // the least a thumb can hit reliably

/** A round button, and its name once they know it. */
@Composable
private fun Mark(spot: MapSpot, onOpen: () -> Unit) {
    val isMist = spot is MistySpot
    val line = if (isMist) OnBrass else if (spot.isLocked) Sage else Brass
    Column(
        modifier = Modifier.widthIn(max = 104.dp).clickable(role = Role.Button) { onOpen() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(MARK_SIZE), contentAlignment = Alignment.Center) {
            if (spot.isWanted) Glow()
            Box(
                modifier = Modifier.size(32.dp).background(if (isMist) Brass else Door, CircleShape).border(2.dp, line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconFor(spot), contentDescription = if (isMist) "Explore: ${spot.name}" else null, tint = line, modifier = Modifier.size(20.dp))
            }
        }
        if (!isMist) Column(
            modifier = Modifier.background(Door.copy(alpha = 0.85f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(spot.name, style = MaterialTheme.typography.labelSmall, color = Milk, textAlign = TextAlign.Center)
            spot.note?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = line) }
        }
    }
}

private fun iconFor(spot: MapSpot): ImageVector = when (spot) {
    is KnownSpot  -> Icons.Filled.Eco
    is HiddenSpot -> Icons.Filled.Place
    is MistySpot  -> Icons.Filled.QuestionMark
    is FightSpot  -> if (spot.isLocked) Icons.Filled.Lock else Icons.Filled.Flag
    is ClosedSpot -> if (spot.isLocked) Icons.Filled.Lock else Icons.Filled.Home
}

/** A slow pulse round the place that has what they came looking for. */
@Composable
private fun Glow() {
    val pulse by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.75f, targetValue = 1f, animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow"
    )
    Box(Modifier.size(MARK_SIZE).graphicsLayer { scaleX = pulse; scaleY = pulse; alpha = pulse }.background(Brass.copy(alpha = 0.45f), CircleShape).border(3.dp, Brass, CircleShape))
}
