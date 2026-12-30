package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.SkillEffect
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** Everyone's skills, from skills.json. [pointLevels] are the levels that give a point. */
@Serializable
data class SkillTrees(val pointLevels: List<Int>, val trees: List<SkillTree>, val lastFromLevel: Int = 1) {
    /** Null for whoever hasn't got one yet. */
    fun of(role: String): SkillTree? = trees.find { it.role == role.lowercase() }

    fun pointsAt(level: Int): Int = pointLevels.count { it <= level }

    /** The level their next point comes at, or null once they have them all. */
    fun nextPointAfter(level: Int): Int? = pointLevels.firstOrNull { it > level }

    /** The skill at the end of each color waits until they've come this far. */
    fun isLastOpenAt(level: Int): Boolean = level >= lastFromLevel
}

@Serializable
data class SkillTree(val role: String, val colors: List<SkillColor>) {
    val skills: List<Skill> get() = colors.flatMap { it.skills }

    /** The tree without any second choice that hasn't been opened yet. [done] is everything they've done. */
    fun knownTo(done: Set<String>): SkillTree {
        fun List<Skill>.known() = map { if (it.swap == null || it.swap.needs.isEmpty() || it.swap.needs in done) it else it.copy(swap = null) }
        return copy(colors = colors.map { it.copy(left = it.left.known(), right = it.right.known()) })
    }

    /** The skill in the same place that they'd have to give up for this one. Null for most. */
    fun otherChoice(id: String): Skill? = colors.flatMap { it.places }.find { it.id == id || it.swap?.id == id }?.let { if (it.id == id) it.swap else it }

    /** What the chosen skills do. The second skill on a side can be a better version of the first, so the last one counts. */
    fun effectsOf(chosen: Set<String>): Map<SkillEffect, Float> = skills.filter { it.id in chosen }.associate { it.effect to it.amount }

    /**
     * What's chosen after tapping a skill. Tapping one they don't have fills the way to it as far as [points] go, and lets go
     * of the other side of that color. Tapping one they have gives it up, with whatever comes after it. The last skill of a
     * color comes after either side, once [isLastOpen]. Where there are two to choose from, tapping one gives up the other.
     */
    fun tapped(id: String, chosen: Set<String>, points: Int, isLastOpen: Boolean = true): Set<String> {
        val other = otherChoice(id)?.id
        if (other != null && other in chosen) return chosen - other + id
        // Worked out as if every place had only its first skill, then put back.
        val seconds = colors.flatMap { it.places }.mapNotNull { place -> place.swap?.let { it.id to place.id } }.toMap()
        val after = tappedPlace(seconds[id] ?: id, chosen.map { seconds[it] ?: it }.toSet(), points, isLastOpen)
        val worn = seconds.filterKeys { it in chosen || it == id }.entries.associate { (second, first) -> first to second }
        return after.map { worn[it] ?: it }.toSet()
    }

    /** How many skills off this one is from being clear to them. Zero for any they've [found], or could learn next. */
    fun stepsOff(id: String, chosen: Set<String>, found: Set<String>): Int = waysTo(id).minOf { way ->
        way.indices.count { i -> !way[i].isIn(found) && !way.take(i).all { it.isIn(chosen) } }
    }

    /** Every skill they've seen clearly, now or before, so giving one up doesn't make them forget. */
    fun found(chosen: Set<String>, before: Set<String>): Set<String> = before + skills.map { it.id }.filter { stepsOff(it, chosen, before) == 0 }

    /** The places they'd climb through to get to this skill, and its own. Either side leads to the last one. */
    private fun waysTo(id: String): List<List<Skill>> {
        val color = colors.first { color -> color.places.any { it.isIn(setOf(id)) } }
        val ways = listOf(color.left, color.right).map { listOf(color.first) + it + listOfNotNull(color.last) }
        return ways.filter { way -> way.any { it.isIn(setOf(id)) } }.map { way -> way.take(way.indexOfFirst { it.isIn(setOf(id)) } + 1) }
    }

    /** Whether [ids] has either of the skills that can go in this place. */
    private fun Skill.isIn(ids: Set<String>): Boolean = id in ids || swap?.id in ids

    private fun tappedPlace(id: String, chosen: Set<String>, points: Int, isLastOpen: Boolean): Set<String> {
        val color = colors.first { color -> color.places.any { it.id == id } }
        val isLast = id == color.last?.id
        val isRight = color.right.any { it.id == id || (isLast && it.id in chosen) }
        val side = if (isRight) color.right else color.left
        val wayTo = (listOf(color.first) + side + listOfNotNull(color.last)).map { it.id }
        if (id in chosen) return chosen - (if (id == color.first.id) color.places.map { it.id } else wayTo.dropWhile { it != id }).toSet()

        if (isLast && !isLastOpen) return chosen

        // Leaving a side leaves the last skill too, because it stood on that side.
        val otherSide = ((if (isRight) color.left else color.right) + listOfNotNull(color.last)).map { it.id }.toSet()
        val kept = if (id == color.first.id) chosen else chosen - otherSide
        val wanted = wayTo.take(wayTo.indexOf(id) + 1).filter { it !in kept }.take(points - kept.size)
        return if (wanted.isEmpty()) chosen else kept + wanted
    }
}

/** One color: a first skill, then two more on the left or on the right, never both, then a last one that either side leads to. */
@Serializable
data class SkillColor(val color: SkillHue, val name: String, val first: Skill, val left: List<Skill>, val right: List<Skill>, val last: Skill? = null) {
    /** Every place on this color's tree, by the first skill that can go there. */
    val places: List<Skill> get() = listOf(first) + left + right + listOfNotNull(last)
    val skills: List<Skill> get() = places.flatMap { listOfNotNull(it, it.swap) }

    /** The same tree with whichever skill they chose in each place. */
    fun asChosen(chosen: Set<String>): SkillColor {
        fun worn(skill: Skill) = skill.swap?.takeIf { it.id in chosen } ?: skill
        return copy(first = worn(first), left = left.map(::worn), right = right.map(::worn), last = last?.let(::worn))
    }
}

@Serializable
enum class SkillHue { RED, GREEN, YELLOW }

/** [text] can have {} in it, for where the amount goes. [swap] can go in the same place instead, one or the other, once [needs] is done. */
@Serializable
data class Skill(val id: String, val name: String, val text: String, val effect: SkillEffect, val amount: Float, val swap: Skill? = null, val needs: String = "") {
    val words: String get() = text.replace("{}", "${(amount * 100).roundToInt()}%")
}
