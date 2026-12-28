package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.Grade

/** What someone can do when it matters most. All but lightning answer a Dark Hour. The names and descriptions players see are in inspirations.json. */
enum class Inspiration(val id: String, val seconds: Int) {
    RED_DAWN("red_dawn", 60),
    BARUK_KHAZAD("baruk_khazad", 30),
    LAURELIN("laurelin", 30),
    LIGHTNING("lightning", 30),
    BLACK_ARROW("black_arrow", DARK_HOUR_SHOWN)      // it lands at once, so this is only how long the screen shows it
}

// The chance that a Dark Hour is answered, and that lightning comes. Food raises this, and never how strong the answer is.
private const val CHANCE_UNFED = 0.03f
private val CHANCE_BY_GRADE = floatArrayOf(0.12f, 0.15f, 0.18f, 0.21f, 0.24f)

/** One roll for the whole band, from the average of what everyone still standing ate. */
internal fun inspirationChance(meals: List<Grade?>): Float =
    if (meals.isEmpty()) 0f else meals.map { if (it == null) CHANCE_UNFED else CHANCE_BY_GRADE[it.ordinal] }.average().toFloat()

/** What being moved by beauty adds to every inspiration roll in the next fight. Big, because it only happens two or three times in Bree-land. */
const val BEAUTY_CHANCE = 0.50f

internal const val SECOND_IN_TROUBLE = 0.35f    // a Dark Hour needs a second person below this much health
internal const val DARK_UNTIL        = 0.5f     // the sooner Dark Hour lasts until fewer than two are below this
internal const val SOONER_ANSWERS    = 2f       // and it's answered this many times as often, because it comes once a fight instead of twice
internal const val KINDLED_SECONDS   = 30       // one inspiration gives someone else a chance this much later
internal const val KINDLED_CHANCE    = 0.25f
internal const val DARK_HOUR_SHOWN   = 12       // four seconds of watching

internal const val DAWN_HEAL   = 0.5f    // of full health, for whoever is standing
internal const val DAWN_WOUNDS = 2
internal const val DAWN_DAMAGE = 2f

internal const val STRIKE_BACK = 40f     // Borin gives back this many times what he took. Enemies have hundreds of times his health

internal const val LAURELIN_HEALTH = 0.2f // of full health, for everyone he gets up. More than this saves too many bad plans

internal const val NEARLY_BEATEN  = 0.25f // with this much of the fight left, the Keeper may go for the kill
internal const val CRIT_CHANCE    = 0.8f
internal const val CRIT_DAMAGE    = 6f
internal const val CRIT_SPREAD    = 0.5f  // a critical can be this much bigger or smaller, so no two look the same

internal const val ARROW_DAMAGE   = 0.25f // of the enemy's full health
internal const val ARROW_CLOCK    = 0.15f // of a Hold's length
