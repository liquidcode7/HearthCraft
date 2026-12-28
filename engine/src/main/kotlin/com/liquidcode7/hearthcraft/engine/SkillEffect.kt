package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

/**
 * Everything a skill can do. What each skill is called, and the amount it does it by, are in skills.json.
 * An amount is how much more or less: 0.05 is 5%.
 */
@Serializable
enum class SkillEffect {
    // Red
    HITS_HARDER,
    LUCKIER,            // lucky blows and heals come that much more often
    LUCK_FOLLOWS,       // the blow after a lucky one is lucky too. That one isn't followed by another
    BLEEDING,           // each blow does this share of itself again over the next few seconds
    BLEEDING_GROWS,     // and this much more of itself, once they've been on their feet long enough
    HARDER_WHILE_WELL,  // above half their health
    ANSWERS_HIT,        // the next blow after one lands on them is this much harder
    HARDER_WITH_MANA,   // while more than half of it is left
    HEALS_AND_FIGHTS,   // healing doesn't cost the Keeper his blow
    HARDER_ONCE_FALLEN, // from the first time anyone falls
    HARDER_AFTER_HEAL,  // their next blow after healing someone

    // Green
    TAKES_LESS,
    GETS_UP,            // once, on their own, with this share of their health
    DODGES,             // added to their chance
    ANSWERS_DODGE,      // the next blow after a dodge is this much harder
    MORE_HEALTH,
    GUARDS_ANYONE,      // takes a blow for a friend who isn't the Keeper, if it wouldn't bring him down
    MORE_GUARDS,        // this many more times, for the Keeper and for the others
    BLOWS_HURT_LESS,    // but not what wears them down
    GUARDING_HEALS,     // this share of their health, each time they step in
    HEALS_STRONGER,     // for the same mana
    MORE_MANA,
    HEALS_THE_WORST,    // this much more for anyone nearly down
    HEALED_ARE_SHIELDED, // the next blow on whoever they heal hurts this much less
    RISEN_ARE_SAFE,     // nothing hurts whoever the Keeper gets up, for a while
    HEALS_WITHOUT_MANA, // the Captain's heals are this much stronger once the Keeper has run out
    HEALS_TWO,          // the second gets this share
    WEARS_LESS,         // what wears everyone down does this much less while they stand

    // Yellow
    OPENING,            // after a lucky blow, the next friend to strike does it this much harder
    OPENING_FOR_ALL,    // each friend's next blow, not just the first of them
    INSPIRED,           // their own inspiration is this much likelier
    GROWS_SLOWER,       // the enemy, while they stand
    ENEMY_TAKES_MORE,   // from everyone, while they stand
    RALLIES,            // when a blow lands on them, everyone hits this much harder for a while
    SHELTERS,           // the others take this much less while they stand
    ENEMY_HITS_SOFTER,  // while they stand
    BLUNTS,             // after a blow lands on them, the enemy's next one is this much softer
    HEALED_HIT_HARDER,  // whoever they heal, for a while
    HEALED_FOR_LONGER,  // that while is this much longer
    HEALING_DAZZLES,    // when they heal, the enemy's blows are this much softer for a while
    HEALING_WEAKENS,    // and it takes this much more damage
    LIFTS,              // the others hit this much harder while they stand
    FALL_RALLIES,       // when someone falls, the rest hit this much harder for a while
    INSPIRES_ALL,       // everyone's inspiration is this much likelier while they stand
    STRIKES_LESS        // the enemy waits this much longer between blows while they stand
}

internal object SkillRules {
    const val BLEED_SECONDS = 12        // four seconds to the player, so it's still going when the next blow lands
    const val BLEED_FULL_AFTER = 240    // seconds on their feet until it's as bad as it gets. Most fights are longer
    const val DOWN_FOR = 5              // before they get up on their own, so the player sees them fall
    const val A_WHILE = 12              // four seconds to the player. Two blows for most of them
    const val AFTER_A_FALL = 30         // ten seconds to the player, because falls are rarer
    const val RISEN_SAFE_FOR = 30       // ten seconds to the player
    const val NEARLY_DOWN = 0.25f       // of their health
    const val FRIENDS_GUARDED = 2       // times in a fight
}
