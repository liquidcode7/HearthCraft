package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The key for what's on the enemy, where everyone else has their own id. */
const val ENEMY = "enemy"

/** Where an effect comes from, which says where its name and words are. */
@Serializable
enum class EffectSource {
    @SerialName("s") STATE,         // a [State], named in effects.json
    @SerialName("k") SKILL,         // a [SkillEffect], named in skills.json
    @SerialName("l") LEAF,          // a [Comfort], named in pipeweed.json
    @SerialName("i") INSPIRATION,   // named in inspirations.json
    @SerialName("m") MEAL           // a [SkillEffect] from two extras in a meal, named in mixes.json
}

/** What can be helping or hurting someone, besides a skill, a leaf or an inspiration. */
enum class State {
    // On the company
    FROZEN, FREED, DREAD, POISONED, COLD, WOUNDS, LOST_HEART, HEALING, FATE, LUCKY_NEXT, PRESENCE, CAPTAINS_COURAGE, GUESTS_COURAGE, KINDLED, MOVED,
    WARM, FOCUSED, BAD_BLOOD, HOPE, RELIC, STRONG_START, FIRST_BLOW, STEADY, HEALED_MORE, HEALTHIER,

    // On the enemy
    GROWN, ARMORED, DEAD, FEEDS, BITES, DREADFUL, CHILLING, HUGE_BLOWS, HUNTS, FEARS_LIGHT, QUARRELING, BAND
}

/** One thing helping or hurting someone. The names are short because a fight saves thousands of these. */
@Serializable
data class Effect(
    @SerialName("e") val id: String,
    @SerialName("f") val source: EffectSource = EffectSource.STATE,
    @SerialName("b") val by: String = "",       // whose skill it is
    @SerialName("u") val until: Int = 0,        // the second of the fight it ends. 0 = it isn't on a clock
    @SerialName("n") val amount: Int = 0        // how many, or how much in percent. 0 = there's nothing to count
)

/** What's on everyone at each moment. A snapshot only says who changed, so this carries the rest forward. */
fun effectsOver(snapshots: List<TickSnapshot>): List<Map<String, List<Effect>>> =
    snapshots.runningFold(emptyMap<String, List<Effect>>()) { before, now -> if (now.effects.isEmpty()) before else before + now.effects }.drop(1)
