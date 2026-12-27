package com.liquidcode7.hearthcraft.engine

// Several fights in a row, with a fire between them.

private const val FIRE_HEALS = 1f / 3f      // of the health someone has lost
private const val FIRE_RESTORES = 0.5f      // of the mana the Keeper has used
private const val GETS_UP_WITH = 0.1f       // of full health, for someone who was still down at the end
private const val FALLS_TO_BE_OUT = 2

/** How someone is between two fights. [falls] is how often they fell in the last one. */
data class Condition(val health: Float = 1f, val falls: Int = 0) {
    /** Too hurt to go on without a poultice. */
    val isOut: Boolean get() = falls >= FALLS_TO_BE_OUT
}

/** Everyone after a fight and a rest at the fire. It heals nobody who fell. Anyone who sat the fight out is as they were. */
fun atTheFire(before: Map<String, Condition>, fight: EncounterResult): Map<String, Condition> = before.mapValues { (id, was) ->
    val falls = fight.woundsByMember[id] ?: return@mapValues was
    val left = fight.healthLeft.getValue(id)
    Condition(if (falls == 0) left + (1f - left) * FIRE_HEALS else maxOf(left, GETS_UP_WITH), falls)
}

/** The Keeper's mana after the fire, as a share of all of it. */
fun manaAtTheFire(left: Float): Float = left + (1f - left) * FIRE_RESTORES
