package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt
import kotlin.random.Random

private const val SURE = 100

/**
 * How cooking works, from cooking.json. Practice, care and a proper kitchen add up to one number
 * out of 100, and that number sets the odds.
 */
@Serializable
data class Cooking(
    val quickMinutes: Int,
    val carefulMinutes: Int,
    val quickMinutesMastered: Int,      // once a dish has all its practice
    val carefulMinutesMastered: Int,
    val practiceToMaster: Int,
    val lessonsPerDay: Int,         // for each dish. A batch only teaches when it has a fresh lesson
    val lessonDaysSaved: Int,       // unused lessons save up for this many days
    val lessonTeaches: List<Int>,   // practice from one lesson, Crude to Pristine
    val mostPractice: Int,
    val care: Int,                  // what cooking with care adds
    val kitchen: Int,               // what a proper kitchen adds
    val odds: List<QualityOdds>     // plainest first. Whatever they don't cover comes out Common
)

/** The chance of this quality or better: [chanceThere] once the number reaches [from], climbing steadily to [chanceAt100]. */
@Serializable
data class QualityOdds(val grade: Grade, val from: Int, val chanceThere: Int, val chanceAt100: Int)

private fun QualityOdds.chanceAt(skill: Int): Int {
    if (skill < from) return 0
    val climbed = (skill - from).toFloat() / (SURE - from)
    return (chanceThere + (chanceAt100 - chanceThere) * climbed).roundToInt()
}

fun practiceFrom(rules: Cooking, learned: Int): Int = minOf(rules.mostPractice, learned * rules.mostPractice / rules.practiceToMaster)

/** The one number behind a pot. */
fun skill(rules: Cooking, learned: Int, withCare: Boolean, hasKitchen: Boolean): Int =
    practiceFrom(rules, learned) + (if (withCare) rules.care else 0) + (if (hasKitchen) rules.kitchen else 0)

/** How long a pot takes. Practice brings it down a minute at a time. */
fun cookMinutes(rules: Cooking, withCare: Boolean, learned: Int): Int {
    val first = if (withCare) rules.carefulMinutes else rules.quickMinutes
    val mastered = if (withCare) rules.carefulMinutesMastered else rules.quickMinutesMastered
    return first - (first - mastered) * practiceFrom(rules, learned) / rules.mostPractice
}

/** The chance of each quality, out of 100. They add up to 100, and anything that can't happen is left out. */
fun chanceOfEach(rules: Cooking, skill: Int): Map<Grade, Int> {
    val orBetter = listOf(Grade.COMMON to SURE) + rules.odds.map { it.grade to it.chanceAt(skill) }
    return orBetter
        .mapIndexed { i, (grade, chance) -> grade to chance - (orBetter.getOrNull(i + 1)?.second ?: 0) }
        .filter { (_, chance) -> chance > 0 }
        .toMap()
}

fun cookPot(rules: Cooking, skill: Int, random: Random = Random.Default): Grade {
    val roll = random.nextInt(SURE)
    return rules.odds.lastOrNull { roll < it.chanceAt(skill) }?.grade ?: Grade.COMMON
}

/** The best quality a careful cook gets at least half the time. */
fun usualBest(rules: Cooking, learned: Int, hasKitchen: Boolean): Grade {
    val skill = skill(rules, learned, withCare = true, hasKitchen)
    return rules.odds.lastOrNull { it.chanceAt(skill) >= SURE / 2 }?.grade ?: Grade.COMMON
}
