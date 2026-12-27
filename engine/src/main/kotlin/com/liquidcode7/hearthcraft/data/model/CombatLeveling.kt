package com.liquidcode7.hearthcraft.data.model

import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

const val COMBAT_MAX_LEVEL = 50

/**
 * What one point gained is worth in a fight, next to a point someone started with.
 * It's small so the numbers can climb and still leave cooking worth more than a few levels.
 */
const val POINT_WORTH = 0.2f

private const val HEAD_START = 0.5f   // a stat that grows every few levels gets its first point halfway there, not at the end

/** A stat in whole points, the way the player sees it. [perLevel] is 1 for a point every level, 0.25 for one every four. */
fun pointsAtLevel(starting: Int, perLevel: Float, level: Int): Int =
    starting + floor((level - 1) * perLevel + HEAD_START).toInt()

/** What [points] of a stat count for in a fight, for someone who started with [starting]. */
fun fightValue(starting: Int, points: Int): Float = starting + (points - starting) * POINT_WORTH

// Fighter has two growth-curve variants (melee/ranged); every other role has one.
fun growthCurveKeyForRole(role: String, fighterBuild: String): String {
    val lower = role.lowercase()
    return if (lower == "fighter") "fighter_$fighterBuild" else lower
}

// Combat XP curve — same shape as Gathering's (base = A * level^P), a placeholder
// pending validation via the sim rewire. Mirrors PlayerRepository.Companion's
// xpToNext/levelForTotalXp pattern, scoped separately since combat XP lives on
// BandMemberState (per member), not PlayerState.
fun xpToNextCombatLevel(level: Int): Int {
    if (level >= COMBAT_MAX_LEVEL) return Int.MAX_VALUE
    return maxOf(1, (20.0 * level.toDouble().pow(1.35)).roundToInt())
}

private val COMBAT_XP_THRESHOLDS: IntArray = IntArray(COMBAT_MAX_LEVEL) { i ->
    var total = 0; for (l in 1..i) total += xpToNextCombatLevel(l); total
}

fun levelForCombatXp(xp: Int): Int {
    var lo = 0; var hi = COMBAT_MAX_LEVEL - 1
    while (lo < hi) {
        val mid = (lo + hi + 1) / 2
        if (COMBAT_XP_THRESHOLDS[mid] <= xp) lo = mid else hi = mid - 1
    }
    return lo + 1
}

/** How far someone is toward their next level. Both are 0 at the last level. */
data class LevelProgress(val level: Int, val earned: Int, val needed: Int) {
    val fraction: Float get() = if (needed == 0) 1f else earned.toFloat() / needed
}

fun levelProgress(xp: Int): LevelProgress {
    val level = levelForCombatXp(xp)
    if (level >= COMBAT_MAX_LEVEL) return LevelProgress(level, 0, 0)
    return LevelProgress(level, xp - COMBAT_XP_THRESHOLDS[level - 1], xpToNextCombatLevel(level))
}

/** Someone's stats in whole points. */
data class MemberStats(val might: Int, val agility: Int, val vitality: Int, val will: Int, val fate: Int) {
    operator fun minus(before: MemberStats) = MemberStats(
        might - before.might, agility - before.agility, vitality - before.vitality, will - before.will, fate - before.fate
    )
}

/** The one place a member's stats are worked out, so the screen and the fight always agree. */
fun memberStatsAtLevel(member: BandMember, curves: List<GrowthCurve>, level: Int): MemberStats {
    val curveKey = growthCurveKeyForRole(member.role, member.fighterBuild ?: "ranged")
    val curve = curves.find { it.role == curveKey }
    fun grown(starting: Int, perLevel: Float?) = pointsAtLevel(starting, perLevel ?: 0f, level)
    return MemberStats(
        might    = grown(member.startingMight, curve?.might),
        agility  = grown(member.startingAgility, curve?.agility),
        vitality = grown(member.startingVitality, curve?.vitality),
        will     = grown(member.startingWill, curve?.will),
        fate     = grown(member.startingFate, curve?.fate)
    )
}
