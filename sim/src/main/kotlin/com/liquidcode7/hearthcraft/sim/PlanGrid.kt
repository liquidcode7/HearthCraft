package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES

/** One thing a plate can do, and every dish that does it. */
data class GridChoice(val label: String, val dishes: List<String>)

data class PlanResult(val food: Map<String, Meal>, val summary: Summary)

/** The different plates the kitchen can offer. Dishes with the same bonuses give the same fight. */
fun gridChoices(data: GameData, fightId: String): List<GridChoice> = findFight(data, fightId).let { fight ->
    dishesFor(data, fight.bandId)
        .filter { it.boosts.isNotEmpty() && it.landId == fight.landId }     // the food that grows where the fight is
        .groupBy { it.boosts to it.points }
        .map { (effect, dishes) ->
            GridChoice(effect.first.joinToString(", ") { STAT_NAMES[it] ?: it }, dishes.map { it.id })
        }
}

/** Tries every way of handing out the choices, best win rate first. */
fun planGrid(data: GameData, setup: FightSetup, grade: Grade, fights: Int, seed: Long): List<PlanResult> {
    val bandId = findFight(data, setup.fightId).bandId
    val meals = gridChoices(data, setup.fightId).map { Meal(it.dishes.first(), grade) }
    if (meals.isEmpty()) throw BadSetup("There are no dishes for this band.")
    val eaters = rolesIn(data, bandId).filter { it !in setup.missing }
    val plans = eaters.fold(listOf(emptyMap<String, Meal>())) { plansSoFar, role ->
        plansSoFar.flatMap { plan -> meals.map { plan + (role to it) } }
    }
    return plans
        .map { PlanResult(it, runMany(prepare(data, setup.copy(food = it)), fights, seed)) }
        .sortedWith(compareByDescending<PlanResult> { it.summary.wins }.thenBy { it.summary.avgHealthLeftPct ?: 0f })
}
