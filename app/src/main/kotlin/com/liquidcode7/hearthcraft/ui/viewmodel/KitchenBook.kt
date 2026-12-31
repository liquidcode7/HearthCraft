package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.pairsKnown
import com.liquidcode7.hearthcraft.data.model.leadOf
import com.liquidcode7.hearthcraft.data.model.TWO_DISHES
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.FireNow
import com.liquidcode7.hearthcraft.data.model.Perk
import com.liquidcode7.hearthcraft.data.model.potMs
import com.liquidcode7.hearthcraft.data.model.servingsFrom
import com.liquidcode7.hearthcraft.data.model.DOUBLE_BATCH
import kotlin.math.ceil
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.xpFrom
import com.liquidcode7.hearthcraft.data.model.cookMinutes
import com.liquidcode7.hearthcraft.data.model.isTopLevel
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.chanceOfEach
import com.liquidcode7.hearthcraft.data.model.skillFromLevel
import com.liquidcode7.hearthcraft.data.model.skill

/** One dish in the kitchen's book. [inStock] is how many servings are cooked already, for each grade they have, best first. */
data class BookEntry(
    val dish: Recipe,
    val lines: List<PotLine>,
    val xp: Int,                    // all their cooking XP, the same for every dish
    val fromLevel: Int,             // what their cooking level adds to the number
    val isTopLevel: Boolean,        // nothing more to learn
    val inStock: Map<Int, Int> = emptyMap()
) {
    val effect: String get() = raises(dish.boosts)

    /** How many pots the pantry has enough for. */
    val pots: Int get() = lines.minOfOrNull { it.have / it.need } ?: 0
}

/** The open dish, with everything needed to cook it. [pots] is 2 for a double batch, and [canBeBig] whether they can cook one. */
data class PotState(
    val entry: BookEntry,
    val withCare: Boolean,
    val hasKitchen: Boolean,
    val skill: Int,                 // their level, care and the kitchen, added up
    val odds: Map<Grade, Int>,      // the chance of each quality, out of 100
    val xp: IntRange,               // what the batch could give, from the plainest it could be to the best
    val quickMinutes: Int,
    val carefulMinutes: Int,
    val servings: Int,
    val pots: Int,
    val canBeBig: Boolean,
    val aleFaster: Int = 0          // what the ale on tap takes off a careful pot, in percent
) {
    val lines: List<PotLine> get() = entry.lines.forPots(pots)
    val hasEverything: Boolean get() = lines.all { it.isEnough }
}

fun kitchenBook(
    recipes: List<Recipe>, known: Set<String>, pantry: List<InventoryItem>, cookingXp: Int, rules: Cooking,
    cooked: List<PreparedFood> = emptyList()
): List<BookEntry> =
    recipes.filter { it.recipeClass == FOOD_CLASS && it.id in known }.map { dish ->
        BookEntry(
            dish, potLines(dish.ingredients, pantry), cookingXp, skillFromLevel(rules, cookingXp, dish.fromLevel), isTopLevel(rules, cookingXp, dish.fromLevel),
            inStock = servingsByGrade(dish.id, cooked)
        )
    }

/** The dishes that could go in with the open one, as the two of them together. Empty until they've been shown how, and away from a proper kitchen. */
fun besideThis(dishId: String, recipes: List<Recipe>, known: Set<String>, home: Household, hasKitchen: Boolean): List<Recipe> =
    if (TWO_DISHES !in home.done || !hasKitchen) emptyList() else pairsKnown(recipes, known).filter { leadOf(it.id) == leadOf(dishId) }

/** The dishes from one land, for its bar in the book. */
data class LandPage(val land: Land, val dishes: List<BookEntry>)

/** A page for every land they know food from, in the order they lie along the Road. */
fun pagesOf(book: List<BookEntry>, lands: List<Land>): List<LandPage> =
    lands.map { land -> LandPage(land, book.filter { it.dish.landId == land.id }) }.filter { it.dishes.isNotEmpty() }

private fun servingsByGrade(dishId: String, cooked: List<PreparedFood>): Map<Int, Int> =
    cooked.filter { it.recipeId == dishId && it.quantity > 0 }.sortedByDescending { it.grade }.groupBy { it.grade }.mapValues { (_, same) -> same.sumOf { it.quantity } }

/** [skillXp] is what the player's skills add to the XP from this one. */
fun potState(
    entry: BookEntry, withCare: Boolean, hasKitchen: Boolean, rules: Cooking,
    fire: FireNow = FireNow(), isBig: Boolean = false, skillXp: Int = 0
): PotState {
    val skill = skill(rules, entry.xp, withCare, hasKitchen, entry.dish.fromLevel)
    val odds = chanceOfEach(rules, skill)
    val canBeBig = fire.perks[Perk.BIG_POT] > 0
    val pots = if (isBig && canBeBig) DOUBLE_BATCH else 1
    fun minutes(withCare: Boolean) = ceil(potMs(rules, withCare, entry.xp, entry.dish, fire, isBig = pots > 1) / 60_000.0).toInt()
    return PotState(
        entry, withCare, hasKitchen, skill, odds, xpFrom(rules, odds.keys.min(), withCare) + skillXp..xpFrom(rules, odds.keys.max(), withCare) + skillXp,
        quickMinutes = minutes(false), carefulMinutes = minutes(true), servings = servingsFrom(rules, withCare) * pots, pots = pots, canBeBig = canBeBig, aleFaster = fire.aleFaster
    )
}

/** What a dish does for anyone. How much depends on how well it's cooked. */
fun raises(boosts: List<String>): String = "Raises " + boosts.joinToString(", and half as much ") { STAT_NAMES[it] ?: it }
