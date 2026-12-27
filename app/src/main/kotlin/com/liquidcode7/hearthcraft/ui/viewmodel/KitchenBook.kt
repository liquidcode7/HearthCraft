package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.cookMinutes
import com.liquidcode7.hearthcraft.data.model.isNewCook
import com.liquidcode7.hearthcraft.data.model.isMastered
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.chanceOfEach
import com.liquidcode7.hearthcraft.data.model.practiceFrom
import com.liquidcode7.hearthcraft.data.model.skill

/** One dish in the kitchen's book. [inStock] is how many servings are cooked already, for each grade they have, best first. */
data class BookEntry(
    val dish: Recipe,
    val lines: List<PotLine>,
    val xp: Int,
    val practice: Int,              // what that adds to the cooking score
    val isMastered: Boolean,
    val quickMinutes: Int,
    val carefulMinutes: Int,
    val inStock: Map<Int, Int> = emptyMap(),
    val isNewCook: Boolean = false  // careful batches are still short
) {
    val effect: String get() = raises(dish.boosts)

    /** How many pots the pantry has enough for. */
    val pots: Int get() = lines.minOfOrNull { it.have / it.need } ?: 0
}

/** The open dish, with everything needed to cook it. */
data class PotState(
    val entry: BookEntry,
    val withCare: Boolean,
    val hasKitchen: Boolean,
    val skill: Int,                 // practice, care and the kitchen, added up
    val odds: Map<Grade, Int>,      // the chance of each quality, out of 100
    val xp: IntRange                // what the batch could give, from the plainest it could be to the best
) {
    val hasEverything: Boolean get() = entry.lines.all { it.isEnough }
}

fun kitchenBook(
    recipes: List<Recipe>, known: Set<String>, pantry: List<InventoryItem>, dishXp: Map<String, Int>, rules: Cooking,
    cooked: List<PreparedFood> = emptyList()
): List<BookEntry> =
    recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }.map { dish ->
        val xp = dishXp[dish.id] ?: 0
        val allXp = dishXp.values.sum()
        BookEntry(
            dish, potLines(dish.ingredients, pantry), xp, practiceFrom(rules, xp), isMastered(rules, xp),
            quickMinutes = cookMinutes(rules, withCare = false, xp, allXp), carefulMinutes = cookMinutes(rules, withCare = true, xp, allXp),
            inStock = servingsByGrade(dish.id, cooked), isNewCook = isNewCook(rules, allXp)
        )
    }

private fun servingsByGrade(dishId: String, cooked: List<PreparedFood>): Map<Int, Int> =
    cooked.filter { it.recipeId == dishId && it.quantity > 0 }.sortedByDescending { it.grade }.associate { it.grade to it.quantity }

fun potState(entry: BookEntry, withCare: Boolean, hasKitchen: Boolean, rules: Cooking): PotState {
    val skill = skill(rules, entry.xp, withCare, hasKitchen)
    val odds = chanceOfEach(rules, skill)
    return PotState(entry, withCare, hasKitchen, skill, odds, xpFrom(rules, odds.keys.min(), withCare)..xpFrom(rules, odds.keys.max(), withCare))
}

/** What a dish does for anyone. How much depends on who eats it. */
fun raises(boosts: List<String>): String = "Raises " + boosts.joinToString(" and ") { STAT_NAMES[it] ?: it }
