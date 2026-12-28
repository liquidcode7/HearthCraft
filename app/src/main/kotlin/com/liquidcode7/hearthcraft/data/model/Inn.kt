package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Where spare meals go. Each zone will have its own. */
@Serializable
data class Inn(
    val id: String,
    val name: String,
    val region: String,
    val note: String,
    val gold: List<Int>,        // what a plate pays, from Crude to Pristine
    val guests: List<String>,   // who might come in hungry for one dish
    val guestGoldTimes: Int,    // the hungry guest pays this many times the usual
    val arrives: Map<String, String>,   // guests who only come once something is done. The rest come from the start
    val visitsToTrust: Int,     // how many times to feed someone before they ask for help
    val supper: SupperRules,
    val news: List<News>
)

/** Tonight's supper: one dish for the common room, while the player is away. */
@Serializable
data class SupperRules(val servings: Int, val minutes: Int, val changePercent: Int)   // what a different dish from last time adds

/** Something heard at the bar, from when [after] is done until [until] is. */
@Serializable
data class News(val text: String, val after: String = "", val until: String = "")

fun Inn.newsNow(done: Set<String>): List<String> =
    news.filter { (it.after.isEmpty() || it.after in done) && it.until !in done }.map { it.text }

/** What a supper pays. A change from last time pays more. */
fun Inn.supperGold(dishId: String, grade: Int, servings: Int, lastDish: String): Int {
    val usual = gold[grade] * servings
    return if (dishId == lastDish) usual else usual * (100 + supper.changePercent) / 100
}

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
