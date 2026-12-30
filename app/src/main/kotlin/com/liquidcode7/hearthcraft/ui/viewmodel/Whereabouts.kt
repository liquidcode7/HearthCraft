package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.MapPoint
import com.liquidcode7.hearthcraft.data.model.stopsOf

// Only for show: how much of each stop is drawn as walking there. The day takes the same time either way.
private const val WALKING_SHARE = 0.3f

data class RouteStop(val name: String, val at: MapPoint, val lengthMs: Long)

/** A day out, for Home's mini map. */
data class DayRoute(val stops: List<RouteStop>, val startedAtMs: Long, val durationMs: Long, val isBack: Boolean)

/** Where the player is right now. [nextName] is null when the next thing is home. */
data class Whereabouts(val at: MapPoint, val placeName: String?, val nextName: String?, val msToNext: Long) {
    val isWalking: Boolean get() = placeName == null
}

fun dayRoute(land: Land, outing: GatheringSession): DayRoute {
    val saved = stopsOf(outing)
    // Test mode makes the whole day shorter, so each stop gets its share of the time they're really out.
    val plannedMs = saved.sumOf { it.minutes } * 60_000L
    val stops = saved.map { stop ->
        // A day saved by an older version has no minutes, and every stop took the same time then.
        val lengthMs = if (stop.minutes > 0) stop.minutes * 60_000L * outing.durationMs / plannedMs else outing.durationMs / saved.size
        val place = land.places.find { it.id == stop.placeId }
        if (place != null) RouteStop(place.name, MapPoint(place.x, place.y), lengthMs)
        else land.hidden.find { it.id == stop.placeId }?.let { RouteStop(it.name, MapPoint(it.x, it.y), lengthMs) }
            ?: land.directions.first { it.id == stop.placeId }.let { RouteStop(it.name, MapPoint(it.x, it.y), lengthMs) }
    }
    return DayRoute(stops, outing.startedAtMs, outing.durationMs, isBack = outing.pendingResultJson != null)
}

/** Each stop starts with the walk there, and the last one ends with the walk home. */
fun whereabouts(route: DayRoute, home: MapPoint, now: Long): Whereabouts {
    val stops = route.stops
    val startsAt = stops.runningFold(0L) { start, stop -> start + stop.lengthMs }     // and then when they're home
    fun walkMs(stop: Int) = (stops[stop].lengthMs * WALKING_SHARE).toLong()
    val elapsed = (now - route.startedAtMs).coerceIn(0, route.durationMs)
    val left = route.durationMs - elapsed
    val i = stops.indices.last { startsAt[it] <= elapsed }
    val walkMs = walkMs(i)
    val here = stops[i]
    val intoStop = elapsed - startsAt[i]
    val cameFrom = if (i == 0) null else stops[i - 1]

    if (here != cameFrom && intoStop < walkMs) {
        val at = between(cameFrom?.at ?: home, here.at, intoStop.toFloat() / walkMs)
        return Whereabouts(at, placeName = null, nextName = here.name, msToNext = walkMs - intoStop)
    }
    if (left < walkMs) return Whereabouts(between(home, here.at, left.toFloat() / walkMs), placeName = null, nextName = null, msToNext = left)

    val next = (i + 1..stops.lastIndex).find { stops[it] != here }
    return if (next == null) Whereabouts(here.at, here.name, nextName = null, msToNext = left)
    else Whereabouts(here.at, here.name, stops[next].name, msToNext = startsAt[next] + walkMs(next) - elapsed)
}

private fun between(from: MapPoint, to: MapPoint, share: Float) =
    MapPoint(from.x + (to.x - from.x) * share, from.y + (to.y - from.y) * share)
