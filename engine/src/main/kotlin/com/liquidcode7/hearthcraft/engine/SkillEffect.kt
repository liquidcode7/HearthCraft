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

    // Green
    TAKES_LESS,
    GETS_UP,            // once, on their own, with this share of their health
    DODGES,             // added to their chance
    ANSWERS_DODGE,      // the next blow after a dodge is this much harder

    // Yellow
    OPENING,            // after a lucky blow, the next friend to strike does it this much harder
    OPENING_FOR_ALL,    // each friend's next blow, not just the first of them
    INSPIRED,           // their own inspiration is this much likelier
    GROWS_SLOWER,       // the enemy, while they stand
    ENEMY_TAKES_MORE    // from everyone, while they stand
}

internal object SkillRules {
    const val BLEED_SECONDS = 12        // four seconds to the player, so it's still going when the next blow lands
    const val BLEED_FULL_AFTER = 240    // seconds on their feet until it's as bad as it gets. Most fights are longer
    const val DOWN_FOR = 5              // before they get up on their own, so the player sees them fall
}
