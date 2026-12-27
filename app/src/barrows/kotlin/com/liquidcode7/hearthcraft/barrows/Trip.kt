package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.atTheFire
import com.liquidcode7.hearthcraft.engine.manaAtTheFire

const val MOST_POULTICES = 3
const val MOST_SPARES = 4

/** What someone can eat. An athelas meal raises nothing, and lets them hurt the dead. */
data class Meal(val name: String, val recipe: Recipe, val hasAthelas: Boolean = false) {
    fun plate(grade: Grade) = Plate(if (hasAthelas) emptyList() else recipe.boosts, recipe.points, grade, hasAthelas)
}

/** The four dishes, then the athelas meal. Every dish is the same once it's treated, so there's only one of those. */
fun mealsFrom(recipes: List<Recipe>): List<Meal> {
    val dishes = recipes.filter { it.points.isNotEmpty() }
    return dishes.map { Meal(it.name, it) } + Meal("Athelas meal", dishes.first(), hasAthelas = true)
}

/** What the tester picks before setting out. */
data class Setup(
    val level: Int = 8,
    val grade: Grade = Grade.FINE,
    val fighterBuild: String = "ranged",
    val hasPipeWeed: Boolean = true,
    val poultices: Int = MOST_POULTICES,
    val spares: List<Meal> = emptyList()
)

/**
 * The company before a barrow. Changes made at a fire wait in [giving] and [mending] until they go in, so they can be taken back.
 * [barrow] counts from 0. Before the first one, the meals are a free choice.
 */
data class Trip(
    val conditions: Map<String, Condition>,
    val barrow: Int = 0,
    val eaten: Map<String, Meal> = emptyMap(),
    val giving: Map<String, Meal> = emptyMap(),
    val mending: Set<String> = emptySet(),
    val otherWay: Set<String> = emptySet(),     // whoever is fighting in their other stance
    val mana: Float = 1f,
    val poultices: Int = 0,
    val spares: List<Meal> = emptyList()
) {
    private val isSettingOut get() = barrow == 0

    fun mealOf(id: String): Meal? = giving[id] ?: eaten[id]
    fun conditionOf(id: String): Condition = if (id in mending) Condition() else conditions.getValue(id)
    val going: List<String> get() = conditions.keys.filter { !conditionOf(it).isOut }
    val poulticesLeft: Int get() = poultices - mending.size
    val sparesLeft: List<Meal> get() = if (isSettingOut) spares else giving.values.fold(spares) { left, meal -> left - meal }

    /** Null puts back what they had. */
    fun give(id: String, meal: Meal?): Trip = when {
        meal == null -> copy(giving = giving - id)
        isSettingOut -> copy(giving = giving + (id to meal))
        else -> copy(giving = giving - id).let { if (meal in it.sparesLeft) it.copy(giving = it.giving + (id to meal)) else this }
    }

    fun mend(id: String): Trip = when {
        id in mending -> copy(mending = mending - id, giving = if (conditions.getValue(id).isOut) giving - id else giving)
        poulticesLeft > 0 && conditions.getValue(id) != Condition() -> copy(mending = mending + id)
        else -> this
    }

    fun changeStance(id: String): Trip = copy(otherWay = if (id in otherWay) otherWay - id else otherWay + id)

    /** After a win and a rest at the fire. */
    fun after(fight: EncounterResult): Trip = copy(
        conditions = atTheFire(conditions.mapValues { conditionOf(it.key) }, fight),
        barrow = barrow + 1,
        eaten = eaten + giving,
        giving = emptyMap(),
        mending = emptySet(),
        mana = manaAtTheFire(fight.manaLeft),
        poultices = poulticesLeft,
        spares = sparesLeft
    )
}
