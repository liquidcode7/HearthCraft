package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.GearPattern
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Outfit
import com.liquidcode7.hearthcraft.data.model.STAT_NAMES
import kotlin.math.roundToInt

private fun pct(share: Float) = "${(share * 100).roundToInt()}%"

private fun span(shares: List<Float>, grade: Grade?) = if (grade == null) "${(shares.first() * 100).roundToInt()} to ${pct(shares.last())}" else pct(shares[grade.ordinal])

/** What a piece does. Without a [grade], it's the range from Crude to Pristine. */
fun GearRules.wordsFor(pattern: GearPattern, grade: Grade?): List<String> = listOf(
    if (pattern.slot == GearSlot.ARMOR) "${span(health, grade)} more health" else "Worn down ${span(steady, grade)} less",
    "Meals that raise ${STAT_NAMES[pattern.stat]} do ${span(meal, grade)} more"
)

/** For a matching armor and cloak, or null. */
fun GearRules.setWords(outfit: Outfit): String? = outfit.set?.let { set ->
    val stat = STAT_NAMES[patterns.first { it.set == set }.stat]
    "Both $set pieces: meals that raise $stat do another ${pct(bothMeal)} more"
}
