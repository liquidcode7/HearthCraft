package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.AddInEffect
import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Growth
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.Outfit
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.POINT_WORTH
import com.liquidcode7.hearthcraft.data.model.against
import com.liquidcode7.hearthcraft.data.model.fightValue
import com.liquidcode7.hearthcraft.data.model.grownTo

private const val SECOND_STAT_SHARE = 0.5f   // a dish that raises two stats gives the second one half

/** What one member ate before the fight. [points] go from Crude to Pristine. */
data class Plate(val boosts: List<String>, val points: List<Int>, val grade: Grade) {
    /** How much this adds to a stat in a fight. It's the same whoever eats it. */
    fun boostFor(stat: String): Float = when (boosts.indexOf(stat)) {
        -1   -> 0f
        0    -> points[grade.ordinal] * POINT_WORTH
        else -> points[grade.ordinal] * POINT_WORTH * SECOND_STAT_SHARE
    }
}

fun Recipe.plate(grade: Grade) = Plate(boosts, points, grade)

/** How many points of a stat a meal added, given what it counted for [before] and [after]. */
fun pointsGained(before: Float, after: Float): Float = (after - before) / POINT_WORTH

// The engine rolls its dice in party order, so the same people in a different order
// is a different fight.
private val PARTY_ORDER = listOf("warden", "fighter", "keeper", "captain")

fun partyOrder(members: List<BandMember>): List<BandMember> =
    members.sortedBy { PARTY_ORDER.indexOf(it.role.lowercase()) }

/** The one place a person, their level and their meal become a fighter in a fight. */
fun memberInput(
    member: BandMember,
    curves: List<GrowthCurve>,
    level: Int,
    plate: Plate?,
    draughtPotency: Float = 0f,
    recoveryBuffMult: Float = 1f,
    warmth: Float = 0f,
    relic: Relic? = null,
    enemyCategory: String? = null,
    growth: Growth? = null,
    outfit: Outfit = Outfit()
): MemberInput {
    val stats = grownTo(level, member, curves, growth).stats
    fun fed(stat: String, starting: Int, points: Int) = fightValue(starting, points) + (plate?.boostFor(stat) ?: 0f) * outfit.mealTimes(stat)
    return MemberInput(
        id               = member.id,
        role             = member.role.lowercase(),
        might            = fed("mig", member.startingMight, stats.might),
        agility          = fed("agi", member.startingAgility, stats.agility),
        vitality         = fed("vit", member.startingVitality, stats.vitality),
        will             = fed("wil", member.startingWill, stats.will),
        fate             = fightValue(member.startingFate, stats.fate),
        baseHealth       = member.baseHealth.toFloat(),
        draughtPotency   = draughtPotency,
        recoveryBuffMult = recoveryBuffMult,
        unfedVitality    = fightValue(member.startingVitality, stats.vitality),
        grade            = plate?.grade,
        warmth           = warmth,
        relicBonus       = relic?.against(enemyCategory) ?: 1f,
        armorHealth      = 1f + outfit.health,
        cloakSteady      = 1f - outfit.steady
    )
}

/** The same person with something extra in their meal. */
fun MemberInput.with(addIn: AddIn?): MemberInput {
    val amount = addIn?.amountFor(id) ?: return this
    if (addIn.skill != null) return copy(fromMeal = mapOf(addIn.skill to amount))
    return when (addIn.effect) {
        AddInEffect.HEALED_MORE  -> copy(recoveryBuffMult = recoveryBuffMult * (1f + amount))
        AddInEffect.STRONG_START -> copy(startDamage = 1f + amount)
        AddInEffect.FIRST_BLOW   -> copy(firstBlow = 1f - amount)
        AddInEffect.STEADY       -> copy(steadyDamage = 1f - amount)
        AddInEffect.HEALTHIER    -> copy(healthTimes = 1f + amount)
        null -> this
    }
}
