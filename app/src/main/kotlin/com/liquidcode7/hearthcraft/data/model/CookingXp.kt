package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** All their cooking XP. It's saved by the dish it came from, the way it was when each dish had its own. */
val PlayerState.cookingXp: Int get() = countsFrom(practiceLearned).values.sum()

/** What a batch gives. With care, better food gives more. Cooking quickly gives next to nothing, or doing it over and over would be the fastest way to learn. */
fun xpFrom(rules: Cooking, grade: Grade, withCare: Boolean): Int = if (withCare) rules.carefulXp[grade.ordinal] else rules.quickXp
