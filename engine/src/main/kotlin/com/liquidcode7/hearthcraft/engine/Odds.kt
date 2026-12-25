package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage

private const val ODDS_FIGHTS = 200     // within about 7 points, which is finer than the descriptions
private const val SEARCH_FIGHTS = 40    // enough to tell a good meal from a bad one while looking for the best plan
private const val SEARCH_ROUNDS = 3     // it nearly always settles in two

/** The chance of winning, 0 to 1. Fights it over and over with the same runs of luck, so a better plan is never let down by a worse roll. */
fun winChance(stage: Stage, party: List<MemberInput>, fights: Int = ODDS_FIGHTS): Float =
    if (party.isEmpty()) 0f else results(stage, party, fights).count { it.outcome == Outcome.VICTORY }.toFloat() / fights

/**
 * The best win rate this band could get. [choices] has a list for each person: them after each
 * meal they could be given. Trying every combination is too slow for a phone, so this changes one
 * person's meal at a time and keeps whatever helps. It starts from everyone eating the same
 * thing, once for each meal, because the right plan can be all for lasting or all for damage.
 */
fun bestWinChance(stage: Stage, choices: List<List<MemberInput>>): Float {
    if (choices.isEmpty()) return 0f
    val tried = mutableMapOf<List<MemberInput>, Float>()    // the search keeps coming back to the same plans
    fun score(plan: List<MemberInput>) = tried.getOrPut(plan) { howWell(stage, plan) }

    var plan = choices.first().indices.map { meal -> choices.map { it[meal] } }.maxBy(::score)
    repeat(SEARCH_ROUNDS) {
        val before = plan
        for (person in choices.indices) {
            plan = choices[person].map { fed -> plan.toMutableList().also { it[person] = fed } }.maxBy(::score)
        }
        if (plan == before) return winChance(stage, plan)
    }
    return winChance(stage, plan)
}

private fun results(stage: Stage, party: List<MemberInput>, fights: Int) =
    (0 until fights).asSequence().map { EncounterEngine.resolve(stage, party, seed = it.toLong(), recordTicks = false) }

/** Wins first. When nothing wins, how close it came, so the search knows which way is better. */
private fun howWell(stage: Stage, party: List<MemberInput>): Float = results(stage, party, SEARCH_FIGHTS).map {
    when {
        it.outcome == Outcome.VICTORY -> 1f
        stage.objective == FightType.HOLD -> 0.5f * it.endedAtSec / stage.durationSec
        else -> 0.5f * (1f - it.resolveRemainingFraction)
    }
}.sum()
