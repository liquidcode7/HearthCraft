package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.engine.SkillEffect
import org.junit.Assert.assertEquals
import org.junit.Test

/** Choosing skills: one tap fills the way to a skill, and one side closes the other. */
class SkillsTest {
    private fun skill(id: String, effect: SkillEffect = SkillEffect.HITS_HARDER, amount: Float = 0.1f) = Skill(id, id, "By {}.", effect, amount)
    private fun color(hue: SkillHue, letter: String) = SkillColor(hue, letter, skill("${letter}1"), listOf(skill("${letter}L1"), skill("${letter}L2")), listOf(skill("${letter}R1"), skill("${letter}R2")))
    private val tree = SkillTree("fighter", listOf(color(SkillHue.RED, "r"), color(SkillHue.GREEN, "g")))

    @Test
    fun `tapping the end of a side fills the way there`() {
        assertEquals(setOf("r1", "rL1", "rL2"), tree.tapped("rL2", emptySet(), points = 5))
    }

    @Test
    fun `it goes as far as the points do`() {
        assertEquals(setOf("r1", "rL1"), tree.tapped("rL2", emptySet(), points = 2))
        assertEquals("nothing left to spend", setOf("r1", "rL1"), tree.tapped("g1", setOf("r1", "rL1"), points = 2))
        assertEquals("none yet", emptySet<String>(), tree.tapped("g1", emptySet(), points = 0))
    }

    @Test
    fun `one side closes the other`() {
        assertEquals(setOf("r1", "rR1", "rR2"), tree.tapped("rR2", setOf("r1", "rL1", "rL2"), points = 3))
        assertEquals("only in that color", setOf("g1", "gL1", "r1", "rR1"), tree.tapped("rR1", setOf("g1", "gL1", "r1", "rL1"), points = 4))
    }

    @Test
    fun `tapping one they have gives it up, and whatever came after it`() {
        val all = setOf("r1", "rL1", "rL2", "g1")
        assertEquals(setOf("r1", "rL1", "g1"), tree.tapped("rL2", all, points = 5))
        assertEquals(setOf("r1", "g1"), tree.tapped("rL1", all, points = 5))
        assertEquals(setOf("g1"), tree.tapped("r1", all, points = 5))
    }

    @Test
    fun `the last skill comes after either side, and leaves with it`() {
        val whole = SkillTree("fighter", listOf(color(SkillHue.RED, "r").copy(last = skill("rEnd"))))
        val right = setOf("r1", "rR1", "rR2")
        assertEquals(right + "rEnd", whole.tapped("rEnd", right, points = 4))
        assertEquals("the left, if they've picked neither", setOf("r1", "rL1", "rL2", "rEnd"), whole.tapped("rEnd", emptySet(), points = 4))
        assertEquals("not enough points", right, whole.tapped("rEnd", right, points = 3))
        assertEquals("not open yet", right, whole.tapped("rEnd", right, points = 4, isLastOpen = false))
        assertEquals(right, whole.tapped("rEnd", right + "rEnd", points = 4))
        assertEquals("it stood on that side", setOf("r1", "rR1"), whole.tapped("rR2", right + "rEnd", points = 4))
        assertEquals("a new side starts without it", setOf("r1", "rL1", "rL2"), whole.tapped("rL2", right + "rEnd", points = 4))
        assertEquals(emptySet<String>(), whole.tapped("r1", right + "rEnd", points = 4))
    }

    @Test
    fun `the better version of a skill replaces the first`() {
        val up = SkillTree("fighter", listOf(SkillColor(SkillHue.GREEN, "g", skill("a"), listOf(skill("b", SkillEffect.GETS_UP, 0.25f), skill("c", SkillEffect.GETS_UP, 0.7f)), emptyList())))
        assertEquals(0.7f, up.effectsOf(setOf("a", "b", "c")).getValue(SkillEffect.GETS_UP), 0f)
        assertEquals(0.25f, up.effectsOf(setOf("a", "b")).getValue(SkillEffect.GETS_UP), 0f)
    }

    @Test
    fun `points come at the levels that give them, and the amount goes in the words`() {
        val trees = SkillTrees(listOf(2, 4, 6), listOf(tree))
        assertEquals(listOf(0, 1, 1, 2, 3), listOf(1, 2, 3, 4, 9).map(trees::pointsAt))
        assertEquals("By 10%.", skill("x").words)
    }
}
