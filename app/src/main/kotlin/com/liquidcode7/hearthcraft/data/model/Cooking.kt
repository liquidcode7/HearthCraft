package com.liquidcode7.hearthcraft.data.model

import kotlinx.serialization.Serializable
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

private const val SURE = 100

/**
 * How cooking works, from cooking.json. The cooking level, care and a proper kitchen add up to one number
 * out of 100, and that number sets the odds.
 */
@Serializable
data class Cooking(
    val quickMinutes: Int,
    val carefulMinutes: Int,
    val quickMinutesAtTop: Int,     // at the top level
    val carefulMinutesAtTop: Int,
    val quickServings: Int,
    val carefulServings: Int,
    val firstCarefulMinutes: Int,   // a new cook's first few careful batches, so nobody waits long on day one
    val firstXp: Int,               // until they have this much XP
    val firstLevelXp: Int,          // from level 1 to 2
    val levelCurve: Double,         // how much more each level after that takes
    val topLevel: Int,              // as far as the game goes for now
    val levelsPerLand: Int,         // each land has food for this many levels, and its first level is quick again
    val carefulXp: List<Int>,       // what a careful batch gives, Crude to Pristine
    val quickXp: Int,
    val perLevel: Int,              // what each cooking level adds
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

/** Every land takes about as long as the last, so the climb starts over at each one. */
private fun xpToNextLevel(rules: Cooking, level: Int): Int {
    val inThisLand = if (level < rules.levelsPerLand) level else level % rules.levelsPerLand + 1
    return (rules.firstLevelXp * inThisLand.toDouble().pow(rules.levelCurve)).roundToInt()
}

/** All the XP it takes to get to [level]. */
fun cookingXpForLevel(rules: Cooking, level: Int): Int = (1 until level).sumOf { xpToNextLevel(rules, it) }

/** One level for all their cooking, and how far they are toward the next. */
fun cookingLevel(rules: Cooking, xp: Int): LevelProgress {
    var level = 1
    var left = xp
    while (level < rules.topLevel && left >= xpToNextLevel(rules, level)) left -= xpToNextLevel(rules, level++)
    return if (level == rules.topLevel) LevelProgress(level, 0, 0) else LevelProgress(level, left, xpToNextLevel(rules, level))
}

/** How many of their levels help with food whose land starts [fromLevel]. */
private fun levelsThatHelp(rules: Cooking, xp: Int, fromLevel: Int): Int =
    (cookingLevel(rules, xp).level - fromLevel).coerceIn(0, rules.levelsPerLand)

/** What their level adds to the number behind a pot. */
fun skillFromLevel(rules: Cooking, xp: Int, fromLevel: Int = 0): Int = levelsThatHelp(rules, xp, fromLevel) * rules.perLevel

/** This food has nothing more to teach. Food from the next land does. */
fun isTopLevel(rules: Cooking, xp: Int, fromLevel: Int = 0): Boolean = levelsThatHelp(rules, xp, fromLevel) == rules.levelsPerLand

/** The one number behind a pot. */
fun skill(rules: Cooking, xp: Int, withCare: Boolean, hasKitchen: Boolean, fromLevel: Int = 0): Int =
    skillFromLevel(rules, xp, fromLevel) + (if (withCare) rules.care else 0) + (if (hasKitchen) rules.kitchen else 0)

/** Their first careful batches are short. */
fun isNewCook(rules: Cooking, xp: Int): Boolean = xp < rules.firstXp

/** How long a pot takes. Every level brings it down a little. */
fun cookMinutes(rules: Cooking, withCare: Boolean, xp: Int, fromLevel: Int = 0): Int {
    if (withCare && isNewCook(rules, xp)) return rules.firstCarefulMinutes
    val first = if (withCare) rules.carefulMinutes else rules.quickMinutes
    val atTop = if (withCare) rules.carefulMinutesAtTop else rules.quickMinutesAtTop
    return first - (first - atTop) * (levelsThatHelp(rules, xp, fromLevel).coerceAtLeast(1) - 1) / (rules.levelsPerLand - 1)
}

fun servingsFrom(rules: Cooking, withCare: Boolean): Int = if (withCare) rules.carefulServings else rules.quickServings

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
fun usualBest(rules: Cooking, xp: Int, hasKitchen: Boolean, fromLevel: Int = 0): Grade {
    val skill = skill(rules, xp, withCare = true, hasKitchen, fromLevel)
    return rules.odds.lastOrNull { it.chanceAt(skill) >= SURE / 2 }?.grade ?: Grade.COMMON
}
