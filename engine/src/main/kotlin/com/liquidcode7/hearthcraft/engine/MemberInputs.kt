package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.against
import com.liquidcode7.hearthcraft.data.model.foodPercent
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel
import kotlin.math.roundToInt

private const val SECOND_STAT_SHARE = 0.5f   // a dish that raises two stats gives the second one half

/** What one member ate before the fight. */
data class Plate(val boosts: List<String>, val statCap: Float, val grade: Grade) {
    /** How many points this adds to a stat the eater already has [own] points of. */
    fun boostFor(stat: String, own: Float): Float = minOf(own, statCap) * percentFor(stat)

    /** The same thing as a share of the stat: 0.4 means 40%. */
    fun percentFor(stat: String): Float = when (boosts.indexOf(stat)) {
        -1   -> 0f
        0    -> foodPercent(grade)
        else -> foodPercent(grade) * SECOND_STAT_SHARE
    }
}

fun Recipe.plate(grade: Grade) = Plate(boosts, statCap, grade)

/** "+40% Might", for a plate of food. */
fun Plate.describe(): String =
    boosts.joinToString(", ") { "+${(percentFor(it) * 100).roundToInt()}% ${STAT_NAMES[it] ?: it}" }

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
    enemyCategory: String? = null
): MemberInput {
    val stats = memberStatsAtLevel(member, curves, level)
    fun fed(stat: String, own: Float) = own + (plate?.boostFor(stat, own) ?: 0f)
    return MemberInput(
        id               = member.id,
        role             = member.role.lowercase(),
        might            = fed("mig", stats.might),
        agility          = fed("agi", stats.agility),
        vitality         = fed("vit", stats.vitality),
        will             = fed("wil", stats.will),
        fate             = stats.fate,
        baseHealth       = member.baseHealth.toFloat(),
        draughtPotency   = draughtPotency,
        recoveryBuffMult = recoveryBuffMult,
        unfedVitality    = stats.vitality,
        grade            = plate?.grade,
        warmth           = warmth,
        weaponBonus      = relic?.against(enemyCategory) ?: 1f
    )
}
