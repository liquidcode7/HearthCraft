package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository.Track
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What they can get better at besides fighting. Each has its own level and its own skills. */
@Serializable
enum class Craft(val label: String) {
    @SerialName("cooking") COOKING("Cooking"),
    @SerialName("gathering") GATHERING("Gathering"),
    @SerialName("gardening") GARDENING("Gardening")
}

/** What a skill changes. How much is in home_skills.json, and the note here says what that number is. */
@Serializable
enum class Perk {
    CAREFUL_FASTER, CHANGE_FASTER, BUSY_FASTER,     // percent
    BIG_POT,                                        // how long a double batch takes, in percent of one
    EXTRA_MEAL,                                     // chance
    GUEST_GOLD,                                     // times the usual
    GUEST_XP,
    GUEST_GIFT, EXTRA_KEPT,                         // chance
    TASTE_XP,
    SMOKED,                                         // how many a batch makes
    PLATE_MEALS,                                    // how many meals one extra does
    TRIPS_TO_LEARN, NEW_PLACE_MINUTES, QUICKEST_STOP, ROAD_MINUTES,
    ADD_IN_CHANCE, ADD_IN_PAIR, ODD_CORNERS, NOT_EMPTY_HANDED, CLIPPINGS,   // chance
    YEAST,                                          // percent of the usual chance
    COINS,                                          // chance
    CHOSEN,                                         // how many surprises they pick
    GROWS_FASTER,                                   // percent
    FRESH_XP,
    BASKETS,                                        // a day
    COMES_AGAIN,                                    // chance
    LEAF_MINUTES, JAR_PIPES, JARS,
    SECOND_JAR,                                     // chance
    ROSEHIPS, MUSTARD,                              // how many a bed gives
    DARK_COMB,                                      // chance
    HEDGE_HOURS
}

/** Everything their skills change. A perk nobody has put a point in is 0. */
data class Perks(private val amounts: Map<Perk, Int> = emptyMap()) {
    operator fun get(perk: Perk): Int = amounts[perk] ?: 0

    /** For a perk that takes the place of a rule: what the skill makes it, or [usual] without the skill. */
    fun or(perk: Perk, usual: Int): Int = amounts[perk] ?: usual
}

/** [amounts] and [words] go by how many points are in it: the first is for one. */
@Serializable
data class HomeSkill(val id: String, val name: String, val perk: Perk, val amounts: List<Int>, val words: List<String>)

@Serializable
data class HomeBranch(val name: String, val skills: List<HomeSkill>)

@Serializable
data class HomeTree(val craft: Craft, val branches: List<HomeBranch>) {
    val skills: List<HomeSkill> get() = branches.flatMap { it.skills }
}

/** Skills for cooking, gathering and gardening, from home_skills.json. Every level gives a point, and every skill takes up to two. */
@Serializable
data class HomeSkills(
    val topLevel: Int,          // the last level that gives a point
    val mostInASkill: Int,
    val trees: List<HomeTree>
) {
    fun tree(craft: Craft): HomeTree = trees.first { it.craft == craft }

    fun pointsAt(level: Int): Int = (level.coerceAtMost(topLevel) - 1).coerceAtLeast(0)

    fun pointsSpent(home: Household, craft: Craft): Int = tree(craft).skills.sumOf { home.pointsIn(it.id) }

    fun pointsLeft(home: Household, craft: Craft, level: Int): Int = pointsAt(level) - pointsSpent(home, craft)

    fun canAdd(home: Household, craft: Craft, skillId: String, level: Int): Boolean {
        val branch = tree(craft).branches.find { branch -> branch.skills.any { it.id == skillId } }?.skills ?: return false
        val before = branch.getOrNull(branch.indexOfFirst { it.id == skillId } - 1)
        return pointsLeft(home, craft, level) > 0 && home.pointsIn(skillId) < mostInASkill && (before == null || home.pointsIn(before.id) > 0)
    }

    /** Changes nothing when the point can't go there. */
    fun withPoint(home: Household, craft: Craft, skillId: String, level: Int): Household =
        if (canAdd(home, craft, skillId, level)) home.copy(craftPoints = home.craftPoints.plus(skillId, 1)) else home

    /** Once a day, so nobody feels they have to swap before every pot. */
    fun canTakeBack(home: Household, craft: Craft, today: Long): Boolean =
        pointsSpent(home, craft) > 0 && home.pointsBackOn[craft] != today

    /** Whether they know what a skill is. The first in a branch is never a secret, and a point in one shows the next. */
    fun isFound(home: Household, branch: HomeBranch, skill: HomeSkill): Boolean {
        val before = branch.skills.getOrNull(branch.skills.indexOf(skill) - 1)
        return before == null || home.pointsIn(before.id) > 0 || skill.id in home.skillsFound
    }

    /** They keep what they've found out. */
    fun takenBack(home: Household, craft: Craft, today: Long): Household =
        if (!canTakeBack(home, craft, today)) home
        else home.copy(
            craftPoints = home.craftPoints - tree(craft).skills.map { it.id }.toSet(), pointsBackOn = home.pointsBackOn + (craft to today),
            skillsFound = home.skillsFound + tree(craft).branches.flatMap { branch -> branch.skills.filter { isFound(home, branch, it) }.map { it.id } }
        )

    fun perksOf(home: Household): Perks = Perks(
        trees.flatMap { it.skills }.filter { home.pointsIn(it.id) > 0 }.associate { it.perk to it.amounts[home.pointsIn(it.id) - 1] }
    )
}

fun Household.pointsIn(skillId: String): Int = craftPoints[skillId] ?: 0

/** Gardening goes up at the same pace as gathering. */
fun levelOf(craft: Craft, state: PlayerState, cooking: Cooking): LevelProgress = when (craft) {
    Craft.COOKING   -> cookingLevel(cooking, state.cookingXp)
    Craft.GATHERING -> outdoorLevel(state.gatheringXp)
    Craft.GARDENING -> outdoorLevel(state.home.gardeningXp)
}

private fun outdoorLevel(xp: Int): LevelProgress {
    val level = PlayerRepository.levelForTotalXp(xp, Track.GATHERING)
    val start = PlayerRepository.totalXpForLevel(level, Track.GATHERING)
    return LevelProgress(level, xp - start, PlayerRepository.totalXpForLevel(level + 1, Track.GATHERING) - start)
}
