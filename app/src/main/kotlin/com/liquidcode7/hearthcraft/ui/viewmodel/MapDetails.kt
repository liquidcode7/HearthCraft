package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.lit
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.wantsMeal
import com.liquidcode7.hearthcraft.data.model.openHidden
import com.liquidcode7.hearthcraft.data.model.HiddenPlace
import com.liquidcode7.hearthcraft.data.model.doorOf
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.Leaf
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.ClosedPlace
import com.liquidcode7.hearthcraft.data.model.Direction
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.hasMore
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.stopMinutes
import com.liquidcode7.hearthcraft.data.model.tripsUntilQuicker

/** Something on the map to tap. [isWanted] makes it stand out, because the player is looking for something. */
sealed interface MapSpot {
    val id: String
    val name: String
    val x: Float
    val y: Float
    val isWanted: Boolean get() = false
    val isLocked: Boolean get() = false
    val note: String? get() = null      // a second line under the name
}

/** What the map for gathering has on it. */
sealed interface GatherSpot : MapSpot

/** What the map for fighting has on it. */
sealed interface MissionSpot : MapSpot

/** A place to gather. */
data class KnownSpot(
    val place: Place,
    val targets: List<TargetDetail>,
    val lines: List<String>,
    val minutes: Int,               // what a stop here takes now
    val tripsUntilQuicker: Int?,    // null when it can't get any quicker
    override val isWanted: Boolean
) : GatherSpot {
    override val id get() = place.id
    override val name get() = place.name
    override val x get() = place.x
    override val y get() = place.y
    val hasMoreToLearn get() = lines.size < place.lines.size
}

/** Somewhere nothing grows and something happens. [meal] is what they'd leave there, for one that takes a meal. */
data class HiddenSpot(val place: HiddenPlace, val wantsMeal: Boolean, val meal: PreparedFoodDetail?, val canLight: Boolean = false) : GatherSpot {
    override val id get() = place.id
    override val name get() = place.name
    override val x get() = place.x
    override val y get() = place.y
}

/** The hidden places they've been told of or found. The plainest meal to spare is the one that goes. */
fun hiddenSpots(land: Land, state: PlayerState, spare: List<PreparedFoodDetail>): List<HiddenSpot> =
    openHidden(land, state).map { HiddenSpot(it, it.wantsMeal(state.home), spare.minByOrNull { meal -> meal.grade }, canLight = it.lit(land, state.home) != null) }

/** Mist, with something behind it. */
data class MistySpot(val way: Direction, val tripsLeft: Int, val isPartway: Boolean, override val isWanted: Boolean) : GatherSpot {
    override val id get() = way.id
    override val name get() = way.name
    override val x get() = way.x
    override val y get() = way.y
}

/** A fight. It's locked until the company reaches its level. */
data class FightSpot(val fight: EncounterDetail) : MissionSpot {
    override val id get() = fight.encounterId
    override val name get() = if (fight.approach.isEmpty()) fight.name else fight.region
    override val x get() = fight.at.x
    override val y get() = fight.at.y
    override val isLocked get() = !fight.isUnlocked
    override val note get() = "Level ${fight.recLevel}"
}

/** Somewhere to look at, not to fight. An inn has a page of its own, so both maps lead there. It may open later, and [hasGift] says there's something to take at the door. */
data class ClosedSpot(val place: ClosedPlace, val isOpen: Boolean = false, val hasGift: Boolean = false, val isInn: Boolean = false) : MissionSpot, GatherSpot {
    override val isLocked get() = !isInn && !isOpen && !hasGift
    override val id get() = place.id
    override val name get() = place.name
    override val x get() = place.x
    override val y get() = place.y
}

/** Everything on the gathering map. If nobody knows where [wanted] is yet, all the mist stands out. */
fun mapSpots(land: Land, explored: Map<String, Int>, pages: Map<String, FieldNote>, wanted: String?, ingredientName: (String) -> String): List<GatherSpot> {
    val known = knownPlaces(land, explored)
    val isLost = wanted != null && known.none { wanted in it.ingredientIds }
    val places = known.map { place ->
        val page = pages[place.id]
        KnownSpot(
            place = place,
            targets = place.ingredientIds.map { TargetDetail(it, ingredientName(it)) },
            lines = linesLearned(place, page),
            minutes = stopMinutes(land, page),
            tripsUntilQuicker = tripsUntilQuicker(land, page),
            isWanted = wanted in place.ingredientIds
        )
    }
    return places + mistySpots(land, explored, isLost)
}

fun missionSpots(land: Land, fights: List<EncounterDetail>, done: Set<String>, inn: Inn? = null): List<MissionSpot> =
    fights.filter { it.landId == land.id && !it.isDeeper && (it.needs.isEmpty() || it.needs in done) }.map(::FightSpot) + land.closed.filter { it.until.isEmpty() || it.until !in done }.map { it.spot(done, inn) }

/** The inn, for the map they gather on. The Pony is in Bree itself, so it has no mark. */
fun innSpot(land: Land, inn: Inn, done: Set<String>): ClosedSpot? = inn.doorOf(land)?.spot(done, inn)

private fun ClosedPlace.spot(done: Set<String>, inn: Inn?) =
    ClosedSpot(this, isOpen = opensWith in done, hasGift = gives.isNotEmpty() && gives !in done, isInn = id == inn?.id)

/** Every way that still has something to find. */
fun mistySpots(land: Land, explored: Map<String, Int>, isLost: Boolean): List<MistySpot> =
    land.directions.filter { hasMore(it, explored) }.map { way ->
        val trips = explored[way.id] ?: 0
        MistySpot(way, tripsLeft = way.finds.size - trips, isPartway = trips > 0, isWanted = isLost)
    }

/** What this many parts of a day at one place bring home, before luck decides which surprises. */
data class HaulDetail(val wanted: Int, val surprises: Int) {
    val total: Int get() = wanted + surprises
}

fun haulFor(land: Land, parts: Int): HaulDetail = HaulDetail(wanted = land.haul * parts, surprises = land.surprises * parts)

/** Clippings the player doesn't have yet, a leaf they haven't found, and the add-in that turns up there. [wanted] is the plants the inn needs a cutting of. */
fun stillToFind(spot: KnownSpot, cuttings: Set<String>, ingredients: List<Ingredient>, addIns: List<AddIn>, wildLeaf: Leaf?, wanted: Set<String> = emptySet()): List<String> {
    val clippings = ingredients.filter { (it.cultivatable || it.id in wanted) && it.id in spot.place.ingredientIds && it.id !in cuttings }.map { "A clipping of ${it.name.lowercase()}" }
    val rare = addIns.filter { it.id == spot.place.addInId }.map { "${it.name}, now and then" }
    return clippings + rare + listOfNotNull(wildLeaf?.let { "${it.name}, growing wild" })
}
