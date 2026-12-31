package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RecipeIngredient(
    val id: String,
    val qty: Int
)

const val FOOD_CLASS = "food"
const val BREE_LAND = "bree_land"     // where the game starts


/** The stats food can raise. Never Fate. */
val STAT_NAMES = mapOf("mig" to "Might", "agi" to "Agility", "vit" to "Vitality", "wil" to "Will")

@Serializable
data class Recipe(
    val id: String,
    val name: String,
    val short: String = "",        // for when it shares a pot with another
    val band: String = "all",
    @SerialName("class") val recipeClass: String = "food",
    val boosts: List<String> = emptyList(),   // the stats this food raises. The first gets all the points.
    val points: List<Int> = emptyList(),   // what it adds to a stat, Crude to Pristine, whoever eats it. Set by the zone.
    val description: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val knownAtStart: Boolean = false,
    val landId: String = BREE_LAND,    // where it's from
    val fromLevel: Int = 0,            // the cooking level its land starts from. Only levels past this one help with it
    val hohTier: Int = 1,              // which healing book teaches it, and how strong it is
    val hohLevel: Int = 0,             // minimum HoH level to craft (only relevant when recipeClass == "hoh")
    val treatsWoundTypes: List<String> = emptyList(), // wound type ids this recipe treats, e.g. ["physical", "will"]
)

private const val BESIDE = "+"

/** Two dishes in one pot. The first gives all its points and the second half of them: see Plate. */
val Recipe.isPair: Boolean get() = BESIDE in id

/** The dish that leads, for one of these or for a plain dish. */
fun leadOf(dishId: String): String = dishId.substringBefore(BESIDE)

private fun Recipe.with(beside: Recipe): Recipe = copy(
    id = id + BESIDE + beside.id,
    name = "$short with ${beside.short}",
    boosts = boosts + beside.boosts,
    ingredients = ingredients + beside.ingredients,
    description = "Mostly ${short.lowercase()}, with ${beside.short.lowercase()} in the same pot. It takes what both take.",
    knownAtStart = false
)

/** Every way to put two dishes from the same land together. */
fun pairsOf(recipes: List<Recipe>): List<Recipe> {
    val dishes = recipes.filter { it.recipeClass == FOOD_CLASS }
    return dishes.flatMap { lead -> dishes.filter { it.landId == lead.landId && it.id != lead.id }.map { lead.with(it) } }
}

/** The ones someone who knows these dishes could cook. */
fun pairsKnown(recipes: List<Recipe>, known: Set<String>): List<Recipe> =
    recipes.filter { it.isPair && it.id.split(BESIDE).all { part -> part in known } }
