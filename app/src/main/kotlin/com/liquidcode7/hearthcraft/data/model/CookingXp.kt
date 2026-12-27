package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState

/** The XP they have with each dish, by dish. */
val PlayerState.dishXp: Map<String, Int> get() = countsFrom(practiceLearned)

/** What a batch gives. With care, better food gives more. Cooking quickly gives next to nothing, or doing it over and over would be the fastest way to learn. */
fun xpFrom(rules: Cooking, grade: Grade, withCare: Boolean): Int = if (withCare) rules.carefulXp[grade.ordinal] else rules.quickXp

fun isMastered(rules: Cooking, xp: Int): Boolean = xp >= rules.xpToMaster
