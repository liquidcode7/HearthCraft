package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.usualBest
import com.liquidcode7.hearthcraft.engine.MemberInput

/** The best dish the player knows for each stat, as good as they usually get it when they take care. */
fun bestMeals(recipes: List<Recipe>, known: Set<String>, cookingXp: Int, rules: Cooking, hasKitchen: Boolean): List<PreparedFoodDetail> {
    val meals = recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }
    // One for each stat, or trying every way to share them out would take far too long.
    val best = meals.map { it to usualBest(rules, cookingXp, hasKitchen, it.fromLevel).ordinal }
        .groupBy { (dish, _) -> dish.boosts }.values.map { same -> same.maxBy { (dish, grade) -> dish.points[grade] } }
    return preparedMeals(best.map { (dish, grade) -> PreparedFood(dish.id, grade, quantity = 1) }, recipes, extras = emptyList())
}

/** Who went into the cold with nothing to keep it out. */
fun slowedByCold(stage: Stage, party: List<MemberInput>): List<String> =
    if (stage.cold == 0) emptyList() else party.filter { it.warmth == 0f }.map { it.id }
