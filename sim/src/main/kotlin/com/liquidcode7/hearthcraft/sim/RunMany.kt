package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.GRIEVOUS_WOUNDS
import com.liquidcode7.hearthcraft.engine.Outcome
import kotlinx.serialization.Serializable
import java.util.stream.Collectors
import java.util.stream.LongStream
import kotlin.math.roundToInt
import kotlin.math.sqrt

const val MAX_FIGHTS = 10_000   // plenty for a steady answer, and stops a typo tying up the computer

@Serializable
data class MemberSummary(val id: String, val role: String, val avgDamage: Int, val avgHealing: Int, val avgWounds: Float, val grievousPct: Float)

@Serializable
data class Summary(
    val fights: Int,
    val wins: Int,
    val stalemates: Int,
    val defeats: Int,
    val avgWinSec: Int?,            // null when nothing was won
    val avgHealthLeftPct: Float?,   // how much of the enemy was left when we didn't win. Null when we always won, or when it can't be beaten.
    val darkHourPct: Float,         // how many fights had at least one Dark Hour
    val answeredPct: Float,         // and how many had an inspiration
    val wonAfterAnswerPct: Float?,  // of those, how many were won. Null when nobody was inspired
    val inspirationPct: Map<String, Float>,
    val members: List<MemberSummary>
) {
    val winPct: Float get() = 100f * wins / fights
}

/** How far off a win rate could be just from luck, in percentage points (95% sure). */
fun luckMargin(winPct: Float, fights: Int): Float {
    // The usual formula says "no doubt at all" for 0% and 100%. Never seeing something in
    // n fights really means it could still happen about 3 times in n.
    if (winPct == 0f || winPct == 100f) return minOf(100f, 300f / fights)
    val p = winPct / 100.0
    return (100 * 1.96 * sqrt(p * (1 - p) / fights)).toFloat()
}

/** Fight number n uses seed + n - 1, so every plan faces the same run of luck. */
fun runMany(fight: PreparedFight, fights: Int, seed: Long): Summary {
    if (fights !in 1..MAX_FIGHTS) throw BadSetup("The number of fights has to be 1 to $MAX_FIGHTS.")
    val results = LongStream.range(seed, seed + fights).parallel()
        .mapToObj { EncounterEngine.resolve(fight.stage, fight.party, it, fight.woundSpecs, recordTicks = false) }
        .collect(Collectors.toList())   // keeps the order, so the sums below never vary
    return summarize(fight, results)
}

private fun summarize(fight: PreparedFight, results: List<EncounterResult>): Summary {
    val (won, notWon) = results.partition { it.outcome == Outcome.VICTORY }
    val answered = results.filter { it.inspired.isNotEmpty() }
    fun pct(count: Int) = 100f * count / results.size
    return Summary(
        fights = results.size,
        wins = won.size,
        stalemates = results.count { it.outcome == Outcome.STALEMATE },
        defeats = results.count { it.outcome == Outcome.DEFEAT },
        avgWinSec = if (won.isEmpty()) null else won.map { it.endedAtSec }.average().roundToInt(),
        avgHealthLeftPct = if (notWon.isEmpty() || fight.stage.objective == FightType.HOLD) null else notWon.map { it.resolveRemainingFraction * 100 }.average().toFloat(),
        darkHourPct = pct(results.count { it.darkHours > 0 }),
        answeredPct = pct(answered.size),
        wonAfterAnswerPct = if (answered.isEmpty()) null else 100f * answered.count { it.outcome == Outcome.VICTORY } / answered.size,
        inspirationPct = results.flatMap { it.inspired }.groupingBy { it }.eachCount().mapValues { pct(it.value) },
        members = fight.party.map { m ->
            MemberSummary(
                id = m.id, role = m.role,
                avgDamage = results.map { it.damageByMember.getValue(m.id) }.average().roundToInt(),
                avgHealing = results.map { it.healingByMember.getValue(m.id) }.average().roundToInt(),
                avgWounds = results.map { it.woundsByMember.getValue(m.id) }.average().toFloat(),
                grievousPct = pct(results.count { it.woundsByMember.getValue(m.id) >= GRIEVOUS_WOUNDS })
            )
        }
    )
}
