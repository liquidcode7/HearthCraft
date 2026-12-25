package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade

/** One thing a plate can do, and every dish that does it. */
data class GridChoice(val label: String, val dishes: List<String>)

data class PlanResult(val food: Map<String, Meal>, val summary: Summary)

private val STAT_NAMES = mapOf("mig" to "Might", "agi" to "Agility", "vit" to "Vitality", "wil" to "Will")

/** The different plates one tier can offer. Dishes with the same bonuses give the same fight. */
fun gridChoices(data: GameData, bandId: String, tier: Int): List<GridChoice> =
    dishesFor(data, bandId)
        .filter { it.tier == tier && it.primaryStat != null && it.primaryBoost > 0 }
        .groupBy { listOf(it.primaryStat to it.primaryBoost, it.secondaryStat to it.secondaryBoost) }
        .map { (bonuses, dishes) ->
            val label = bonuses.filter { (stat, _) -> stat != null }
                .joinToString(", ") { (stat, boost) -> "${STAT_NAMES[stat] ?: stat} +$boost" }
            GridChoice(label, dishes.map { it.id })
        }

/** Tries every way of handing out the choices, best win rate first. */
fun planGrid(data: GameData, setup: FightSetup, tier: Int, grade: Grade, fights: Int, seed: Long): List<PlanResult> {
    val bandId = findFight(data, setup.fightId).bandId
    val meals = gridChoices(data, bandId, tier).map { Meal(it.dishes.first(), grade) }
    if (meals.isEmpty()) throw BadSetup("There are no tier $tier dishes for this band.")
    val eaters = rolesIn(data, bandId).filter { it !in setup.missing }
    val plans = eaters.fold(listOf(emptyMap<String, Meal>())) { plansSoFar, role ->
        plansSoFar.flatMap { plan -> meals.map { plan + (role to it) } }
    }
    return plans
        .map { PlanResult(it, runMany(prepare(data, setup.copy(food = it)), fights, seed)) }
        .sortedWith(compareByDescending<PlanResult> { it.summary.wins }.thenBy { it.summary.avgHealthLeftPct ?: 0f })
}
