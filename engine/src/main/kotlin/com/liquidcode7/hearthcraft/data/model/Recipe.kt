package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecipeIngredient(
    val id: String,
    val qty: Int
)

private const val COOK_TIME_MS = 5L * 60_000   // a pot is about as long as a short break

const val FOOD_CLASS = "food"
const val DRAUGHT_CLASS = "draught"

/** What a Warmth draught keeps out. */
const val COLD = "cold"

/** The stats food can raise. Never Fate. */
val STAT_NAMES = mapOf("mig" to "Might", "agi" to "Agility", "vit" to "Vitality", "wil" to "Will")

@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val unknownName: String = "",      // what the kitchen calls it until it's worked out
    val band: String = "all",
    @SerialName("class") val recipeClass: String = "food",
    val method: String = "simmer",
    val cookLevel: Int = 1,
    val boosts: List<String> = emptyList(),   // the stats this food raises. The first gets the full percentage.
    val statCap: Float = 0f,           // food only counts this many points of a stat. Set by the zone.
    val hazardEffect: String? = null,  // draughts only: what it protects the drinker from
    val description: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val lead: String? = null,          // the ingredient that leads the pot
    val staple: String? = null,        // the staple that makes this dish
    val plain: Boolean = false,        // what a lead makes with any other staple
    val hint: String = "",             // the clue to its staple, shown until it's worked out
    val knownAtStart: Boolean = false,
    val hohTier: Int = 1,              // which healing book teaches it, and how strong it is
    val hohLevel: Int = 0,             // minimum HoH level to craft (only relevant when recipeClass == "hoh")
    val treatsWoundTypes: List<String> = emptyList(), // wound type ids this recipe treats, e.g. ["physical", "will"]
) {
    val durationMs: Long get() = COOK_TIME_MS
}
