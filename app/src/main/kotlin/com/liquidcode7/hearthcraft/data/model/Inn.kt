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
    val cookXp: Int,            // for each plate served
    val guests: List<String>,   // who might come in hungry for one dish
    val guestGoldTimes: Int,    // the hungry guest pays this many times the usual
    val guestCookXp: Int,       // and teaches this much, in place of cookXp
    val guestPractice: Int      // and adds this much practice, out of 100
)

/** Someone at the inn who wants one dish. They wait until they get it. */
data class HungryGuest(val name: String, val dishId: String)

/** Who comes in next. They want a dish the player knows, and a different one from last time if there is one. */
fun nextGuest(inn: Inn, knownDishes: Collection<String>, lastDish: String, random: Random = Random.Default): HungryGuest? {
    if (knownDishes.isEmpty()) return null
    val dish = knownDishes.filter { it != lastDish }.ifEmpty { knownDishes }.random(random)
    return HungryGuest(inn.guests.random(random), dish)
}
