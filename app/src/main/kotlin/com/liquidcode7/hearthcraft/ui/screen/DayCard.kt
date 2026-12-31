package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.RIVENDELL
import com.liquidcode7.hearthcraft.data.model.TROLLSHAWS
import com.liquidcode7.hearthcraft.ui.viewmodel.Stay
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.ui.theme.Brass
import com.liquidcode7.hearthcraft.ui.theme.Danger
import com.liquidcode7.hearthcraft.ui.theme.Milk
import com.liquidcode7.hearthcraft.ui.theme.OnBrass
import com.liquidcode7.hearthcraft.ui.theme.Sage
import com.liquidcode7.hearthcraft.ui.viewmodel.DayRoute
import com.liquidcode7.hearthcraft.ui.viewmodel.MistySpot
import com.liquidcode7.hearthcraft.ui.viewmodel.Whereabouts
import com.liquidcode7.hearthcraft.ui.viewmodel.whereabouts

/** Where the player is on their day out, what's next, and how long until they get there. */
@Composable
fun DayCard(stay: Stay, route: DayRoute?, mist: List<MistySpot>, onOpenMap: () -> Unit) {
    val now = rememberNow()
    val land = stay.land
    val home = land.home
    val base = if (land.id == BREE_LAND) "at home" else if (!stay.isAtInn) "at camp" else if (land.id == TROLLSHAWS) "at the watch-house" else if (land.id == RIVENDELL) "at the house" else "at the inn"
    val where = route?.takeIf { !it.isBack }?.let { whereabouts(it, home, now) }
    Tile(isMarked = route?.isBack == true, onClick = onOpenMap) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MapPicture(land, mist, Modifier.width(124.dp)) { RouteLine(route?.takeIf { where != null }, home, where?.at ?: home) }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    where != null -> OnTheRoad(where, homeIn = route.startedAtMs + route.durationMs - now)
                    route != null -> Ready(if (land.id == BREE_LAND) "You're home." else "You're back $base.", "See what you found", onOpenMap)
                    else          -> Ready("You're $base.", "Plan your day", onOpenMap)
                }
            }
        }
    }
}

@Composable
private fun OnTheRoad(where: Whereabouts, homeIn: Long) {
    val next = where.nextName ?: "Home"
    Text(if (where.isWalking) "On the way to" else "Now at", style = MaterialTheme.typography.labelMedium, color = Sage)
    Text(where.placeName ?: next, style = MaterialTheme.typography.titleMedium)
    if (!where.isWalking) Text("Next: $next", style = MaterialTheme.typography.bodySmall)
    // "There" and "Back again", after Bilbo's book.
    val until = if (where.nextName == null) "Back again" else "There"
    Text("$until: ${clock(where.msToNext)}", style = MaterialTheme.typography.titleSmall, color = Milk)
    // When home is what's next, this would say the same thing twice.
    if (where.nextName != null) Text("Back again: ${clock(homeIn.coerceAtLeast(0))}", style = MaterialTheme.typography.bodySmall, color = Sage)
}

@Composable
private fun Ready(words: String, button: String, onOpenMap: () -> Unit) {
    Text(words, style = MaterialTheme.typography.titleSmall)
    Button(onClick = onOpenMap) { Text(button) }
}

/** The day's route from home and back, with a dot for each stop and a bigger one for the player. */
@Composable
private fun RouteLine(route: DayRoute?, home: MapPoint, player: MapPoint) {
    Canvas(Modifier.fillMaxSize()) {
        val stops = route?.stops.orEmpty().map { it.at }
        val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        if (stops.isNotEmpty()) (listOf(home) + stops + home).zipWithNext().forEach { (from, to) ->
            drawLine(OnBrass, spot(from), spot(to), strokeWidth = 2.dp.toPx(), pathEffect = dashes)
        }
        stops.forEach {
            drawCircle(OnBrass, 4.5.dp.toPx(), spot(it))
            drawCircle(Brass, 3.dp.toPx(), spot(it))
        }
        drawCircle(OnBrass, 7.dp.toPx(), spot(player))
        drawCircle(Milk, 5.5.dp.toPx(), spot(player))
        drawCircle(Danger, 3.5.dp.toPx(), spot(player))
    }
}

private fun DrawScope.spot(point: MapPoint) = Offset(point.x * size.width, point.y * size.height)
