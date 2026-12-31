package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Where spare meals go. Each land has its own, and the menus change to it when the company gets there. */
@Serializable
data class Inn(
    val id: String,
    val name: String,
    val short: String,          // what the tab says, where there's little room
    val region: String,
    val note: String,
    val gold: List<Int>,        // what a plate pays, from Crude to Pristine
    val guests: List<String>,   // who might come in hungry for one dish
    val guestGoldTimes: Int,    // the hungry guest pays this many times the usual
    val arrives: Map<String, String>,   // guests who only come once something is done. The rest come from the start
    val lines: Map<String, List<String>>,   // what each guest says when they're fed, something new each time
    val visitsToTrust: Int,     // how many times to feed someone before they ask for help
    val supper: SupperRules,
    val news: List<News>,
    val landId: String = BREE_LAND,
    val oldSupper: OldSupper? = null,
    val puzzle: Puzzle? = null,
    val lamp: Lamp? = null,     // where nobody lives, this takes the place of the hungry guest, the slate and the common room
    val newsTitle: String = "Heard at the bar",
    val tab: String = "Inn",    // what its tab on the Home page is called
    val dishesFrom: String = "" // the land whose dishes people ask for, where it isn't this one
)

/** Something a guest can't work out, from inns.json. [tries] is what they say about each ingredient, and [id] counts as done once it's the [answer]. */
@Serializable
data class Puzzle(val id: String, val who: String, val name: String, val story: String, val answer: String, val reward: String, val tries: Map<String, String>)

/** What [guest] says this time, or empty once they've said it all. */
fun Inn.lineFrom(guest: String, home: Household): String = lines[guest]?.getOrNull(home.heard[guest] ?: 0).orEmpty()

/** Tonight's supper: one dish for the common room, while the player is away. */
@Serializable
data class SupperRules(val servings: Int, val minutes: Int, val changePercent: Int)   // what a different dish from last time adds

/** Something heard at the bar, from when [after] is done until [until] is. */
@Serializable
data class News(val text: String, val after: String = "", val until: String = "")

fun Inn.newsNow(done: Set<String>): List<String> = news.now(done)

fun List<News>.now(done: Set<String>): List<String> = filter { (it.after.isEmpty() || it.after in done) && it.until !in done }.map { it.text }

/** What the hungry guest pays for a plate, with [morePercent] from what's on tap. Halves round up. */
fun Inn.guestGold(grade: Int, morePercent: Int = 0): Int = (gold[grade] * guestGoldTimes * (100 + morePercent) + 50) / 100

/** What a supper pays. A change from last time pays more. */
fun Inn.supperGold(dishId: String, grade: Int, servings: Int, lastDish: String): Int {
    val usual = gold[grade] * servings
    return if (dishId == lastDish) usual else usual * (100 + supper.changePercent) / 100
}

/** What's going on at one inn: who's hungry, and what's on the slate. A guest's dish is remembered after they've gone. */
@Serializable
data class InnState(val guestName: String = "", val guestDishId: String = "", val supper: Supper? = null, val lastSupper: String = "", val guesses: List<Guess> = emptyList(),
    val tried: List<String> = emptyList(),      // the ingredients tried on the puzzle, oldest first
    val lamp: LitLamp? = null
) {
    val guest: HungryGuest? get() = if (guestName.isEmpty()) null else HungryGuest(guestName, guestDishId)
}

/** The Pony's is in the places it's always been saved. Every other inn has its own. */
fun PlayerState.at(inn: Inn): InnState =
    if (inn.landId == BREE_LAND) InnState(guestName, guestDishId, home.supper, home.lastSupper) else home.inns[inn.id] ?: InnState()

fun PlayerState.with(inn: Inn, now: InnState): PlayerState =
    if (inn.landId == BREE_LAND) copy(guestName = now.guestName, guestDishId = now.guestDishId, household = home.copy(supper = now.supper, lastSupper = now.lastSupper).saved())
    else copy(household = home.copy(inns = home.inns + (inn.id to now)).saved())

/** An inn that's a closed place on the map opens when that does. The Pony was never shut. */
fun Inn.isOpen(land: Land, done: Set<String>): Boolean = doorOf(land)?.let { it.opensWith in done } ?: true

/** The place on the map this inn is, while it can be shut. */
fun Inn.doorOf(land: Land): ClosedPlace? = land.closed.find { it.id == id }

/** Someone at the inn who wants one dish. They wait until they get it. */
data class HungryGuest(val name: String, val dishId: String)

/**
 * Who comes in next. They want a dish the player knows, and a different one from last time if there is one.
 * People who don't trust the player yet come first, so getting to know them never drags on.
 */
fun nextGuest(inn: Inn, home: Household, knownDishes: Collection<String>, lastDish: String, random: Random = Random.Default): HungryGuest? {
    if (knownDishes.isEmpty()) return null
    val dish = knownDishes.filter { it != lastDish }.ifEmpty { knownDishes }.random(random)
    val here = inn.guests.filter { guest -> inn.arrives[guest]?.let { it in home.done } ?: true }
    val strangers = here.filter { (home.visits[it] ?: 0) < inn.visitsToTrust }
    return HungryGuest(strangers.ifEmpty { here }.random(random), dish)
}
