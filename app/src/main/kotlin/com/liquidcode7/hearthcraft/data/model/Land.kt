package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Everything about going out to gather, from land.json. */
@Serializable
data class Land(
    val partsOfDay: List<String>,   // the player can make one stop in each
    val minutesPerStop: Int,
    val haul: Int,                  // how many of each thing a stop brings home
    val weathers: List<Weather>,
    val places: List<Place>
)

@Serializable
data class Weather(val id: String, val name: String, val note: String)

@Serializable
data class Place(
    val id: String,
    val name: String,
    val note: String,
    val ingredientIds: List<String>,    // everything a stop here brings home
    val bestWeather: String,
    val lines: List<String>         // what the field book learns here, one line a trip
)

/** One stop in a day out, and the weather there at the time. */
@Serializable
data class Stop(val placeId: String, val weather: String)

data class Find(val ingredientId: String, val quantity: Int)

/** What a day out comes to: what was found, and the field book pages it changed. */
data class DayOut(val finds: List<Find>, val pages: Map<String, FieldNote>)

/** This many finds in the best weather finish a page. */
const val FINDS_TO_FINISH = 3

// The second line on every page says what weather it likes.
private const val TRIPS_TO_LEARN_WEATHER = 2

val FieldNote.isComplete: Boolean get() = bestFinds >= FINDS_TO_FINISH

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

/** Walks the stops in order. */
fun dayOut(land: Land, stops: List<Stop>, pages: Map<String, FieldNote>): DayOut {
    val visits = stops.map { stop -> land.places.first { it.id == stop.placeId } to stop.weather }
    val changed = visits.fold(emptyMap<String, FieldNote>()) { written, (place, weather) ->
        written + (place.id to afterTrip(place, written[place.id] ?: pages[place.id], weather))
    }
    val finds = visits.flatMap { (place, _) -> place.ingredientIds }.groupingBy { it }.eachCount()
        .map { (id, stopsThatHadIt) -> Find(id, stopsThatHadIt * land.haul) }
    return DayOut(finds, changed)
}
