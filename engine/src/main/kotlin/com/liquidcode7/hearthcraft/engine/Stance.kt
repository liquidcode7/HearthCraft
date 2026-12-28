package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

/** How someone fights. Only the Fighter can make openings. */
@Serializable
enum class Stance { USUAL, OTHER, OPENINGS }

/** What changes when someone fights their other way. Tested on 27 December 2026, so each one is better in some fights and worse in others. */
internal object OtherStance {
    // The Captain guards himself
    const val CAPTAIN_TAKES = 0.7f
    const val CAPTAIN_HITS = 0.6f
    // The Warden goes all out, and stops taking hits for the Keeper
    const val WARDEN_HITS = 1.75f
    // The Keeper fights first
    const val KEEPER_HITS = 1.3f
    const val KEEPER_HEALS_BELOW = 0.1f     // of someone's full health
    // The Fighter is reckless
    const val FIGHTER_HITS = 1.2f
    const val FIGHTER_HEALTH = 0.5f
    // or makes openings for the others. At 1.4 this was the best way to fight almost anything
    const val OPENINGS_HITS = 0.5f
    const val OPENINGS_LIFT = 1.3f
}
