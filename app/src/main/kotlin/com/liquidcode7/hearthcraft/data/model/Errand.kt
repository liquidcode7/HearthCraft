package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

// More than this at once and it starts to feel like a list of chores.
private const val MOST_ERRANDS = 3

/** The errand that gives the player tonight's supper to choose. */
const val SUPPER_SLATE = "butterbur"

/** Someone needs something, from errands.json. It wants meals, an ingredient or a win, and never runs out of time. */
@Serializable
data class Errand(
    val id: String,
    val title: String,
    val who: String,
    val story: String,
    val wants: String,
    val reward: String,
    val done: String,                       // what's said once it's finished
    val isGuest: Boolean = false,           // one of the Pony's guests, who only asks once they trust you
    val comesAfter: List<String> = emptyList(),
    val meals: Int = 0,
    val mustDiffer: Boolean = false,        // every meal has to be a different dish
    val minGrade: Grade = Grade.CRUDE,
    val ingredientId: String = "",
    val quantity: Int = 0,
    val fightId: String = "",
    val addIns: Map<String, Int> = emptyMap(),
    val yeastId: String = "",               // the yeast that comes with the reward
    val opensFight: String = "",
    val heat: List<String> = emptyList(),   // add-ins or ingredients, any one of which has to go in the meal
    val broughtIfStuck: String = "",        // the add-in someone brings when they have none of those
    val broughtWords: String = "",
    val opensBuild: String = "",            // what the reward is, when it's something to build
    val waiting: String = "",               // what's said once it has everything, and what the button says then
    val finishButton: String = ""
)

/** The household with every errand that's come up since, as long as there's room for it. */
fun Household.askedNow(errands: List<Errand>, visitsToTrust: Int): Household {
    val open = asked - helped
    val waiting = errands.filter { it.id !in open && it.id !in helped && it.comesUp(this, visitsToTrust) }
    return copy(asked = open + waiting.take(MOST_ERRANDS - open.size).map { it.id })
}

private fun Errand.comesUp(home: Household, visitsToTrust: Int): Boolean =
    home.done.containsAll(comesAfter) && (!isGuest || (home.visits[who] ?: 0) >= visitsToTrust)

/** What they get for it, or nothing to say when an old save has built it already. */
fun Errand.rewardFor(home: Household): String = if (opensBuild in home.built) "" else reward

fun Errand.takes(dishId: String, grade: Int, given: List<String>): Boolean =
    heat.isEmpty() && given.size < meals && grade >= minGrade.ordinal && !(mustDiffer && dishId in given)

/** The add-in to bring them when an errand can't be done without one, or null. [inPantry] is how much of an ingredient they have. */
fun stuckWithout(errands: List<Errand>, home: Household, inPantry: (String) -> Int): String? = errands.find { errand ->
    errand.heat.isNotEmpty() && errand.id in home.asked && home.given[errand.id].isNullOrEmpty() &&
        errand.heat.none { it in home.addIns || inPantry(it) > 0 }
}?.broughtIfStuck
