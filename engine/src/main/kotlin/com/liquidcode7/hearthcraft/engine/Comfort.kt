package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

/** What a pipe before the fight gives someone. Nobody should ever need it to win (Wes, 28 December 2026). */
@Serializable
enum class Comfort {
    SECOND_WIND,        // the first time they're badly hurt, they get a little health back
    COURAGE,            // the first time anyone falls, they fight and heal harder for a moment
    LAST_LIGHT,         // the Keeper gets a little mana back the first time he runs out
    GOOD_REST,          // the next campfire gives them more, so it only helps when there is one
    SHRUG_IT_OFF,       // their wounds weaken them less in this fight
    LUCKY_START,        // their first few blows are lucky ones
    HOPE;               // inspirations are likelier

    /** Whether it can do anything for them in a fight. [hasFireNext] is whether there's a campfire after it. */
    fun suits(role: String, hasFireNext: Boolean): Boolean = when (this) {
        LAST_LIGHT -> role == "keeper"
        GOOD_REST -> hasFireNext
        else -> true
    }
}

/** How much each one does. Seconds are the fight's, and three of them pass in each one the player watches. */
internal object ComfortEffect {
    const val WIND_BELOW = 0.25f        // of full health
    const val WIND_GIVES = 0.02f
    const val COURAGE_SEC = 90
    const val COURAGE_GIVES = 1.1f      // times what they'd do
    const val LUCKY_BLOWS = 3
    const val WOUNDS_FELT = 0.5f        // of how much they'd weaken them
    const val LIGHT_GIVES = 0.03f       // of the mana he starts with
    const val REST_HEALS = 0.55f         // of the health they've lost, where the fire usually heals half
    const val HOPE_EACH = 0.05f         // likelier, for each of them who smokes it
}
