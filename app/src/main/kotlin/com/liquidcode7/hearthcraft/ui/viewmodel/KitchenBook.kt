package com.liquidcode7.hearthcraft.ui.viewmodel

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
    val learned: Int,               // practice so far, out of what it takes to master
    val practice: Int,              // what that adds to the cooking score
    val lessons: Int,               // fresh ones waiting. None once it's mastered
    val isMastered: Boolean,
    val inStock: Map<Int, Int> = emptyMap()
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
    val odds: Map<Grade, Int>       // the chance of each quality, out of 100
) {
    val hasEverything: Boolean get() = entry.lines.all { it.isEnough }
}

fun kitchenBook(
    recipes: List<Recipe>, known: Set<String>, pantry: List<InventoryItem>, learned: Map<String, Int>, rules: Cooking,
    cooked: List<PreparedFood> = emptyList(), lessonsFor: (dishId: String) -> Int = { rules.lessonsPerDay }
): List<BookEntry> =
    recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }.map { dish ->
        val practice = learned[dish.id] ?: 0
        val isMastered = isMastered(rules, practice)
        BookEntry(
            dish, potLines(dish.ingredients, pantry), practice, practiceFrom(rules, practice),
            lessons = if (isMastered) 0 else lessonsFor(dish.id), isMastered, servingsByGrade(dish.id, cooked)
        )
    }

private fun servingsByGrade(dishId: String, cooked: List<PreparedFood>): Map<Int, Int> =
    cooked.filter { it.recipeId == dishId && it.quantity > 0 }.sortedByDescending { it.grade }.associate { it.grade to it.quantity }

fun potState(entry: BookEntry, withCare: Boolean, hasKitchen: Boolean, rules: Cooking): PotState {
    val skill = skill(rules, entry.learned, withCare, hasKitchen)
    return PotState(entry, withCare, hasKitchen, skill, chanceOfEach(rules, skill))
}

/** What a dish does for anyone. How much depends on who eats it. */
fun raises(boosts: List<String>): String = "Raises " + boosts.joinToString(" and ") { STAT_NAMES[it] ?: it }
