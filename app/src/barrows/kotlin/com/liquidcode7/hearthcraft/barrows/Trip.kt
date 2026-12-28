package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.FightRules
import com.liquidcode7.hearthcraft.engine.Leaf
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.atTheFire

private const val WOUND_COST = 0.05f            // how much weaker each wound makes someone

private const val LIGHTNING_LIKELIER = 2f     // the same as for answering a Dark Hour, so it's seen often enough to hope for

/** How someone fights. Only the Fighter can make openings. */
enum class Stance { USUAL, OTHER, OPENINGS }

/** What the tester picks before setting out. */
data class Setup(val level: Int = 8, val grade: Grade = Grade.FINE, val fighterBuild: String = "ranged")

fun dishesFrom(recipes: List<Recipe>): List<Recipe> = recipes.filter { it.points.isNotEmpty() }

/**
 * The company before a barrow, which is counted from 0. A meal lasts until they eat another, at home or at a campfire.
 * [warmed] is settled before they leave and lasts the whole trip.
 * [stances] and [leaves] are for the next fight, and stay the same until they're changed.
 */
data class Trip(
    val conditions: Map<String, Condition>,
    val barrow: Int = 0,
    val meals: Map<String, Recipe> = emptyMap(),
    val warmed: Set<String> = emptySet(),       // whoever drank the warming draught
    val stances: Map<String, Stance> = emptyMap(),
    val leaves: Map<String, Leaf> = emptyMap()
) {
    val hasLeft: Boolean get() = barrow > 0
    val going: List<String> get() = conditions.filterValues { !it.isOut }.keys.toList()
    fun stanceOf(id: String): Stance = stances[id] ?: Stance.USUAL

    val rules: FightRules get() = FightRules(woundCost = WOUND_COST, hasSoonerDarkHours = true, lightningLikelier = LIGHTNING_LIKELIER)

    fun feed(id: String, dish: Recipe): Trip = copy(meals = meals + (id to dish))
    fun warm(id: String, isWarm: Boolean): Trip = if (hasLeft) this else copy(warmed = if (isWarm) warmed + id else warmed - id)
    fun fight(id: String, stance: Stance): Trip = copy(stances = stances + (id to stance))

    /** Null puts the pipe away. */
    fun smoke(id: String, leaf: Leaf?): Trip = copy(leaves = if (leaf == null) leaves - id else leaves + (id to leaf))

    /** Someone as they go in. Their meal is already counted. */
    fun ready(member: MemberInput): MemberInput {
        val was = conditions.getValue(member.id)
        val stance = stanceOf(member.id)
        return member.copy(
            otherStance = stance == Stance.OTHER,
            makesOpenings = stance == Stance.OPENINGS,
            startHealth = was.health,
            startWounds = was.wounds,
            warmth = if (member.id in warmed) 1f else 0f,
            leaf = leaves[member.id]
        )
    }

    /** After a win and a rest at the campfire. They fight the same way and smoke the same leaf until they're told otherwise. */
    fun after(fight: EncounterResult): Trip = copy(conditions = atTheFire(conditions, fight, leaves), barrow = barrow + 1)
}
