package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** How ale works, from ale.json. The yeast sets the best it can be, and time in the barrel gets it there. */
@Serializable
data class Ale(
    val ingredientId: String,
    val quantity: Int,
    val barrelPrices: List<Int>,    // the second barrel, then the third. The first is free
    val prize: Int,
    val roundsInACask: Int,
    val orderDays: Int,             // how often the Pony wants a cask, once it sells the player's ale
    val orderPercent: Int,          // and how much more it pays for that one
    val roundXpPercent: Int,        // what sharing a round adds to the XP from a win
    val jugHours: Int,              // when the small jug from each cask is ready to taste
    val weak: AleAge,               // only for a cask that can't get to the first of [ages]
    val ages: List<AleAge>,         // youngest first
    val flavors: List<Flavor>,
    val malts: List<Malt>,
    val brews: List<BrewWay>,
    val famous: FamousAle,
    val yeasts: List<Yeast>         // plainest first. They only ever look for the first one they don't have
)

/** What ale is worth once it's been in the barrel for [hours]. [winChance] is out of 100, and [tapPercent] is how long it lasts on tap. */
@Serializable
data class AleAge(val grade: Grade, val hours: Int, val gold: Int, val winChance: Int, val tapPercent: Int)

/**
 * [findChance] is out of 100, once a day, for picking [pickingId]. It's 0 for one that can't be found, because it [isFromStart]
 * or an errand gives it. [hint] says how to get it, once it's the next one.
 * One with [sameAs] is only in old saves. It's as good as the yeast that took its place, and counts as that one in the famous ale.
 */
@Serializable
data class Yeast(
    val id: String, val name: String, val best: Grade,
    val isFromStart: Boolean = false, val findChance: Int = 0, val pickingId: String = "", val landId: String = BREE_LAND,
    val found: String = "", val hint: String = "", val sameAs: String = ""
)

/** A cask from before 0.48 has no choices in it. That's plain ale, brewed cool. */
@Serializable
data class Cask(val yeastId: String, val filledAt: Long, val flavorId: String = "", val maltId: String = "", val brewId: String = "") {
    constructor(mix: Mix, filledAt: Long) : this(mix.yeastId, filledAt, mix.flavorId, mix.maltId, mix.brewId)

    val mix: Mix get() = Mix(flavorId, maltId, brewId, yeastId)
}

/** How far the player has come with ale. Each step opens the next. */
enum class AleStep { NO_COMPETITION, COMPETITION, ENTERED, SELLS_ALE }

/** The competition is on once there's a second hearth. After that, the save remembers how far they've come. */
val PlayerState.aleStep: AleStep get() = when {
    aleProgress > 0 -> AleStep.entries[aleProgress]
    hasSecondFire   -> AleStep.COMPETITION
    else            -> AleStep.NO_COMPETITION
}

/** One inn's competition, and the barrels and orders that go with it. What they do at one inn counts for nothing at another. */
@Serializable
data class Brewery(val progress: Int = 0, val barrels: Int = 1, val casks: List<Cask> = emptyList(), val orderFrom: Long = 0)

/** The one where they are. Bree's is in the places it's always been saved. */
val PlayerState.brewery: Brewery get() =
    if (home.landId == BREE_LAND) Brewery(aleProgress, barrels, aleCasks, home.aleOrderFrom) else home.breweries[home.landId] ?: Brewery()

fun PlayerState.with(now: Brewery): PlayerState =
    if (home.landId == BREE_LAND) copy(aleProgress = now.progress, barrels = now.barrels, casks = now.casks.saved(), household = home.copy(aleOrderFrom = now.orderFrom).saved())
    else copy(household = home.copy(breweries = home.breweries + (home.landId to now)).saved())

/** How far they've come with ale where they are. In the Lone-lands it starts with the inn's oven. Past there, nobody holds a competition. */
val PlayerState.aleStepHere: AleStep get() = when {
    home.landId == BREE_LAND -> aleStep
    brewery.progress > 0     -> AleStep.entries[brewery.progress]
    home.landId == LONE_LANDS && INN_OVEN in home.built -> AleStep.COMPETITION
    else                     -> AleStep.NO_COMPETITION
}

val PlayerState.aleCasks: List<Cask> get() = casks.split(",").filter { it.isNotBlank() }
    .map { it.split(":") }
    .map { Cask(it[0], it[1].toLong(), it.getOrElse(2) { "" }, it.getOrElse(3) { "" }, it.getOrElse(4) { "" }) }

fun List<Cask>.saved(): String = joinToString(",") { "${it.yeastId}:${it.filledAt}:${it.flavorId}:${it.maltId}:${it.brewId}" }

/** Every yeast they can brew with where they are, plainest first. A wild one only works in its own land's ale. */
fun Ale.yeastsOf(state: PlayerState): List<Yeast> {
    val found = state.yeastIds.split(",")
    return yeasts.filter { it.isFromStart || (it.landId == state.home.landId && it.id in found) }
}

/** Everything this mix turns into, soonest first. */
fun Ale.agesOf(mix: Mix): List<AleAge> {
    val best = yeasts.find { it.id == mix.yeastId }?.best ?: yeasts.first().best
    val way = brews.find { it.id == mix.brewId } ?: brews.first()
    val reached = ages.filter { it.grade <= best }.dropLast(way.gradesLower).ifEmpty { listOf(weak) }
    return reached.map { it.copy(hours = it.hours * way.timePercent / 100) }
}

/** What the cask has become by now, or null while it isn't fit to drink. */
fun Ale.ageOf(cask: Cask, now: Long): AleAge? = agesOf(cask.mix).lastOrNull { now >= cask.filledAt + it.hours * HOUR_MS }

/** What it turns into next, or null when it's as good as its yeast can make it. */
fun Ale.nextAge(cask: Cask, now: Long): AleAge? = agesOf(cask.mix).firstOrNull { now < cask.filledAt + it.hours * HOUR_MS }

fun Ale.nextBarrelPrice(barrels: Int): Int? = barrelPrices.getOrNull(barrels - 1)

/** What the inn pays for the cask it's waiting for. It pays more again for the famous one. */
fun Ale.orderGold(age: AleAge, isFamous: Boolean = false): Int = age.gold * (100 + orderPercent) / 100 * if (isFamous) famous.orderTimes else 1

/** What a round adds for each of them, rounded up. */
fun Ale.roundXp(xpFromWin: Int): Int = (xpFromWin * roundXpPercent + 99) / 100

/** [didLook] is true when this was the day's one chance. */
data class YeastSearch(val found: Yeast?, val didLook: Boolean)

/** They only look once they brew, only for the next yeast, and only once a day. That way going out more never makes it a chore. */
fun Ale.lookForYeast(state: PlayerState, stops: List<Stop>, land: Land, today: Long, random: Random = Random.Default): YeastSearch =
    look(state, today, random, percent = land.perks.or(Perk.YEAST, SURE)) { yeast -> stops.any { yeast.couldBeAt(it, land) } }

/** The same, for picking [pickedId] at home. Apples from their own orchard are still apples. */
fun Ale.lookAtHome(state: PlayerState, pickedId: String, today: Long, random: Random = Random.Default): YeastSearch =
    look(state, today, random) { it.pickingId == pickedId }

/** The next yeast to get, in the land they're in, or null when they have them all. */
fun Ale.nextYeast(state: PlayerState): Yeast? {
    val have = yeastsOf(state).flatMap { listOf(it.id, it.sameAs) }
    return yeasts.firstOrNull { it.landId == state.home.landId && it.sameAs.isEmpty() && it.id !in have }
}

private const val SURE = 100

/** [percent] is how much of the usual chance there is. */
private fun Ale.look(state: PlayerState, today: Long, random: Random, percent: Int = SURE, couldBeHere: (Yeast) -> Boolean): YeastSearch {
    val next = nextYeast(state)
    if (next == null || next.findChance == 0 || state.aleStepHere < AleStep.ENTERED || state.yeastLookedOn == today || !couldBeHere(next)) {
        return YeastSearch(null, didLook = false)
    }
    return YeastSearch(next.takeIf { random.nextInt(SURE) < it.findChance * percent / SURE }, didLook = true)
}

private fun Yeast.couldBeAt(stop: Stop, land: Land): Boolean {
    val place = land.places.find { it.id == stop.placeId } ?: return false     // exploring
    return stop.goingFor == pickingId || (stop.goingFor.isEmpty() && pickingId in place.ingredientIds)
}
