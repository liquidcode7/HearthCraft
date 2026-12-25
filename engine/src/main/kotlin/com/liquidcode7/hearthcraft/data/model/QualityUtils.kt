package com.liquidcode7.hearthcraft.data.model

import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// TUNING TABLES — set by Wes / the sim. Placeholders only; do not ship these
// values as final. Each constant is marked TODO:TUNE.
// ---------------------------------------------------------------------------

/** How much of the eater's own stat a dish adds, from Crude to Pristine. Starting values, to be tuned. */
private val FOOD_PERCENT = floatArrayOf(0.30f, 0.35f, 0.40f, 0.47f, 0.55f)

/** How much of the cold a Warmth draught keeps out, from Crude to Pristine. */
private val COLD_KEPT_OUT = floatArrayOf(0.60f, 0.70f, 0.80f, 0.90f, 1f)

// How far into a zone the best qualities open up. A cook arrives able to make Fine.
private const val SUPERB_LEVELS_IN = 4
private const val PRISTINE_LEVELS_IN = 8

// ---------------------------------------------------------------------------
// Public API
// ---------------------------------------------------------------------------

fun foodPercent(grade: Grade): Float = FOOD_PERCENT[grade.ordinal]

fun coldKeptOut(grade: Grade): Float = COLD_KEPT_OUT[grade.ordinal]

/** The best quality a cook can manage, going by how far they are past the level the recipe opens at. */
fun cookCeiling(cookLevel: Int, recipeUnlockLevel: Int): Grade {
    val levelsIn = cookLevel - recipeUnlockLevel
    return when {
        levelsIn >= PRISTINE_LEVELS_IN -> Grade.PRISTINE
        levelsIn >= SUPERB_LEVELS_IN   -> Grade.SUPERB
        else                           -> Grade.FINE
    }
}

/**
 * Resolve a dish's grade from its ingredient grades.
 *
 * The hero ingredient counts double; every supporting ingredient counts once.
 * Result is rounded half-up, then clamped by the cook ceiling.
 *
 * @param heroGrade        Grade of the recipe's designated hero ingredient.
 * @param supportingGrades Grades of all other (non-hero) ingredients.
 * @param cookLevel        Player's current cook level.
 * @param recipeUnlockLevel The recipe's minimum cook level.
 */
fun resolveDishGrade(
    heroGrade: Grade,
    supportingGrades: List<Grade>,
    cookLevel: Int,
    recipeUnlockLevel: Int
): Grade {
    val weightedSum = heroGrade.ordinal * 2 + supportingGrades.sumOf { it.ordinal }
    val weightDivisor = 2 + supportingGrades.size
    val rawOrdinal = (weightedSum.toFloat() / weightDivisor).roundToInt()
    val ceiling = cookCeiling(cookLevel, recipeUnlockLevel)
    return Grade.fromOrdinal(rawOrdinal.coerceAtMost(ceiling.ordinal))
}
