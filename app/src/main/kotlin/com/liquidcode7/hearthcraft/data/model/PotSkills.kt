package com.liquidcode7.hearthcraft.data.model

import kotlin.random.Random

private const val SURE = 100
const val DOUBLE_BATCH = 2     // pots' worth

/** The fire the next pot goes on: the skills behind it, the last dish it cooked, whether another one is going, and what the ale on tap takes off a careful pot. */
data class FireNow(val perks: Perks = Perks(), val lastDish: String? = null, val isBusy: Boolean = false, val aleFaster: Int = 0)

/** How long this pot takes, with every skill that helps it. [isBig] is a double batch. */
fun potMs(rules: Cooking, withCare: Boolean, xp: Int, dish: Recipe, fire: FireNow, isBig: Boolean): Long {
    val careful = if (!withCare) 0 else fire.perks[Perk.CAREFUL_FASTER] + fire.aleFaster + if (fire.isBusy) fire.perks[Perk.BUSY_FASTER] else 0
    val change = if (fire.lastDish != null && fire.lastDish != dish.id) fire.perks[Perk.CHANGE_FASTER] else 0
    val size = if (isBig) fire.perks.or(Perk.BIG_POT, SURE) else SURE
    return cookMinutes(rules, withCare, xp, dish.fromLevel) * MINUTE_MS * (SURE - careful - change) / SURE * size / SURE
}

/** How many meals come out. A careful pot may have one more in it, however big it is. */
fun servingsNow(rules: Cooking, withCare: Boolean, pots: Int, perks: Perks, random: Random = Random.Default): Int =
    servingsFrom(rules, withCare) * pots + if (withCare && random.nextInt(SURE) < perks[Perk.EXTRA_MEAL]) 1 else 0

/** The extras that weren't used up after all. Each one has its own chance. */
fun extrasKept(picked: List<AddIn>, pots: Int, perks: Perks, random: Random = Random.Default): List<AddIn> =
    picked.flatMap { one -> List(pots) { one } }.filter { random.nextInt(SURE) < perks[Perk.EXTRA_KEPT] }

/** What the player's skills add to the XP from a careful pot. */
fun xpFromSkills(perks: Perks, withCare: Boolean, hasExtra: Boolean, isFresh: Boolean): Int =
    if (!withCare) 0 else (if (hasExtra) perks[Perk.TASTE_XP] else 0) + (if (isFresh) perks[Perk.FRESH_XP] else 0)

/** Whether anything in it was harvested [today]. */
fun Recipe.isFresh(home: Household, today: Long): Boolean = home.pickedOn(today).let { picked -> ingredients.any { it.id in picked } }
