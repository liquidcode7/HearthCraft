package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.COLD
import com.liquidcode7.hearthcraft.data.model.DRAUGHT_CLASS
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.POT_KINDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.coldKeptOut
import com.liquidcode7.hearthcraft.data.model.cookCeiling
import com.liquidcode7.hearthcraft.engine.MemberInput

/** Everything that can lead a pot: the four mains, and whatever a draught is brewed from. */
fun potLeads(ingredients: List<Ingredient>, recipes: List<Recipe>): List<Ingredient> {
    val brewed = recipes.filter { it.recipeClass == DRAUGHT_CLASS }.mapNotNull { it.lead }
    return ingredients.filter { it.kind in POT_KINDS || it.id in brewed }
}

/** Every draught in the pantry. They share a table with food, but nobody can live on them. */
fun preparedDraughts(stock: List<PreparedFood>, recipes: List<Recipe>): List<PreparedFoodDetail> =
    stock.mapNotNull { row ->
        val draught = recipes.find { it.id == row.recipeId && it.recipeClass == DRAUGHT_CLASS } ?: return@mapNotNull null
        PreparedFoodDetail(
            draught.id, draught.name, row.quantity, row.grade,
            coldKeptOut = if (draught.hazardEffect == COLD) coldKeptOut(Grade.fromOrdinal(row.grade)) else 0f
        )
    }

/** What gets drunk in this fight. Nothing is wasted on a fight that isn't cold, or on someone staying home. */
fun draughtsToTake(stage: Stage, assigned: Map<String, PreparedFoodDetail?>, going: Set<String>): Map<String, PreparedFoodDetail> =
    if (stage.cold == 0) emptyMap()
    else assigned.filterKeys { it in going }.mapNotNull { (id, draught) -> draught?.let { id to it } }.toMap()

/** Who went into the cold with nothing to keep it out. */
fun slowedByCold(stage: Stage, party: List<MemberInput>): List<String> =
    if (stage.cold == 0) emptyList() else party.filter { it.warmth == 0f }.map { it.id }

/** Every real dish, cooked as well as the player's level allows. */
fun bestMeals(recipes: List<Recipe>, cookingLevel: Int): List<PreparedFoodDetail> =
    preparedMeals(bestOf(recipes, FOOD_CLASS, cookingLevel), recipes)

fun bestDraught(recipes: List<Recipe>, cookingLevel: Int): PreparedFoodDetail? =
    preparedDraughts(bestOf(recipes, DRAUGHT_CLASS, cookingLevel), recipes).find { it.coldKeptOut > 0f }

private fun bestOf(recipes: List<Recipe>, recipeClass: String, cookingLevel: Int): List<PreparedFood> =
    recipes.filter { it.recipeClass == recipeClass && !it.plain }
        .map { PreparedFood(it.id, cookCeiling(cookingLevel, it.cookLevel).ordinal, quantity = 1) }
