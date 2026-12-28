package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import java.util.Random

private const val ROLLED = "_rolled"             // a curve with this on the end is for rolled levels, when they lean another way
private const val GREAT_LEVEL_CHANCE = 0.1f     // about one a person on the way through a land
private const val GREAT_LEVEL_POINTS = 3        // in what they're best at, where a good roll gives 1
private const val FURTHEST_BEHIND = 2           // points below the average before luck has to give way

/**
 * How one company's luck with levels turns out. Every roll comes from [seed], which is saved once and never changes. So a level
 * always gives the same thing, however often it's worked out, and closing the game can't roll it again.
 *
 * Someone in [rollsAfter] grew the old way, by the average, up to that level. Everyone else has rolled since level 1.
 */
@Serializable
data class Growth(val seed: Long, val rollsAfter: Map<String, Int> = emptyMap())

/** Someone's points, and which of their levels were great ones. */
data class Grown(val stats: MemberStats, val greatLevels: List<Int>)

/** Might, Agility, Vitality, Will and Fate, the order everything here is in. */
private fun averages(curve: GrowthCurve?) =
    listOf(curve?.might ?: 0f, curve?.agility ?: 0f, curve?.vitality ?: 0f, curve?.will ?: 0f, curve?.fate ?: 0f)

private fun startingPoints(member: BandMember) =
    listOf(member.startingMight, member.startingAgility, member.startingVitality, member.startingWill, member.startingFate)

private fun List<Int>.asStats() = MemberStats(might = this[0], agility = this[1], vitality = this[2], will = this[3], fate = this[4])

/**
 * The one place a member's stats are worked out, so the screen and the fight always agree.
 * Without a [growth] everyone is exactly average, which is what the fights are balanced around.
 */
fun grownTo(level: Int, member: BandMember, curves: List<GrowthCurve>, growth: Growth? = null): Grown {
    val key = growthCurveKeyForRole(member.role, member.fighterBuild ?: "ranged")
    val steady = averages(curves.find { it.role == key })
    val rollsAfter = minOf(level, growth?.let { it.rollsAfter[member.id] ?: 1 } ?: level)
    val before = startingPoints(member).mapIndexed { i, starting -> pointsAtLevel(starting, steady[i], rollsAfter) }
    if (growth == null || rollsAfter == level) return Grown(before.asStats(), emptyList())

    val averages = curves.find { it.role == key + ROLLED }?.let(::averages) ?: steady
    fun average(at: Int) = before.mapIndexed { i, points -> pointsAtLevel(points, averages[i], at - rollsAfter + 1) }
    val best = averages.indices.filter { averages[it] > 0f && averages[it] == averages.max() }
    // java.util.Random, because its rolls are promised never to change. Kotlin's own aren't.
    val luck = Random(growth.seed * 31 + member.id.hashCode())
    val greatLevels = mutableListOf<Int>()
    val points = ((rollsAfter + 1)..level).fold(before) { now, at ->
        // Always the same number of rolls a level, so nothing that happens at one level changes the next.
        val isGreat = luck.nextFloat() < GREAT_LEVEL_CHANCE
        val rolls = averages.map { luck.nextFloat() }
        val atLeast = average(at)
        val gained = averages.indices.map { i ->
            when {
                isGreat && i in best                  -> GREAT_LEVEL_POINTS
                rolls[i] < chanceOf(averages[i], i in best) -> 1
                now[i] < atLeast[i] - FURTHEST_BEHIND -> 1
                else                                  -> 0
            }
        }
        if (isGreat) greatLevels += at
        // No level is empty. Whichever of their best is lowest gets it.
        val given = if (gained.any { it > 0 } || best.isEmpty()) gained else gained.mapIndexed { i, _ -> if (i == best.minBy(now::get)) 1 else 0 }
        now.zip(given, Int::plus)
    }
    return Grown(points.asStats(), greatLevels)
}

/** Great levels give more than a point, so the other levels give a little less, and it comes out near the average. */
private fun chanceOf(average: Float, isBest: Boolean): Float =
    if (isBest) ((average - GREAT_LEVEL_CHANCE * GREAT_LEVEL_POINTS) / (1f - GREAT_LEVEL_CHANCE)).coerceIn(0f, 1f) else average
