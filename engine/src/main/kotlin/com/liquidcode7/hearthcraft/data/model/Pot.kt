package com.liquidcode7.hearthcraft.data.model

/** The four things every meal is made of. Any one of them can lead. */
val POT_KINDS = listOf("meat", "berry", "root", "green")

/** Flour, onion, butter and honey. They stock themselves and never run out. */
const val STAPLE_KIND = "staple"

const val SERVINGS_PER_POT = 2
private const val LEAD_QTY = 2

/** What a pot uses up: two of the lead, one of each of the others. The staple is free. A draught is only its lead. */
fun potIngredients(lead: String, mains: List<String>): List<RecipeIngredient> =
    listOf(RecipeIngredient(lead, LEAD_QTY)) +
        (if (lead in mains) mains - lead else emptyList()).map { RecipeIngredient(it, 1) }

/** The lead and the staple decide the dish. A pairing that isn't a real dish makes a plain supper. */
fun dishFor(recipes: List<Recipe>, lead: String, staple: String): Recipe =
    recipes.find { it.lead == lead && it.staple == staple }
        ?: recipes.first { it.lead == lead && it.plain }

/** The quality that reaches the plate. A plain supper is one step below what went in. */
fun servedGrade(dish: Recipe, cooked: Grade): Grade =
    if (dish.plain) Grade.fromOrdinal(cooked.ordinal - 1) else cooked
