package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.ClosedPlace
import com.liquidcode7.hearthcraft.data.model.Direction
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.Sight
import com.liquidcode7.hearthcraft.data.model.hasMore
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.sightsSeen

/** Something on the map to tap. [isWanted] makes it stand out, because the player is looking for something. */
sealed interface MapSpot {
    val id: String
    val name: String
    val x: Float
    val y: Float
    val isWanted: Boolean get() = false
}

/** A place to gather. [bestWeather] is null until they've learned it. */
data class KnownSpot(
    val place: Place,
    val targets: List<TargetDetail>,
    val bestWeather: String?,
    val lines: List<String>,
    override val isWanted: Boolean
) : MapSpot {
    override val id get() = place.id
    override val name get() = place.name
    override val x get() = place.x
    override val y get() = place.y
    val hasMoreToLearn get() = lines.size < place.lines.size
}

/** Mist, with something behind it. */
data class MistySpot(val way: Direction, val tripsLeft: Int, val isPartway: Boolean, override val isWanted: Boolean) : MapSpot {
    override val id get() = way.id
    override val name get() = way.name
    override val x get() = way.x
    override val y get() = way.y
}

data class SightSpot(val sight: Sight) : MapSpot {
    override val id get() = sight.id
    override val name get() = sight.name
    override val x get() = sight.x
    override val y get() = sight.y
}

data class ClosedSpot(val place: ClosedPlace) : MapSpot {
    override val id get() = place.id
    override val name get() = place.name
    override val x get() = place.x
    override val y get() = place.y
}

/** Everything on the map. If nobody knows where [wanted] is yet, all the mist stands out. */
fun mapSpots(land: Land, explored: Map<String, Int>, pages: Map<String, FieldNote>, wanted: String?, ingredientName: (String) -> String): List<MapSpot> {
    val known = knownPlaces(land, explored)
    val isLost = wanted != null && known.none { wanted in it.ingredientIds }
    val places = known.map { place ->
        val page = pages[place.id]
        KnownSpot(
            place = place,
            targets = place.ingredientIds.map { TargetDetail(it, ingredientName(it)) },
            bestWeather = place.bestWeather.takeIf { isBestWeatherKnown(page) },
            lines = linesLearned(place, page),
            isWanted = wanted in place.ingredientIds
        )
    }
    return places + mistySpots(land, explored, isLost) + sightsSeen(land, explored).map(::SightSpot) + land.closed.map(::ClosedSpot)
}

/** Every way that still has something to find. */
fun mistySpots(land: Land, explored: Map<String, Int>, isLost: Boolean): List<MistySpot> =
    land.directions.filter { hasMore(it, explored) }.map { way ->
        val trips = explored[way.id] ?: 0
        MistySpot(way, tripsLeft = way.finds.size - trips, isPartway = trips > 0, isWanted = isLost)
    }

/** What a trip brings home, before luck decides which surprises. */
data class HaulDetail(val wanted: Int, val surprises: Int)

/** Only counts the best weather once the player knows it, so this never gives it away. */
fun haulFor(land: Land, spot: KnownSpot, weathers: List<String>): HaulDetail = HaulDetail(
    wanted = land.haul * weathers.size,
    surprises = land.surprises * weathers.size + land.bestWeatherSurprises * weathers.count { it == spot.bestWeather }
)
