package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import com.liquidcode7.hearthcraft.data.model.resolveDishGrade
import com.liquidcode7.hearthcraft.data.model.servedGrade
import com.liquidcode7.hearthcraft.data.repository.InventoryRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import kotlin.random.Random

/** One ingredient of the pot, next to what's in the pantry. */
data class PotLine(
    val id: String,
    val need: Int,
    val have: Int,
    val choices: List<Grade>,   // qualities there's enough of to use on their own
    val chosen: Grade?,         // null means a mix, worst first
    val countsAs: Grade         // a mix is only as good as the worst thing in it
) {
    val isEnough: Boolean get() = have >= need
}

data class PotQuality(val grade: Grade, val isCapped: Boolean)

/** Uses the quality the player picked, or else the worst there's enough of, to save the good ones. */
fun potLines(needed: List<RecipeIngredient>, pantry: List<InventoryItem>, picked: Map<String, Grade>): List<PotLine> =
    needed.map { ingredient ->
        val stock = pantry.filter { it.ingredientId == ingredient.id && it.quantity > 0 }
        val choices = stock.filter { it.quantity >= ingredient.qty }.map { Grade.fromOrdinal(it.grade) }.sorted()
        val chosen = picked[ingredient.id]?.takeIf { it in choices } ?: choices.firstOrNull()
        PotLine(
            id = ingredient.id,
            need = ingredient.qty,
            have = stock.sumOf { it.quantity },
            choices = choices,
            chosen = chosen,
            countsAs = chosen ?: Grade.fromOrdinal(stock.minOfOrNull { it.grade } ?: 0)
        )
    }

/** The quality this pot will come out at. The lead is always the first line, and counts double. */
fun potQuality(dish: Recipe, lines: List<PotLine>, cookLevel: Int): PotQuality {
    val lead = lines.first().countsAs
    val others = lines.drop(1).map { it.countsAs }
    val cooked = resolveDishGrade(lead, others, cookLevel, dish.cookLevel)
    val uncapped = resolveDishGrade(lead, others, cookLevel = Int.MAX_VALUE, dish.cookLevel)
    return PotQuality(servedGrade(dish, cooked), isCapped = cooked < uncapped)
}

/**
 * Cooking with care: a chance, out of 100, of one step better than planned. It can beat the
 * limit set by the cooking level. That's what makes it worth saving up for.
 */
fun cookWithCare(planned: Grade, practice: Int, random: Random = Random.Default): Grade =
    if (random.nextInt(PlayerRepository.MAX_PRACTICE) < practice) oneBetter(planned) else planned

fun oneBetter(grade: Grade): Grade = Grade.entries.getOrElse(grade.ordinal + 1) { grade }

/** Takes everything on the list out of the pantry. */
suspend fun InventoryRepository.takeLines(lines: List<PotLine>) = lines.forEach { line ->
    if (line.chosen != null) removeIngredient(line.id, line.chosen.ordinal, line.need)
    else removeIngredient(line.id, line.need)
}
