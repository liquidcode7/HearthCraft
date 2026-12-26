package com.liquidcode7.hearthcraft.data.model

// ---------------------------------------------------------------------------
// TUNING TABLES — set by Wes / the sim. Placeholders only; do not ship these
// values as final. Each constant is marked TODO:TUNE.
// ---------------------------------------------------------------------------

/** How much of the eater's own stat a dish adds, from Crude to Pristine. Starting values, to be tuned. */
private val FOOD_PERCENT = floatArrayOf(0.30f, 0.35f, 0.40f, 0.47f, 0.55f)

/** How much of the cold Warmth keeps out, from Crude to Pristine. */
private val COLD_KEPT_OUT = floatArrayOf(0.60f, 0.70f, 0.80f, 0.90f, 1f)

// ---------------------------------------------------------------------------
// Public API
// ---------------------------------------------------------------------------

fun foodPercent(grade: Grade): Float = FOOD_PERCENT[grade.ordinal]

fun coldKeptOut(grade: Grade): Float = COLD_KEPT_OUT[grade.ordinal]
