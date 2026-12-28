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
    val opensFight: String = ""
)

/** The household with every errand that's come up since, as long as there's room for it. */
fun Household.askedNow(errands: List<Errand>, visitsToTrust: Int): Household {
    val open = asked - helped
    val waiting = errands.filter { it.id !in open && it.id !in helped && it.comesUp(this, visitsToTrust) }
    return copy(asked = open + waiting.take(MOST_ERRANDS - open.size).map { it.id })
}

private fun Errand.comesUp(home: Household, visitsToTrust: Int): Boolean =
    home.done.containsAll(comesAfter) && (!isGuest || (home.visits[who] ?: 0) >= visitsToTrust)

fun Errand.takes(dishId: String, grade: Int, given: List<String>): Boolean =
    given.size < meals && grade >= minGrade.ordinal && !(mustDiffer && dishId in given)
