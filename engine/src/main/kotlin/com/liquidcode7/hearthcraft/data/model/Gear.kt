package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable

/** Everyone wears one of each. What they fight with is their relic. */
@Serializable
enum class GearSlot { ARMOR, CLOAK }

/** Something the forge can make, from gear.json. The [gold] and what it [takes] are the same however good the smithing gets. */
@Serializable
data class GearPattern(
    val id: String,
    val name: String,
    val set: String,                    // the armor and cloak with the same one belong together
    val stat: String,                   // meals of this stat do more for whoever wears it
    val slot: GearSlot,
    val level: Int,                     // the smithing level it opens at
    val text: String,
    val gold: Int,
    val takes: Map<String, Int>
)

/** What gear does, as shares, from Crude to Pristine. */
@Serializable
data class GearRules(
    val meal: List<Float>,              // each piece, for meals of its stat
    val bothMeal: Float,                // more of the same for wearing the pair
    val health: List<Float>,            // armor
    val steady: List<Float>,            // cloaks: how much less they're worn down
    val patterns: List<GearPattern>
) {
    fun pattern(id: String): GearPattern? = patterns.find { it.id == id }
}

/** One piece someone has on. */
data class Worn(val pattern: GearPattern, val grade: Grade)

/** All that someone's gear does together. Nothing here does anything for a stat without a meal. */
data class Outfit(val health: Float = 0f, val steady: Float = 0f, val meals: Map<String, Float> = emptyMap(), val set: String? = null) {
    /** How many times as much a meal's boost to this stat is worth. */
    fun mealTimes(stat: String): Float = 1f + (meals[stat] ?: 0f)
}

fun GearRules.outfit(worn: List<Worn>): Outfit {
    val set = worn.map { it.pattern.set }.takeIf { it.size == GearSlot.entries.size }?.distinct()?.singleOrNull()
    return Outfit(
        health = worn.filter { it.pattern.slot == GearSlot.ARMOR }.sumOf { health[it.grade.ordinal].toDouble() }.toFloat(),
        steady = worn.filter { it.pattern.slot == GearSlot.CLOAK }.sumOf { steady[it.grade.ordinal].toDouble() }.toFloat(),
        meals = worn.groupBy { it.pattern.stat }.mapValues { (_, same) ->
            same.sumOf { meal[it.grade.ordinal].toDouble() }.toFloat() + (if (set != null) bothMeal else 0f)
        },
        set = set
    )
}
