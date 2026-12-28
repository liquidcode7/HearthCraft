package com.liquidcode7.hearthcraft.engine

import kotlinx.serialization.Serializable

// Several fights in a row, with a fire between them. The fire heals hurts, and never wounds.

private const val FIRE_HEALS = 0.5f         // of the health someone has lost. All of the Keeper's mana comes back too

/** How someone is between two fights. [wounds] is how often they've fallen on this trip. */
@Serializable
data class Condition(val health: Float = 1f, val wounds: Int = 0) {
    /** Too badly hurt to go on. */
    val isOut: Boolean get() = wounds >= GRIEVOUS_WOUNDS
}

/** Everyone after a fight and a rest at the fire. Anyone who sat the fight out is as they were. [comforts] are what they smoked before the fight. */
fun atTheFire(before: Map<String, Condition>, fight: EncounterResult, comforts: Map<String, Comfort> = emptyMap()): Map<String, Condition> = before.mapValues { (id, was) ->
    val wounds = fight.woundsByMember[id] ?: return@mapValues was
    val left = fight.healthLeft.getValue(id)
    Condition(left + (1f - left) * (if (comforts[id] == Comfort.GOOD_REST) ComfortEffect.REST_HEALS else FIRE_HEALS), wounds)
}
