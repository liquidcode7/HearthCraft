package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

/** What a pipe before the fight gives someone. Nobody should ever need it to win (Wes, 28 December 2026). */
@Serializable
enum class Comfort {
    SECOND_WIND,        // the first time they're badly hurt, they get a little health back
    COURAGE,            // when the Captain falls, they hold firm for a moment
    LAST_LIGHT,         // the Keeper gets a little mana back the first time he runs out
    GOOD_REST,          // the next campfire gives them more
    SHRUG_IT_OFF,       // their wounds don't make them weaker in this fight
    STEADY_HANDS,       // the cost of their stance is smaller
    HOPE;               // inspirations are likelier

    /** Whether it can do anything for them. */
    fun suits(role: String): Boolean = when (this) {
        COURAGE -> role != "captain"
        LAST_LIGHT -> role == "keeper"
        STEADY_HANDS -> role != "warden"    // what his stance costs him can't be made smaller
        else -> true
    }
}

/** How much each one does. Seconds are the fight's, and three of them pass in each one the player watches. */
internal object ComfortEffect {
    const val WIND_BELOW = 0.25f        // of full health
    const val WIND_GIVES = 0.04f
    const val COURAGE_SEC = 90
    const val LIGHT_GIVES = 0.03f       // of the mana he starts with
    const val REST_HEALS = 0.55f         // of the health they've lost, where the fire usually heals half
    const val HOPE_EACH = 0.05f         // likelier, for each of them who smokes it
    // What a stance costs with steady hands
    const val CAPTAIN_HITS = 0.62f
    const val KEEPER_HEALS_BELOW = 0.12f
    const val FIGHTER_HEALTH = 0.52f
    const val OPENINGS_HITS = 0.52f
}
