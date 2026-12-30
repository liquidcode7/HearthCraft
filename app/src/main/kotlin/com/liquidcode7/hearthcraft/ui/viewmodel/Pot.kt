package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository

/** One ingredient of the pot, next to what's in the pantry. */
data class PotLine(val id: String, val need: Int, val have: Int) {
    val isEnough: Boolean get() = have >= need
}

fun potLines(needed: List<RecipeIngredient>, pantry: List<InventoryItem>): List<PotLine> =
    needed.map { ingredient ->
        PotLine(ingredient.id, ingredient.qty, have = pantry.find { it.ingredientId == ingredient.id }?.quantity ?: 0)
    }

fun List<PotLine>.forPots(pots: Int): List<PotLine> = map { it.copy(need = it.need * pots) }

/** Takes everything on the list out of the pantry. */
suspend fun InventoryRepository.takeLines(lines: List<PotLine>) = lines.forEach { removeIngredient(it.id, it.need) }
