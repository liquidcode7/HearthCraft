package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import java.time.LocalDate

/** The day it is where the player lives, as a number that goes up by one each midnight. */
fun today(): Long = LocalDate.now().toEpochDay()

/** How much each dish has taught them, by dish. */
val PlayerState.learned: Map<String, Int> get() = countsFrom(practiceLearned)

/**
 * How many fresh lessons a dish has waiting. Each day brings a few more, and unused ones save up for a while.
 * Turning the phone's clock back never adds any.
 */
fun lessonsWaiting(rules: Cooking, state: PlayerState?, dishId: String, today: Long): Int {
    if (state == null || state.lessonsDay == 0L) return rules.lessonsPerDay     // nothing cooked yet
    val left = countsFrom(state.lessonsLeft)[dishId] ?: rules.lessonsPerDay
    val days = (today - state.lessonsDay).coerceIn(0L, rules.lessonDaysSaved.toLong()).toInt()
    return (left + days * rules.lessonsPerDay).coerceAtMost(rules.lessonsPerDay * rules.lessonDaysSaved)
}

/** The save once one lesson of [dishId] is used. Every dish is written down, so none of them loses what it had saved up. */
fun withLessonUsed(rules: Cooking, state: PlayerState, dishId: String, allDishes: List<String>, today: Long): PlayerState {
    val left = (allDishes + dishId).distinct().associateWith { lessonsWaiting(rules, state, it, today) - if (it == dishId) 1 else 0 }
    return state.copy(lessonsLeft = left.asText(), lessonsDay = maxOf(today, state.lessonsDay))
}

/** What one lesson teaches. The better the batch turns out, the more. */
fun lessonWorth(rules: Cooking, grade: Grade): Int = rules.lessonTeaches[grade.ordinal]

fun isMastered(rules: Cooking, learned: Int): Boolean = learned >= rules.practiceToMaster
