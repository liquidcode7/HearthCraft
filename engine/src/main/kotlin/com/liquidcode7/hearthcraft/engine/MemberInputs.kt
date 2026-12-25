package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.gradeMultiplier
import com.liquidcode7.hearthcraft.data.model.growthCurveKeyForRole
import com.liquidcode7.hearthcraft.data.model.memberStatsAtLevel

/** What one member ate before the fight. */
data class Plate(
    val primaryStat: String?,
    val primaryBoost: Int,
    val secondaryStat: String?,
    val secondaryBoost: Int,
    val grade: Grade
) {
    fun boostFor(stat: String): Float {
        val base = when (stat) {
            primaryStat   -> primaryBoost.toFloat()
            secondaryStat -> secondaryBoost.toFloat()
            else          -> 0f
        }
        return base * gradeMultiplier(grade)
    }
}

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
    fighterBuild: String,
    plate: Plate?,
    draughtPotency: Float = 0f,
    recoveryBuffMult: Float = 1f
): MemberInput {
    val curve = curves.find { it.role == growthCurveKeyForRole(member.role, fighterBuild) }
    val stats = memberStatsAtLevel(member, curve, level, fighterBuild)
    fun bonus(stat: String) = plate?.boostFor(stat) ?: 0f
    return MemberInput(
        id               = member.id,
        role             = member.role.lowercase(),
        might            = stats.might + bonus("mig"),
        agility          = stats.agility + bonus("agi"),
        vitality         = stats.vitality + bonus("vit"),
        will             = stats.will + bonus("wil"),
        fate             = stats.fate,
        draughtPotency   = draughtPotency,
        recoveryBuffMult = recoveryBuffMult
    )
}
