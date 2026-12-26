package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.COLD
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.POT_KINDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import com.liquidcode7.hearthcraft.data.model.potIngredients
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository.Companion.pairing

/** One dish in the kitchen's book. Until it's worked out, it's a gap with a clue. */
data class BookEntry(
    val dish: Recipe,
    val isKnown: Boolean,
    val lines: List<PotLine>,
    val plainName: String = ""   // what a wrong guess makes
) {
    val title: String get() = if (isKnown) dish.name else dish.unknownName

    /** What it's good for. An unknown draught doesn't say, because that would give away what a fight needs. */
    val effect: String?
        get() = when {
            dish.boosts.isNotEmpty() -> "Raises " + dish.boosts.joinToString(" and ") { STAT_NAMES[it] ?: it }
            isKnown && dish.hazardEffect == COLD -> "Keeps out the cold"
            else -> null
        }

    /** How many pots the pantry has enough for. */
    val pots: Int get() = lines.minOfOrNull { it.have / it.need } ?: 0
}

/** The open dish, with everything needed to cook it. */
data class PotState(
    val entry: BookEntry,
    val staple: String?,             // null until the player picks one
    val triedStaples: Set<String>,
    val quality: PotQuality,
    val practice: Int
) {
    val hasEverything: Boolean get() = entry.lines.all { it.isEnough }

    /** Only for a dish the player knows, and only if it could come out better. */
    val canCookWithCare: Boolean get() = practice > 0 && entry.isKnown && quality.grade != Grade.PRISTINE
}

fun mainsOf(ingredients: List<Ingredient>): List<String> = ingredients.filter { it.kind in POT_KINDS }.map { it.id }

/** Known dishes first, then the gaps. A draught's gap waits until the player has found what it's brewed from. */
fun kitchenBook(
    recipes: List<Recipe>,
    ingredients: List<Ingredient>,
    known: Set<String>,
    found: Set<String>,
    pantry: List<InventoryItem>,
    picked: Map<String, Grade> = emptyMap()
): List<BookEntry> {
    val mains = mainsOf(ingredients)
    return recipes.mapNotNull { dish ->
        val lead = dish.lead ?: return@mapNotNull null
        val isKnown = dish.id in known
        val isShown = isKnown || lead in mains || lead in found
        if (dish.plain || !isShown) null
        else BookEntry(
            dish, isKnown, potLines(potIngredients(lead, mains), pantry, picked),
            plainName = recipes.first { it.plain && it.lead == lead }.name
        )
    }.sortedByDescending { it.isKnown }
}

/** A known dish brings its own staple. A gap takes the player's pick, unless that one has already failed. */
fun stapleInPot(entry: BookEntry, picked: String?, tried: Set<String>): String? =
    if (entry.isKnown) entry.dish.staple
    else picked?.takeIf { pairing(entry.dish.lead.orEmpty(), it) !in tried }
