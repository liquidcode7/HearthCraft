package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/** A lamp in the window of a house with no neighbors, from inns.json. Light it, leave a meal by it, and someone may knock. */
@Serializable
data class Lamp(
    val minutes: Int,
    val comesPercent: Int,      // how often anyone comes
    val first: String,          // who always comes, the first time it's lit
    val alwaysAfter: String,    // once this is done, someone comes every night
    val story: String,
    val nobody: List<String>,   // what the morning is like when nobody did
    val gives: Map<String, LampGift>    // what each visitor came with
)

/** Handed over the [visits]th time they're fed. [id] counts as done from then on, so it can open something. */
@Serializable
data class LampGift(val id: String, val visits: Int, val words: String)

/** The lamp while it's lit. Nobody's told who the [visitor] is until the night is over. It's empty when nobody is coming. */
@Serializable
data class LitLamp(val dishId: String, val grade: Int, val extras: String, val readyAt: Long, val visitor: String)

/** How the night went. [visitor] is empty when nobody came, and [addInId] is what they left for the spice shelf. */
data class LampMorning(val visitor: String, val words: String, val addInId: String? = null, val gift: String = "", val xp: Int = 0)

/** Who'll knock tonight, or empty. Anyone who still has something to give comes before the rest, so it never drags on. */
fun Lamp.visitorTonight(inn: Inn, home: Household, random: Random): String {
    if ((home.visits[first] ?: 0) == 0) return first
    val isSure = alwaysAfter in home.done
    if (!isSure && random.nextInt(100) >= comesPercent) return ""
    val here = inn.guests.filter { guest -> inn.arrives[guest]?.let { it in home.done } ?: true }
    val stillToGive = here.filter { guest -> gives[guest]?.let { it.id !in home.done } == true }
    return stillToGive.ifEmpty { here }.random(random)
}
