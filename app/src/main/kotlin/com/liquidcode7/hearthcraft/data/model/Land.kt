package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Everything about going out to gather and explore, from land.json. */
@Serializable
data class Land(
    val partsOfDay: List<String>,   // each has its own weather, and the player can make one stop in each
    val minutesPerStop: Int,
    val haul: Int,                  // how many of the thing they went for, or how many things exploring turns up
    val surprises: Int,             // other things a stop brings home besides
    val bestWeatherSurprises: Int,  // and how many more in the place's best weather
    val firstSeed: String,          // the first trip out always brings home the seed for this
    val tripsForClipping: Int,      // going for a plant this many times always gives a clipping
    val clippingOneIn: Int,         // before that, one trip in this many does, and so does one spent exploring
    val weathers: List<Weather>,
    val startingPlaces: List<String>,
    val places: List<Place>,
    val directions: List<Direction>,
    val sights: List<Sight>,
    val closed: List<ClosedPlace>,
    val bree: MapPoint              // home, where every day out starts and ends
)

/** Somewhere on the map, as shares of its width and height. */
@Serializable
data class MapPoint(val x: Float, val y: Float)

/** A way to explore. Its finds always come in the same order, one a trip, and never by luck. */
@Serializable
data class Direction(
    val id: String,
    val name: String,
    val note: String,
    val brings: List<String>,       // what turns up along the way, so nobody comes home empty
    val finds: List<String>,        // a place's id, a sight's id, or empty for a trip that only gets further out
    val x: Float,                   // where it is on the map, from 0 at the left to 1 at the right
    val y: Float                    // and from 0 at the top to 1 at the bottom
)

/** Somewhere beautiful. It holds nothing to take, and gives the company new strength. Wes writes the line. */
@Serializable
data class Sight(val id: String, val name: String, val line: String, val picture: String, val x: Float, val y: Float)

/** Somewhere drawn on the map that nobody can go yet. */
@Serializable
data class ClosedPlace(val id: String, val name: String, val note: String, val x: Float, val y: Float)

@Serializable
data class Weather(val id: String, val name: String, val note: String)

@Serializable
data class Place(
    val id: String,
    val name: String,
    val note: String,
    val ingredientIds: List<String>,    // everything that grows or lives here
    val bestWeather: String,
    val lines: List<String>,        // what the player learns here, one line a trip
    val x: Float,
    val y: Float
)

/** One stop in a day out: a place and what they went there for, or a direction to explore. */
@Serializable
data class Stop(val placeId: String, val weather: String, val goingFor: String = "")

data class Find(val ingredientId: String, val quantity: Int)

/** What the player knows of the land: a page for each place they've been, and how far they've explored each way. */
data class Travels(
    val pages: Map<String, FieldNote> = emptyMap(),
    val explored: Map<String, Int> = emptyMap(),
    val timesGathered: Map<String, Int> = emptyMap(),
    val clippings: Set<String> = emptySet()
)

/** What a day out comes to: what was carried home, what was discovered, and what the player knows now. */
data class DayOut(val finds: List<Find>, val discovered: List<String>, val travels: Travels)

// The second line on every page says what weather it likes.
private const val TRIPS_TO_LEARN_WEATHER = 2

/** The page as it reads once the player is home. */
fun afterTrip(place: Place, note: FieldNote?, weather: String): FieldNote {
    val page = note ?: FieldNote(place.id)
    val caughtIt = if (weather == place.bestWeather) 1 else 0
    return page.copy(trips = page.trips + 1, bestFinds = page.bestFinds + caughtIt)
}

fun linesLearned(place: Place, note: FieldNote?): List<String> = place.lines.take(note?.trips ?: 0)

fun isBestWeatherKnown(note: FieldNote?): Boolean =
    note != null && (note.trips >= TRIPS_TO_LEARN_WEATHER || note.bestFinds > 0)

/** Weather for each part of a new day. It always changes, so no two parts running are the same. */
fun forecast(land: Land, random: Random = Random.Default): List<String> {
    val kinds = land.weathers.map { it.id }
    return land.partsOfDay.fold(emptyList()) { day, _ -> day + kinds.filter { it != day.lastOrNull() }.random(random) }
}

fun dayLengthMs(land: Land, stops: Int): Long = stops * land.minutesPerStop * 60_000L

private fun Land.foundBy(explored: Map<String, Int>): Set<String> =
    directions.flatMap { it.finds.take(explored[it.id] ?: 0) }.toSet()

/** The places the player can go to: the ones they started with, and any they've found. */
fun knownPlaces(land: Land, explored: Map<String, Int>): List<Place> {
    val found = land.foundBy(explored)
    return land.places.filter { it.id in land.startingPlaces || it.id in found }
}

fun sightsSeen(land: Land, explored: Map<String, Int>): List<Sight> {
    val found = land.foundBy(explored)
    return land.sights.filter { it.id in found }
}

fun hasMore(direction: Direction, explored: Map<String, Int>): Boolean =
    (explored[direction.id] ?: 0) < direction.finds.size

/**
 * Walks the stops in order, so a place found in the morning is known by noon.
 * Only plants in [canClip] ever give a seed or clipping. The first seed comes home whatever they went for.
 */
fun dayOut(land: Land, stops: List<Stop>, before: Travels, canClip: Set<String>, random: Random = Random.Default): DayOut {
    val start = before.copy(clippings = before.clippings + land.firstSeed)
    val end = stops.fold(DayOut(emptyList(), emptyList(), start)) { day, stop ->
        val direction = land.directions.find { it.id == stop.placeId }
        if (direction != null) explore(land, direction, day, canClip, random) else gather(land, stop, day, canClip, random)
    }
    val piles = end.finds.groupBy { it.ingredientId }.map { (id, same) -> Find(id, same.sumOf { it.quantity }) }
    return end.copy(finds = piles)
}

private fun explore(land: Land, direction: Direction, day: DayOut, canClip: Set<String>, random: Random): DayOut {
    val explored = day.travels.explored
    val found = direction.finds.getOrNull(explored[direction.id] ?: 0)
    val carried = List(land.haul) { Find(direction.brings.random(random), 1) }
    // Only from what they're carrying home, so the seed always makes sense.
    val newPlants = carried.map { it.ingredientId }.filter { it in canClip && it !in day.travels.clippings }
    val clipping = if (newPlants.isNotEmpty() && random.nextInt(land.clippingOneIn) == 0) setOf(newPlants.random(random)) else emptySet()
    return DayOut(
        finds = day.finds + carried,
        discovered = if (found.isNullOrEmpty()) day.discovered else day.discovered + found,
        travels = day.travels.copy(
            explored = if (found == null) explored else explored.plusOne(direction.id),
            clippings = day.travels.clippings + clipping
        )
    )
}

private fun gather(land: Land, stop: Stop, day: DayOut, canClip: Set<String>, random: Random): DayOut {
    val place = land.places.first { it.id == stop.placeId }
    val travels = day.travels
    val others = place.ingredientIds - stop.goingFor
    val surprises = land.surprises + if (stop.weather == place.bestWeather) land.bestWeatherSurprises else 0
    val trips = travels.timesGathered.plusOne(stop.goingFor)
    val getsClipping = stop.goingFor in canClip && stop.goingFor !in travels.clippings &&
        (trips.getValue(stop.goingFor) >= land.tripsForClipping || random.nextInt(land.clippingOneIn) == 0)
    return day.copy(
        finds = day.finds + Find(stop.goingFor, land.haul) + List(surprises) { Find(others.random(random), 1) },
        travels = travels.copy(
            pages = travels.pages + (place.id to afterTrip(place, travels.pages[place.id], stop.weather)),
            timesGathered = trips,
            clippings = if (getsClipping) travels.clippings + stop.goingFor else travels.clippings
        )
    )
}
