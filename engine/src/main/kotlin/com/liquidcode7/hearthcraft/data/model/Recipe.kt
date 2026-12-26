package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecipeIngredient(
    val id: String,
    val qty: Int
)

const val FOOD_CLASS = "food"

/** How many plates one pot fills. */
const val SERVINGS_PER_POT = 2

/** The stats food can raise. Never Fate. */
val STAT_NAMES = mapOf("mig" to "Might", "agi" to "Agility", "vit" to "Vitality", "wil" to "Will")

@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val band: String = "all",
    @SerialName("class") val recipeClass: String = "food",
    val boosts: List<String> = emptyList(),   // the stats this food raises. The first gets the full percentage.
    val statCap: Float = 0f,           // food only counts this many points of a stat. Set by the zone.
    val description: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val staple: String? = null,        // remedies only: something that goes in and never runs out
    val knownAtStart: Boolean = false,
    val hohTier: Int = 1,              // which healing book teaches it, and how strong it is
    val hohLevel: Int = 0,             // minimum HoH level to craft (only relevant when recipeClass == "hoh")
    val treatsWoundTypes: List<String> = emptyList(), // wound type ids this recipe treats, e.g. ["physical", "will"]
)
