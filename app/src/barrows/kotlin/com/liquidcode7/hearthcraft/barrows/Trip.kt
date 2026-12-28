package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.FightRules
import com.liquidcode7.hearthcraft.engine.MemberInput
import com.liquidcode7.hearthcraft.engine.atTheFire

private const val WOUND_COST = 0.05f            // how much weaker each wound makes someone
private const val MENDS_PER_SEC = 0.01f / 30    // 1% every 10 seconds of watching, which is 30 of the fight
private const val HITS_HARDER = 1.2f
private const val INSPIRES = 2f

/** One before each fight, for the whole company. */
enum class Leaf { LONGBOTTOM, SOUTHERN_STAR, SOUTHLINCH }

/** How someone fights. Only the Fighter can make openings. */
enum class Stance { USUAL, OTHER, OPENINGS }

/** What the tester picks before setting out. */
data class Setup(val level: Int = 8, val grade: Grade = Grade.FINE, val fighterBuild: String = "ranged")

fun dishesFrom(recipes: List<Recipe>): List<Recipe> = recipes.filter { it.points.isNotEmpty() }

/**
 * The company before a barrow, which is counted from 0. [meals] and [warmed] are settled before they leave and last the whole trip.
 * [stances] and the [leaf] are for the next fight.
 */
data class Trip(
    val conditions: Map<String, Condition>,
    val barrow: Int = 0,
    val meals: Map<String, Recipe> = emptyMap(),
    val warmed: Set<String> = emptySet(),       // whoever drank the warming draught
    val stances: Map<String, Stance> = emptyMap(),
    val leaf: Leaf? = null
) {
    val hasLeft: Boolean get() = barrow > 0
    val going: List<String> get() = conditions.filterValues { !it.isOut }.keys.toList()
    fun stanceOf(id: String): Stance = stances[id] ?: Stance.USUAL

    val rules: FightRules get() = FightRules(woundCost = WOUND_COST, hasSoonerDarkHours = true, inspirationTimes = if (leaf == Leaf.SOUTHLINCH) INSPIRES else 1f)

    fun feed(id: String, dish: Recipe): Trip = if (hasLeft) this else copy(meals = meals + (id to dish))
    fun warm(id: String, isWarm: Boolean): Trip = if (hasLeft) this else copy(warmed = if (isWarm) warmed + id else warmed - id)
    fun fight(id: String, stance: Stance): Trip = copy(stances = stances + (id to stance))

    /** Picking the same one again puts the pipe away. */
    fun smoke(picked: Leaf): Trip = copy(leaf = picked.takeIf { it != leaf })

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
            mendsPerSec = if (leaf == Leaf.LONGBOTTOM) MENDS_PER_SEC else 0f,
            hitsTimes = if (leaf == Leaf.SOUTHERN_STAR) HITS_HARDER else 1f
        )
    }

    /** After a win and a rest at the campfire. They fight the same way until they're told otherwise, but the pipe is empty. */
    fun after(fight: EncounterResult): Trip = copy(conditions = atTheFire(conditions, fight), barrow = barrow + 1, leaf = null)
}
