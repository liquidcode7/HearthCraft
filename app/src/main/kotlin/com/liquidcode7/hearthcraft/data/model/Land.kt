package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Everything about going out to gather, from land.json. */
@Serializable
data class Land(
    val partsOfDay: List<String>,   // the player can make one stop in each
    val minutesPerStop: Int,
    val haul: Int,                  // how many each stop brings home
    val betterChancePerLevel: Float,    // added by each gathering level after the first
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

/** One stop in a day out, and the weather there at the time. */
@Serializable
data class Stop(val placeId: String, val weather: String)

data class Find(val ingredientId: String, val grade: Grade, val quantity: Int)

/** What a day out comes to: what was found, and the field book pages it changed. */
data class DayOut(val finds: List<Find>, val pages: Map<String, FieldNote>)

/** This many finds in the best weather finish a page. */
const val FINDS_TO_FINISH = 3

// The second line on every page says what weather it likes.
private const val TRIPS_TO_LEARN_WEATHER = 2

val FieldNote.isComplete: Boolean get() = bestFinds >= FINDS_TO_FINISH

/**
 * What the place promises, before the gathering level gets its chance to better it: one step up for having been here before,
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

/** Weather for each part of a new day. It always changes, so no two parts running are the same. */
fun forecast(land: Land, random: Random = Random.Default): List<String> {
    val kinds = land.weathers.map { it.id }
    return land.partsOfDay.fold(emptyList()) { day, _ -> day + kinds.filter { it != day.lastOrNull() }.random(random) }
}

fun dayLengthMs(land: Land, stops: Int): Long = stops * land.minutesPerStop * 60_000L

/** The chance that a stop's find is one step better than the place and weather promise. */
fun betterChance(land: Land, gatheringLevel: Int): Float = (gatheringLevel - 1) * land.betterChancePerLevel

/** Walks the stops in order. A page written at one stop already counts at the next. */
fun dayOut(
    land: Land,
    stops: List<Stop>,
    pages: Map<String, FieldNote>,
    betterChance: Float = 0f,
    random: Random = Random.Default
): DayOut {
    val walked = stops.fold(DayOut(emptyList(), emptyMap())) { day, stop ->
        val place = land.places.first { it.id == stop.placeId }
        val page = day.pages[place.ingredientId] ?: pages[place.ingredientId]
        val promised = qualityFound(place, page, stop.weather)
        val grade = if (random.nextFloat() < betterChance) Grade.fromOrdinal(promised.ordinal + 1) else promised
        DayOut(
            finds = day.finds + Find(place.ingredientId, grade, land.haul),
            pages = day.pages + (place.ingredientId to afterTrip(place, page, stop.weather))
        )
    }
    val piles = walked.finds.groupBy { it.ingredientId to it.grade }
        .map { (_, same) -> same.first().copy(quantity = same.sumOf { it.quantity }) }
    return walked.copy(finds = piles)
}
