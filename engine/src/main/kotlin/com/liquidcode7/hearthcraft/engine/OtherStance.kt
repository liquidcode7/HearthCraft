package com.liquidcode7.hearthcraft.engine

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
    const val KEEPER_LIGHTNING = 2f         // times likelier
    // The Fighter is reckless
    const val FIGHTER_HITS = 1.2f
    const val FIGHTER_HEALTH = 0.5f
}

// The pipe-weed that brings back the Keeper's mana
internal const val MANA_BACK_BELOW = 0.5f    // it starts once he has less than this
internal const val MANA_BACK_SECONDS = 90    // 30 as the player watches it
