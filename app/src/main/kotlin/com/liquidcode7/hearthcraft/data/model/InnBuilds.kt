package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** Counts as done when a save from before Full 35 could already pay for this, so it stays for sale whatever it needs now. */
fun HomeBuild.wasForSale(): String = forSale(id)
private fun forSale(id: String) = "${id}_for_sale"

private const val OLD_JUNIPER = "inn_smoking_shed_brought"
private const val OLD_SUPERB_WANTED = 3

/** Marks what an old save could already pay for, once. New games start out marked. */
fun PlayerState.linedUp(): PlayerState {
    val home = home
    if (home.isLinedUp) return this
    val forSale = setOfNotNull(
        forSale(PROPER_KITCHEN).takeIf { OLD_HOUSE in home.built },
        forSale(INN_KITCHEN).takeIf { FIRST_GOBLIN_WIN in home.wins && (home.superbMeals[LONE_LANDS] ?: 0) >= OLD_SUPERB_WANTED },
        forSale("inn_smoking_shed").takeIf { OLD_JUNIPER in home.learned }
    )
    return copy(household = home.copy(learned = home.learned + forSale, isLinedUp = true).saved())
}

private const val FIRST_GOBLIN_WIN = "greycloaks_goblins"

/** How much of its job is done, up to all of it. [inn] is the one it's at. */
fun HomeBuild.jobSoFar(state: PlayerState, land: Land, inn: Inn): Int {
    val job = job ?: return 0
    val home = state.home
    return when (job.kind) {
        JobKind.COOK_SUPERB -> home.superbMeals[land.id] ?: 0
        JobKind.FEED_GUESTS -> inn.guests.sumOf { home.visits[it] ?: 0 }
        JobKind.CUTTING     -> if (job.what in state.cuttings) job.count else 0
    }.coerceAtMost(job.count)
}

fun HomeBuild.isJobDone(state: PlayerState, land: Land, inn: Inn): Boolean = wasForSale() in state.home.learned || jobSoFar(state, land, inn) == (job?.count ?: 0)

/** The plants a day out here can bring a cutting of, besides the ones that grow in a garden bed. */
fun Land.cuttingsWanted(): Set<String> = builds.mapNotNull { it.job }.filter { it.kind == JobKind.CUTTING }.map { it.what }.toSet()

/** The builds that do the same thing in every land, each under its own name. */
class HomeParts(val oven: String, val kitchen: String, val table: String, val shelf: String)

private val BREE_PARTS = HomeParts(STONE_OVEN, PROPER_KITCHEN, LONG_TABLE, MANTELPIECE)
private val PARTS = mapOf(
    LONE_LANDS to HomeParts(INN_OVEN, INN_KITCHEN, INN_TABLE, INN_SHELF),
    TROLLSHAWS to HomeParts(WATCH_OVEN, WATCH_KITCHEN, WATCH_TABLE, WATCH_SHELF)
)

fun partsIn(landId: String): HomeParts = PARTS[landId] ?: BREE_PARTS

/** Whether they have this part of a home where they are. Rivendell had all of it long before they came. */
fun Household.hasPart(part: (HomeParts) -> String): Boolean = landId == RIVENDELL || part(partsIn(landId)) in built

/** The table they can sit down to after a win in this land. */
fun tableIn(landId: String): String = partsIn(landId).table
