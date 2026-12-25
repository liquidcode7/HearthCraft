package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Everything about going out to gather, from land.json. */
@Serializable
data class Land(
    val outingMinutes: Int,
    val haul: Int,                  // how many the player brings home from any trip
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
    val ingredientId: String,
    val bestWeather: String,
    val lines: List<String>         // what the field book learns here, one line a trip
)

/** This many finds in the best weather finish a page. */
const val FINDS_TO_FINISH = 3

// The second line on every page says what weather it likes.
private const val TRIPS_TO_LEARN_WEATHER = 2

val FieldNote.isComplete: Boolean get() = bestFinds >= FINDS_TO_FINISH

/**
 * How good the find will be. There's no luck in it: one step up for having been here before,
 * one for its best weather, and one for a finished page.
 */
fun qualityFound(place: Place, note: FieldNote?, weather: String): Grade {
    val steps = listOf(note != null, weather == place.bestWeather, note?.isComplete == true).count { it }
    return Grade.fromOrdinal(Grade.COMMON.ordinal + steps)
}

/** The page as it reads once the player is home. */
fun afterTrip(place: Place, note: FieldNote?, weather: String): FieldNote {
    val page = note ?: FieldNote(place.ingredientId)
    val caughtIt = if (weather == place.bestWeather) 1 else 0
    return page.copy(trips = page.trips + 1, bestFinds = page.bestFinds + caughtIt)
}

fun linesLearned(place: Place, note: FieldNote?): List<String> = place.lines.take(note?.trips ?: 0)

fun isBestWeatherKnown(note: FieldNote?): Boolean =
    note != null && (note.trips >= TRIPS_TO_LEARN_WEATHER || note.bestFinds > 0)

/** Weather always changes, so a trip never leaves the player looking at the same day again. */
fun weatherAfter(land: Land, weather: String, random: Random = Random.Default): String =
    land.weathers.map { it.id }.filter { it != weather }.random(random)
