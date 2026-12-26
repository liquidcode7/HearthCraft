package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.usualBest
import com.liquidcode7.hearthcraft.engine.MemberInput

/** Every dish the player knows, as good as they usually get it when they take care. */
fun bestMeals(recipes: List<Recipe>, known: Set<String>, potsCooked: Map<String, Int>, rules: Cooking, hasKitchen: Boolean): List<PreparedFoodDetail> {
    val meals = recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }
    return preparedMeals(meals.map { PreparedFood(it.id, usualBest(rules, potsCooked[it.id] ?: 0, hasKitchen).ordinal, quantity = 1) }, recipes)
}

/** Who went into the cold with nothing to keep it out. */
fun slowedByCold(stage: Stage, party: List<MemberInput>): List<String> =
    if (stage.cold == 0) emptyList() else party.filter { it.warmth == 0f }.map { it.id }
