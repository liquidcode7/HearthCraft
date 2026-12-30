package com.liquidcode7.hearthcraft.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Filter2
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.RiceBowl
import androidx.compose.material.icons.filled.RoomService
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Door
import com.liquidcode7.hearthcraft.ui.theme.DoorRaised
import com.liquidcode7.hearthcraft.ui.theme.Good
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.Possible
import com.liquidcode7.hearthcraft.ui.theme.Risky
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.theme.Sure
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftBranch
import com.liquidcode7.hearthcraft.ui.viewmodel.CraftSkill

/** How far down the middle of each circle is, from the first skill, low on the trunk, to the last one at the top. */
private val UP_THE_TREE = listOf(392.dp, 280.dp, 166.dp, 50.dp)
private val SWAY = listOf(0.dp, (-13).dp, 13.dp, 0.dp)      // the trunk leans a little, so it looks grown
private val SPRIG = 30.dp                                   // how far a twig reaches out from the trunk
private val NAME_WIDTH = 92.dp                             // so a leaning one stays off the next tree
private const val HALF_RING = 164f                          // degrees. A little under half, so the two halves stay apart

/** Each tree's own color. */
internal fun branchColor(name: String): Color = when (name) {
    "Fire", "Beds"     -> Risky
    "Spice", "Hedgerow" -> Danger
    "Lore", "Leaf"     -> Good
    "Paths"            -> Sure
    else               -> Possible
}

/** Each skill's picture. Null for one that has none. */
internal fun craftIcon(skillId: String): ImageVector? = when (skillId) {
    "banked_coals"           -> Icons.Default.LocalFireDepartment
    "change_of_pot"          -> Icons.Default.SwapHoriz
    "busy_hearth"            -> Icons.Default.Fireplace
    "big_pot"                -> Icons.Default.SoupKitchen
    "one_for_the_road"       -> Icons.Default.Backpack
    "good_company"           -> Icons.Default.Groups
    "table_talk"             -> Icons.Default.AutoStories
    "something_for_the_cook" -> Icons.Default.Redeem
    "light_hand"             -> Icons.Default.BackHand
    "learning_by_taste"      -> Icons.Default.RiceBowl
    "slow_smoke"             -> Icons.Default.Cloud
    "at_the_plate"           -> Icons.Default.RoomService
    "knows_the_way"          -> Icons.Default.Explore
    "long_strides"           -> Icons.AutoMirrored.Filled.DirectionsWalk
    "short_cuts"             -> Icons.AutoMirrored.Filled.AltRoute
    "long_road"              -> Icons.Default.Landscape
    "sharp_eyes"             -> Icons.Default.Visibility
    "handful"                -> Icons.Default.Grain
    "odd_corners"            -> Icons.Default.Search
    "not_empty_handed"       -> Icons.Default.ShoppingBasket
    "green_eye"              -> Icons.Default.ContentCut
    "nose_for_yeast"         -> Icons.Default.BubbleChart
    "dropped_on_the_road"    -> Icons.Default.Toll
    "knows_what_grows"       -> Icons.Default.LocalFlorist
    "good_soil"              -> Icons.Default.Grass
    "fresh_picked"           -> Icons.Default.Eco
    "basket_for_the_inn"     -> Icons.Default.ShoppingBasket
    "comes_again"            -> Icons.Default.Autorenew
    "quick_leaf"             -> Icons.Default.HourglassBottom
    "packed_tight"           -> Icons.Default.Compress
    "longer_shelf"           -> Icons.Default.Inventory2
    "second_jar"             -> Icons.Default.Filter2
    "rosehip_hedge"          -> Icons.Default.LocalFlorist
    "mustard_row"            -> Icons.Default.Spa
    "dark_comb"              -> Icons.Default.Hive
    "thick_hedge"            -> Icons.Default.Park
    else -> null
}

/** One branch, drawn as a tree. The light climbs as far as they have points, and twigs with leaves on them grow where they do. */
@Composable
internal fun CraftTree(branch: CraftBranch, lookingAt: String, scale: Float, onLook: (skillId: String) -> Unit, modifier: Modifier) {
    val color = branchColor(branch.name)
    val filled = branch.skills.map { one -> animateFloatAsState(one.points.toFloat() / one.most, tween(GROW_MS), label = one.skill.id) }
    val climbed = branch.skills.map { one -> animateFloatAsState(if (one.points > 0) 1f else 0f, tween(GROW_MS), label = one.skill.id) }
    val rows = UP_THE_TREE.map { it * scale }
    val seen = branch.skills.map { clearing(it.skill.id, it.stepsOff) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(TREE_HEIGHT * scale).drawBehind {
            val spots = rows.mapIndexed { i, y -> Offset(size.width / 2 + SWAY[i].toPx(), y.toPx()) }
            roots(color, climbed[0].value)
            wood(Path().apply { moveTo(size.width / 2, size.height - 6.dp.toPx()); lineTo(spots[0].x, spots[0].y) }, TRUNK, color, climbed[0].value)
            spots.zipWithNext().forEachIndexed { i, (from, to) ->
                val third = (from.y - to.y) / 3
                wood(Path().apply { moveTo(from.x, from.y); cubicTo(from.x, from.y - third, to.x, to.y + third, to.x, to.y) }, if (i == 0) BRANCH else TWIG, color, climbed[i + 1].value, seen[i + 1].value)
            }
            // On the side the trunk leans away from, where there's room.
            for (i in 1..2) sprig(spots[i], if (SWAY[i] < 0.dp) 1f else -1f, color, filled[i].value, seen[i].value)
        }) {
            branch.skills.forEachIndexed { i, one ->
                val isLast = i == branch.skills.lastIndex
                CraftCircle(
                    one, color, filled[i].value, seen[i].value, isLookedAt = one.skill.id == lookingAt, onLook = { onLook(one.skill.id) },
                    size = if (isLast) LAST_CIRCLE else CIRCLE, modifier = Modifier.offset(x = SWAY[i], y = rows[i] - (if (isLast) LAST_CIRCLE else CIRCLE) / 2).width(maxWidth)
                )
            }
        }
        Text(branch.name, style = MaterialTheme.typography.titleSmall, color = color, textAlign = TextAlign.Center)
    }
}

/** A twig beside a skill. Its leaves open as points go in. */
private fun DrawScope.sprig(from: Offset, side: Float, color: Color, open: Float, seen: Float) {
    val tip = Offset(from.x + side * (CIRCLE / 2 + SPRIG / 2).toPx(), from.y - 14.dp.toPx())
    wood(Path().apply { moveTo(from.x, from.y); quadraticTo(from.x + side * (CIRCLE / 2).toPx(), from.y, tip.x, tip.y) }, TWIG, color, if (open > 0f) 1f else 0f, seen)
    if (open <= 0f) return
    for ((turn, reach) in listOf(-60f to 13.dp, 0f to 17.dp, 60f to 13.dp)) rotate(turn * side - side * 20f, tip) {
        val long = reach.toPx() * (0.4f + 0.6f * open)
        val wide = long * 0.55f
        drawOval(color, topLeft = Offset(tip.x - wide / 2, tip.y - long), size = Size(wide, long))
    }
}

/** A skill. The ring has a half for each point, and the circle is full once it has both. One that isn't clear yet has no name. */
@Composable
private fun CraftCircle(one: CraftSkill, color: Color, filled: Float, seen: Float, isLookedAt: Boolean, onLook: () -> Unit, size: Dp, modifier: Modifier) {
    val bright = lerp(color, Color.White, 0.25f)
    val hasPoints = one.points > 0
    val isShut = one.isLocked && !one.isSecret      // a secret is already faint
    // The name can be tapped too, because the circles are small.
    val tapped = Modifier.clickable(interactionSource = null, indication = null, onClick = onLook).semantics(mergeDescendants = true) { selected = isLookedAt; contentDescription = if (one.isSecret) TOO_FAR else "${one.points} of ${one.most} points" }
    Column(modifier.then(tapped), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size).seenAs(seen).drawBehind {
                val radius = this.size.minDimension / 2
                if (filled > 0f) drawCircle(Brush.radialGradient(0.6f to color.copy(alpha = 0.55f * filled), 1f to Color.Transparent, radius = radius * 1.5f), radius * 1.5f)
                drawCircle(Door)
                if (filled > 0f) drawCircle(Brush.radialGradient(0f to bright, 1f to color, radius = radius), radius - 5.dp.toPx(), alpha = 0.25f + 0.75f * filled)
                if (isLookedAt) drawCircle(Milk, radius + 2.dp.toPx(), style = Stroke(2.dp.toPx()))
                val edge = 2.dp.toPx()
                repeat(one.most) { i ->
                    val lit = (filled * one.most - i).coerceIn(0f, 1f)
                    drawArc(
                        lerp(color.copy(alpha = if (isShut) 0.3f else 0.55f), bright, lit), startAngle = (if (i == 0) 90f else -90f) + (180f - HALF_RING) / 2, sweepAngle = HALF_RING, useCenter = false,
                        topLeft = Offset(edge, edge), size = Size(this.size.width - 2 * edge, this.size.height - 2 * edge), style = Stroke((2.dp + 1.5.dp * lit).toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        ) {
            craftIcon(one.skill.id)?.let {
                Icon(it, contentDescription = null, tint = if (one.points == one.most) Door else if (hasPoints) Milk else color.copy(alpha = if (isShut) 0.45f else 0.9f), modifier = Modifier.size(size / 2))
            }
        }
        if (!one.isSecret) Text(
            one.skill.name, style = MaterialTheme.typography.labelSmall, color = if (hasPoints || isLookedAt) Milk else Sage, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.padding(top = 4.dp).widthIn(max = NAME_WIDTH).background(DoorRaised, RoundedCornerShape(4.dp)).padding(horizontal = 2.dp)    // so the wood doesn't run through the words
        )
    }
}
