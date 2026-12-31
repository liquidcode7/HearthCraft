package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json
import kotlin.random.Random

/** Everything about going out to gather and explore, from land.json. */
@Serializable
data class Land(
    val id: String,
    val name: String,
    val roadMinutes: Int = 0,       // how long the Road takes from the land before this one
    val opensWith: String = "",     // what has to be done before the Road is open this far
    val teaches: List<String> = emptyList(),    // the dishes they learn on the way here
    val partsOfDay: List<String>,   // the player can make one stop in each
    val minutesPerStop: Int,        // somewhere new
    val quickestStop: Int,          // somewhere they know as well as anyone can
    val tripsPerMinuteSaved: Int,
    val haul: Int,                  // how many of the thing they went for, or how many things exploring turns up
    val surprises: Int,             // other things a stop brings home besides
    val clippingChance: Int,        // out of 100, for each stop at gathering level 1
    val clippingChancePerLevel: Int,
    val clippingMostChance: Int,
    val addInChance: Int,           // out of 100, for each stop at a place with an add-in, once there's a shelf for them
    val sightChance: Int,           // out of 100, for each stop, wherever it is
    val startingPlaces: List<String>,
    val places: List<Place>,
    val directions: List<Direction>,
    val sights: List<Sight>,
    val closed: List<ClosedPlace>,
    val stills: List<HomeBuild> = emptyList(),  // what they brew at the camp, one for each draught, once someone has shown them how
    val builds: List<HomeBuild> = emptyList(),  // what can be fixed up at the inn. Bree's are in house.json
    val bedsNeed: String = "",      // what has to be done before they can buy beds here. The first one is always free
    val bedsNote: String = "",      // what the garden says until then
    val bedPrices: List<Int>? = null,   // for each bed after the first, where they aren't garden.json's
    val hidden: List<HiddenPlace> = emptyList(),
    val passings: List<Passing> = emptyList(),
    val leafGround: LeafGround? = null,         // where pipe-weed could grow, once the soil is mended. Bree has good beds already
    val home: MapPoint,             // the house or the camp, where every day out starts and ends
    val coins: Int = 0,             // how much gold turns up on the road at once, for someone with the eye for it
    @Transient val perks: Perks = Perks()   // what the player's skills change here. See [with]
) {
    /** For the middle of a sentence. */
    val nameInText: String get() = name.replaceFirst("The ", "the ")

    fun has(stopId: String): Boolean = nameOf(stopId) != null

    /** What the player calls somewhere a day can stop. */
    fun nameOf(stopId: String): String? = places.find { it.id == stopId }?.name ?: directions.find { it.id == stopId }?.name ?: hidden.find { it.id == stopId }?.name
}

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
    val finds: List<String>,        // a place's id, or empty for a trip that only gets further out
    val x: Float,                   // where it is on the map, from 0 at the left to 1 at the right
    val y: Float                    // and from 0 at the top to 1 at the bottom
)

/** Being struck by the beauty of Middle-earth, very rarely. [line] says what it stirred in them. It gives the company new strength. */
@Serializable
data class Sight(val id: String, val name: String, val line: String, val picture: String)

/** Something that happens on the way home from a day out, once, after [after] is done. [id] counts as done from then on, and [opens] says what that gives them. */
@Serializable
data class Passing(val id: String, val after: String, val title: String, val words: String, val opens: String)

fun Land.passingNow(done: Set<String>): Passing? = passings.find { it.after in done && it.id !in done }

/**
 * Somewhere drawn on the map that nobody can go in yet. If [opensWith] is a fight, winning it opens the door, and [openNote]
 * takes over. They can be given something at the door before that: [gives] is what they've learned once they take it.
 */
@Serializable
data class ClosedPlace(
    val id: String, val name: String, val note: String, val x: Float, val y: Float, val opensWith: String = "", val openNote: String = "",
    val gives: String = "", val giveButton: String = "",
    val until: String = ""      // it comes off the map once this is done, because there's a fight there now
)

@Serializable
data class Place(
    val id: String,
    val name: String,
    val note: String,
    val ingredientIds: List<String>,    // everything that grows or lives here
    val lines: List<String>,        // what the player learns here, one line a trip
    val x: Float,
    val y: Float,
    val addInId: String = "",       // the rare thing that turns up here
    val leafId: String = "",        // the pipe-weed growing wild here
    val teaches: String = "",       // the dish they learn when they find it
    val opensWith: String = ""      // the win or errand that opens it. Exploring never finds it
)

/**
 * One stop in a day out: a place and what they went there for, or a direction to explore.
 * At a place, an empty [goingFor] means a bit of everything there.
 * [chosen] is the surprises they picked themselves, for someone with the skill.
 * [minutes] is settled when they set out. It's 0 in a day saved by an older version.
 * [part] is which of the land's parts of the day it is, from 0, or -1 in a day saved before anything needed it.
 */
@Serializable
data class Stop(val placeId: String, val goingFor: String = "", val minutes: Int = 0, val chosen: List<String> = emptyList(), val part: Int = -1)

// A day out saved by an older version can still have weather in it, which is gone now.
private val savedStops = Json { ignoreUnknownKeys = true }

/** The stops of a day out, as they were saved when it began. */
fun stopsOf(outing: GatheringSession): List<Stop> = savedStops.decodeFromString(outing.stopsJson)

data class Find(val ingredientId: String, val quantity: Int)

/** What the player knows of the land: a page for each place they've been, and how far they've explored each way. */
data class Travels(
    val pages: Map<String, FieldNote> = emptyMap(),
    val explored: Map<String, Int> = emptyMap(),
    val clippings: Set<String> = emptySet()
)

/** What a day out comes to: what was carried home, what was discovered, what the player knows now, and anything beautiful they saw. */
data class DayOut(val finds: List<Find>, val discovered: List<String>, val travels: Travels, val sightId: String? = null)

/** The page as it reads once the player is home. */
fun afterTrip(place: Place, note: FieldNote?): FieldNote {
    val page = note ?: FieldNote(place.id)
    return page.copy(trips = page.trips + 1)
}

fun linesLearned(place: Place, note: FieldNote?): List<String> = place.lines.take(note?.trips ?: 0)

/** How long a stop takes. The better they know a place, the quicker it goes. Exploring has no page, so it never gets quicker. */
fun stopMinutes(land: Land, note: FieldNote?): Int =
    (land.minutesPerStop - (note?.trips ?: 0) / land.tripsPerMinuteSaved).coerceAtLeast(land.quickestStop)

/** How many more trips until a place gets a minute quicker, or null when it's as quick as it gets. */
fun tripsUntilQuicker(land: Land, note: FieldNote?): Int? =
    if (stopMinutes(land, note) == land.quickestStop) null
    else land.tripsPerMinuteSaved - (note?.trips ?: 0) % land.tripsPerMinuteSaved

fun dayLengthMs(stops: List<Stop>): Long = stops.sumOf { it.minutes } * 60_000L

internal fun Land.foundBy(explored: Map<String, Int>): Set<String> =
    directions.flatMap { it.finds.take(explored[it.id] ?: 0) }.toSet()

/**
 * The places the player can go to: the ones they started with, any they've found, and any a win or an errand opened.
 * [explored] counts trips each way, and has the id of each place that was opened.
 */
fun knownPlaces(land: Land, explored: Map<String, Int>): List<Place> {
    val found = land.foundBy(explored)
    return land.places.filter { it.id in land.startingPlaces || it.id in found || it.id in explored }
}

/** The add-ins that turn up somewhere in this land. */
val Land.addInsHere: List<String> get() = places.map { it.addInId }.filter { it.isNotEmpty() }.distinct()

/** The add-ins a day out turned up, one chance a stop. Finding two of one, or any at all where there usually aren't, takes skill. */
fun addInsFound(land: Land, stops: List<Stop>, random: Random = Random.Default): List<String> {
    fun happens(chance: Int) = random.nextInt(100) < chance
    val found = stops.mapNotNull { stop -> land.places.find { it.id == stop.placeId } }.mapNotNull { place ->
        if (place.addInId.isEmpty()) land.addInsHere.random(random).takeIf { happens(land.perks[Perk.ODD_CORNERS]) }
        else place.addInId.takeIf { happens(land.addInChance) }
    }
    val isWholeDay = stops.size >= land.partsOfDay.size
    val last = if (found.isEmpty() && isWholeDay && happens(land.perks[Perk.NOT_EMPTY_HANDED])) listOf(land.addInsHere.random(random)) else emptyList()
    return (found + last).flatMap { id -> if (happens(land.perks[Perk.ADD_IN_PAIR])) listOf(id, id) else listOf(id) }
}

/** The gold a day out turned up. */
fun coinsFound(land: Land, stops: List<Stop>, random: Random = Random.Default): Int =
    stops.count { random.nextInt(100) < land.perks[Perk.COINS] } * land.coins

/** The pipe-weed a day out turned up. Each new leaf is as rare as a clipping, and is only found once. */
fun leavesFound(land: Land, stops: List<Stop>, known: Set<String>, gatheringLevel: Int, random: Random = Random.Default): Set<String> =
    stops.mapNotNull { stop -> land.places.find { it.id == stop.placeId }?.leafId?.ifEmpty { null } }
        .filter { it !in known && random.nextInt(100) < clippingChance(land, gatheringLevel) }.toSet()

fun hasMore(direction: Direction, explored: Map<String, Int>): Boolean =
    (explored[direction.id] ?: 0) < direction.finds.size

/** The chance, out of 100, that a stop brings home a clipping of something they can't grow yet. */
fun clippingChance(land: Land, gatheringLevel: Int): Int =
    (land.clippingChance + (gatheringLevel - 1) * land.clippingChancePerLevel).coerceAtMost(land.clippingMostChance)

/**
 * Walks the stops in order, so a place found in the morning is known by noon.
 * Only plants in [canClip] ever give a clipping, and a better gatherer finds more of them.
 */
fun dayOut(land: Land, stops: List<Stop>, before: Travels, canClip: Set<String>, gatheringLevel: Int, random: Random = Random.Default): DayOut {
    val chance = clippingChance(land, gatheringLevel)
    val end = stops.fold(DayOut(emptyList(), emptyList(), before)) { day, stop ->
        val direction = land.directions.find { it.id == stop.placeId }
        if (land.hidden.any { it.id == stop.placeId }) return@fold day      // something happens there, but nothing grows
        val after = if (direction != null) explore(land, direction, day, random) else gather(land, stop, day, random)
        val carried = after.finds.drop(day.finds.size)
        lookForClipping(after, carried, canClip, chance, random)
    }
    val piles = end.finds.groupBy { it.ingredientId }.map { (id, same) -> Find(id, same.sumOf { it.quantity }) }
    return end.copy(finds = piles, sightId = lookAround(land, stops.size, random)?.id)
}

/** Every stop has the same small chance, wherever it is, so nobody can go looking for it. One a day at most. */
private fun lookAround(land: Land, stops: Int, random: Random): Sight? =
    if ((1..stops).any { random.nextInt(100) < land.sightChance }) land.sights.random(random) else null

/** A clipping only comes from what they carried home, so the more they have of a plant, the likelier it's that one. */
private fun lookForClipping(day: DayOut, carried: List<Find>, canClip: Set<String>, chance: Int, random: Random): DayOut {
    val newPlants = carried.filter { it.ingredientId in canClip && it.ingredientId !in day.travels.clippings }
        .flatMap { find -> List(find.quantity) { find.ingredientId } }
    if (newPlants.isEmpty() || random.nextInt(100) >= chance) return day
    return day.copy(travels = day.travels.copy(clippings = day.travels.clippings + newPlants.random(random)))
}

private fun explore(land: Land, direction: Direction, day: DayOut, random: Random): DayOut {
    val explored = day.travels.explored
    val found = direction.finds.getOrNull(explored[direction.id] ?: 0)
    return DayOut(
        finds = day.finds + List(land.haul) { Find(direction.brings.random(random), 1) },
        discovered = if (found.isNullOrEmpty()) day.discovered else day.discovered + found,
        travels = if (found == null) day.travels else day.travels.copy(explored = explored.plusOne(direction.id))
    )
}

/** As much as any other stop, shared out as evenly as it goes. Luck picks what they get one more of. */
private fun aBitOfEverything(land: Land, place: Place, random: Random): List<Find> {
    val order = place.ingredientIds.shuffled(random)
    return List(land.haul + land.surprises) { Find(order[it % order.size], 1) }
}

private fun gather(land: Land, stop: Stop, day: DayOut, random: Random): DayOut {
    val place = land.places.find { it.id == stop.placeId } ?: return day    // an update took it away while they were out
    val travels = day.travels
    val others = place.ingredientIds - stop.goingFor
    val carried = if (stop.goingFor.isEmpty()) aBitOfEverything(land, place, random)
        else {
            val chosen = stop.chosen.filter { it in others }.take(land.surprises)
            listOf(Find(stop.goingFor, land.haul)) + chosen.map { Find(it, 1) } + List(land.surprises - chosen.size) { Find(others.random(random), 1) }
        }
    return day.copy(
        finds = day.finds + carried,
        travels = travels.copy(pages = travels.pages + (place.id to afterTrip(place, travels.pages[place.id])))
    )
}
