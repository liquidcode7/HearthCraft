package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.Condition
import kotlinx.serialization.Serializable

/** What opens the still-room. */
const val BEATEN_BY_COLD = "beaten_by_cold"

/** A meal someone has had. It lasts until they eat another, or they're home. [addInId] is what else was in it, one thing or two together. */
@Serializable
data class Eaten(val dishId: String, val grade: Int, val addInId: String = "")

/** Somewhere with several fights in it, from when they leave until they're home. [next] is the fight they're in, or the one after the campfire. */
@Serializable
data class Trip(
    val next: String,
    val conditions: Map<String, Condition>,         // everyone who left, by member
    val meals: Map<String, Eaten> = emptyMap(),
    val warmed: Set<String> = emptySet(),           // only in old saves: whoever had a warming draught
    val drunk: Map<String, String> = emptyMap(),    // the draught each of them had before they left
    val skills: Map<String, Set<String>> = emptyMap()   // what each of them had chosen in the last fight
) {
    /** Everyone who can still go on. */
    val going: Set<String> get() = conditions.filterValues { !it.isOut }.keys
}

fun Encounter.hasCampfire(): Boolean = deeper.isNotEmpty()

/** Once they've left: what they took is gone, and a trip has begun or gone on. */
fun Household.setOut(fight: Encounter, prepared: Preparation): Household {
    val isTrip = trip != null || fight.hasCampfire()
    return eaten(prepared.newExtras).copy(
        brewed = prepared.newDrinks.values.fold(brewed) { shelf, id -> shelf.plus(id, -1) },
        drinks = emptyMap(),
        trip = if (!isTrip) null else Trip(
            next = fight.id,
            conditions = trip?.conditions.orEmpty() + prepared.conditions,
            meals = trip?.meals.orEmpty() + prepared.meals,
            drunk = prepared.drunk,
            skills = prepared.skills
        )
    )
}

/** After a fight. A win goes on to the next campfire if there is one, and anything else ends the trip. */
fun Household.cameThrough(fight: Encounter, isWon: Boolean, afterRest: Map<String, Condition>, wereCold: Boolean): Household = copy(
    trip = if (isWon && fight.hasCampfire()) trip?.copy(next = fight.deeper, conditions = afterRest) else null,
    learned = learned + setOfNotNull(BEATEN_BY_COLD.takeIf { !isWon && wereCold }, fight.lessonFor(done)?.id)
)
