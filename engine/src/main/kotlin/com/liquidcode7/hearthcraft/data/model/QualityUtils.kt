package com.liquidcode7.hearthcraft.data.model

import kotlin.math.roundToInt
import kotlin.random.Random

// ---------------------------------------------------------------------------
// TUNING TABLES — set by Wes / the sim. Placeholders only; do not ship these
// values as final. Each constant is marked TODO:TUNE.
// ---------------------------------------------------------------------------

/**
 * Weighted gather distribution per gathering level.
 * Each inner array is [Crude, Common, Fine, Superb, Pristine] weights (must sum to 100).
 * Index = gatheringLevel (0-based). Add more rows as levels expand.
 * TODO:TUNE — all values below are placeholder.
 */
private val GATHER_DISTRIBUTION: Array<IntArray> = arrayOf(
    intArrayOf(50, 30, 15, 4, 1),  // level 0
    intArrayOf(40, 32, 20, 6, 2),  // level 1
    intArrayOf(28, 32, 26, 10, 4), // level 2
    intArrayOf(18, 28, 30, 17, 7), // level 3
    intArrayOf(10, 22, 32, 24, 12),// level 4
    intArrayOf(5,  18, 30, 30, 17),// level 5
    intArrayOf(2,  13, 28, 35, 22),// level 6
    intArrayOf(1,  9,  25, 38, 27),// level 7
)

/** How much of the eater's own stat a dish adds, from Crude to Pristine. Starting values, to be tuned. */
private val FOOD_PERCENT = floatArrayOf(0.30f, 0.35f, 0.40f, 0.47f, 0.55f)

// How far into a zone the best qualities open up. A cook arrives able to make Fine.
private const val SUPERB_LEVELS_IN = 4
private const val PRISTINE_LEVELS_IN = 8

// ---------------------------------------------------------------------------
// Public API
// ---------------------------------------------------------------------------

/**
 * Roll one grade for a gather session.
 *
 * @param gatheringLevel  The player's current gathering level (0-based).
 * @param aidUplift       If a gathering aid is active, shift the distribution
 *                        this many levels upward (clamps to table bounds).
 *                        TODO: hook up to real gathering-aid data once the
 *                        aid acquisition design is complete.
 * @param random          Injectable for testing.
 */
fun rollGrade(
    gatheringLevel: Int,
    aidUplift: Int = 0,
    random: Random = Random.Default
): Grade {
    val effectiveLevel = (gatheringLevel + aidUplift).coerceIn(0, GATHER_DISTRIBUTION.lastIndex)
    val weights = GATHER_DISTRIBUTION[effectiveLevel]
    val roll = random.nextInt(100)
    var cumulative = 0
    for (i in weights.indices) {
        cumulative += weights[i]
        if (roll < cumulative) return Grade.fromOrdinal(i)
    }
    return Grade.PRISTINE // unreachable if weights sum to 100
}

fun foodPercent(grade: Grade): Float = FOOD_PERCENT[grade.ordinal]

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
