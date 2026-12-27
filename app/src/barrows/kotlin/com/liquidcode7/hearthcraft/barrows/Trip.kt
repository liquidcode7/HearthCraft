package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.Plate
import com.liquidcode7.hearthcraft.engine.atTheFire
import com.liquidcode7.hearthcraft.engine.manaAtTheFire

const val MOST_POULTICES = 3
const val MOST_OF_EACH_MEAL = 3

/** What someone can eat. An athelas meal raises nothing, and lets them hurt the dead. */
data class Meal(val name: String, val recipe: Recipe, val hasAthelas: Boolean = false) {
    fun plate(grade: Grade) = Plate(if (hasAthelas) emptyList() else recipe.boosts, recipe.points, grade, hasAthelas)
}

/** The four dishes, then the athelas meal. Every dish is the same once it's treated, so there's only one of those. */
fun mealsFrom(recipes: List<Recipe>): List<Meal> {
    val dishes = recipes.filter { it.points.isNotEmpty() }
    return dishes.map { Meal(it.name, it) } + Meal("Athelas meal", dishes.first(), hasAthelas = true)
}

/** One pipe at each fire, for the next barrow. Tested so that none of the three is always the best. */
enum class Leaf { MANA, HEALING, INSPIRATION }

private const val LEAF_RESTORES = 0.5f          // of the mana the Keeper is still missing
private const val LEAF_HEALS = 1.2f             // times as much, for the same mana
private const val LEAF_INSPIRES = 2f            // times likelier

/** What the tester picks before setting out. */
data class Setup(
    val level: Int = 8,
    val grade: Grade = Grade.FINE,
    val fighterBuild: String = "ranged",
    val poultices: Int = MOST_POULTICES,
    val pack: Map<Meal, Int> = emptyMap()
)

/**
 * The company before a barrow. Changes wait in [giving], [mending] and [leaf] until they go in, so they can be taken back.
 * [barrow] counts from 0. Every meal comes out of the [pack], the first ones too.
 */
data class Trip(
    val conditions: Map<String, Condition>,
    val barrow: Int = 0,
    val eaten: Map<String, Meal> = emptyMap(),
    val giving: Map<String, Meal> = emptyMap(),
    val mending: Set<String> = emptySet(),
    val otherWay: Set<String> = emptySet(),     // whoever is fighting in their other stance
    val leaf: Leaf? = null,
    val manaBeforePipe: Float = 1f,
    val poultices: Int = 0,
    val pack: Map<Meal, Int> = emptyMap()
) {
    fun mealOf(id: String): Meal? = giving[id] ?: eaten[id]
    fun conditionOf(id: String): Condition = if (id in mending) Condition() else conditions.getValue(id)
    val going: List<String> get() = conditions.keys.filter { !conditionOf(it).isOut }
    val poulticesLeft: Int get() = poultices - mending.size
    val packLeft: Map<Meal, Int> get() = pack.mapValues { (meal, count) -> count - giving.values.count { it == meal } }

    /** The Keeper's mana if this was what they smoked. */
    fun manaWith(leaf: Leaf?): Float = if (leaf == Leaf.MANA) manaBeforePipe + (1f - manaBeforePipe) * LEAF_RESTORES else manaBeforePipe
    val mana: Float get() = manaWith(leaf)
    val healing: Float get() = if (leaf == Leaf.HEALING) LEAF_HEALS else 1f
    val inspiration: Float get() = if (leaf == Leaf.INSPIRATION) LEAF_INSPIRES else 1f

    /** Null puts back what they had. */
    fun give(id: String, meal: Meal?): Trip {
        val without = copy(giving = giving - id)
        return when {
            meal == null -> without
            (without.packLeft[meal] ?: 0) > 0 -> without.copy(giving = without.giving + (id to meal))
            else -> this
        }
    }

    fun mend(id: String): Trip = when {
        id in mending -> copy(mending = mending - id, giving = if (conditions.getValue(id).isOut) giving - id else giving)
        poulticesLeft > 0 && conditions.getValue(id) != Condition() -> copy(mending = mending + id)
        else -> this
    }

    fun changeStance(id: String): Trip = copy(otherWay = if (id in otherWay) otherWay - id else otherWay + id)

    /** Picking the same one again puts the pipe away. */
    fun smoke(picked: Leaf): Trip = copy(leaf = picked.takeIf { it != leaf })

    /** After a win and a rest at the fire. */
    fun after(fight: EncounterResult): Trip = copy(
        conditions = atTheFire(conditions.mapValues { conditionOf(it.key) }, fight),
        barrow = barrow + 1,
        eaten = eaten + giving,
        giving = emptyMap(),
        mending = emptySet(),
        leaf = null,
        manaBeforePipe = manaAtTheFire(fight.manaLeft),
        poultices = poulticesLeft,
        pack = packLeft
    )
}
