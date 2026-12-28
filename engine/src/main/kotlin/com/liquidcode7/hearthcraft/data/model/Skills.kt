package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.SkillEffect
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** Everyone's skills, from skills.json. [pointLevels] are the levels that give a point. */
@Serializable
data class SkillTrees(val pointLevels: List<Int>, val trees: List<SkillTree>) {
    /** Null for whoever hasn't got one yet. */
    fun of(role: String): SkillTree? = trees.find { it.role == role.lowercase() }

    fun pointsAt(level: Int): Int = pointLevels.count { it <= level }
}

@Serializable
data class SkillTree(val role: String, val colors: List<SkillColor>) {
    val skills: List<Skill> get() = colors.flatMap { it.skills }

    /** What the chosen skills do. The second skill on a side can be a better version of the first, so the last one counts. */
    fun effectsOf(chosen: Set<String>): Map<SkillEffect, Float> = skills.filter { it.id in chosen }.associate { it.effect to it.amount }

    /**
     * What's chosen after tapping a skill. Tapping one they don't have fills the way to it as far as [points] go, and lets go
     * of the other side of that color. Tapping one they have gives it up, with whatever comes after it.
     */
    fun tapped(id: String, chosen: Set<String>, points: Int): Set<String> {
        val color = colors.first { color -> color.skills.any { it.id == id } }
        val side = if (color.right.any { it.id == id }) color.right else color.left
        val wayTo = (listOf(color.first) + side).map { it.id }
        if (id in chosen) return chosen - (if (id == color.first.id) color.skills.map { it.id } else wayTo.dropWhile { it != id }).toSet()

        val otherSide = (if (side === color.right) color.left else color.right).map { it.id }.toSet()
        val kept = if (id == color.first.id) chosen else chosen - otherSide
        val wanted = wayTo.take(wayTo.indexOf(id) + 1).filter { it !in kept }.take(points - kept.size)
        return if (wanted.isEmpty()) chosen else kept + wanted
    }
}

/** One color: a first skill, then two more on the left or on the right, never both. */
@Serializable
data class SkillColor(val color: SkillHue, val name: String, val first: Skill, val left: List<Skill>, val right: List<Skill>) {
    val skills: List<Skill> get() = listOf(first) + left + right
}

@Serializable
enum class SkillHue { RED, GREEN, YELLOW }

/** [text] can have {} in it, for where the amount goes. */
@Serializable
data class Skill(val id: String, val name: String, val text: String, val effect: SkillEffect, val amount: Float) {
    val words: String get() = text.replace("{}", "${(amount * 100).roundToInt()}%")
}
