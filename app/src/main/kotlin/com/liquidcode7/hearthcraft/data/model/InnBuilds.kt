package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Counts as done once the innkeeper has what they asked for. */
fun HomeBuild.brought(): String = "${id}_brought"

/** How much of its job is done, up to all of it. [inn] is the one it's at. */
fun HomeBuild.jobSoFar(state: PlayerState, land: Land, inn: Inn): Int {
    val job = job ?: return 0
    val home = state.home
    return when (job.kind) {
        JobKind.COOK_SUPERB -> home.superbMeals[land.id] ?: 0
        JobKind.FEED_GUESTS -> inn.guests.sumOf { home.visits[it] ?: 0 }
        JobKind.BRING       -> if (brought() in home.learned) job.count else 0
        JobKind.CUTTING     -> if (job.what in state.cuttings) job.count else 0
    }.coerceAtMost(job.count)
}

fun HomeBuild.isJobDone(state: PlayerState, land: Land, inn: Inn): Boolean = jobSoFar(state, land, inn) == (job?.count ?: 0)

/** The plants a day out here can bring a cutting of, besides the ones that grow in a garden bed. */
fun Land.cuttingsWanted(): Set<String> = builds.mapNotNull { it.job }.filter { it.kind == JobKind.CUTTING }.map { it.what }.toSet()

/** The table they can sit down to after a win in this land. */
fun tableIn(landId: String): String = if (landId == LONE_LANDS) INN_TABLE else LONG_TABLE
