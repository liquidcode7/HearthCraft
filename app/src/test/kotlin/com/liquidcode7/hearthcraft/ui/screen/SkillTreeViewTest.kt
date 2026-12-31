package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.SkillTree
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the button under someone's skill tree offers. */
class SkillTreeViewTest {
    private val trees = Json.decodeFromString<SkillTrees>(javaClass.classLoader!!.getResourceAsStream("data/skills.json")!!.bufferedReader().readText())
    private val fighter = trees.of("fighter")!!
    private val red = fighter.colors.first()
    private fun words(skill: Int, points: Int, vararg chosen: Int, lastFromLevel: Int? = null): String? =
        learnWords(OpenTree(fighter, chosen.map { red.skills[it].id }.toSet(), points, lastFromLevel, isAtCampfire = false) {}, red.skills[skill])

    @Test
    fun `it says what will happen before it does`() {
        assertEquals("Learn it", words(skill = 0, points = 1))
        assertNull("too far off to make out", words(skill = 2, points = 3))
        assertEquals("Swap to this side", words(skill = 3, points = 3, 0, 1))
        assertEquals("Give it up", words(skill = 1, points = 3, 0, 1))
        assertNull("not enough points", words(skill = 1, points = 1, 0))
        assertEquals("Learn it", words(5, 4, 0, 3, 4))
        assertNull("the last one isn't open", words(5, 4, 0, 3, 4, lastFromLevel = 12))
        assertEquals("Opens at level 12", closedWords(OpenTree(fighter, emptySet(), 5, lastFromLevel = 12, isAtCampfire = false) {}, red.last!!))
    }

    @Test
    fun `a skill gets clearer as they learn the ones before it`() {
        fun steps(vararg chosen: Int) = red.skills.map { fighter.stepsOff(it.id, chosen.map { i -> red.skills[i].id }.toSet(), emptySet()) }
        assertEquals(listOf(0, 1, 2, 1, 2, 3), steps())
        assertEquals("both sides show together", listOf(0, 0, 1, 0, 1, 2), steps(0))
        assertEquals("only the side they climbed", listOf(0, 0, 0, 0, 1, 1), steps(0, 1))
        assertEquals(listOf(0, 0, 0, 0, 1, 0), steps(0, 1, 2))
        val seen = listOf(0, 1, 2, 3).map(::clearness)
        assertEquals(1f, seen[0])
        assertTrue("$seen", seen[0] > seen[1] && seen[1] > seen[2] && seen[2] == seen[3] && seen[3] > 0f)
    }

    @Test
    fun `what they have seen stays clear after they give it up`() {
        val had = red.skills.take(3).map { it.id }.toSet()
        val found = fighter.found(had, emptySet())
        assertEquals("the ones they had, and what those led to", listOf(0, 0, 0, 0, 1, 0), red.skills.map { fighter.stepsOff(it.id, emptySet(), found) })
        fun open(points: Int, chosen: Set<String> = emptySet(), found: Set<String>) = OpenTree(fighter, chosen, points, lastFromLevel = null, isAtCampfire = false, found = found) {}
        assertEquals("one tap goes all the way back", "Learn it, and what comes before it", learnWords(open(3, found = found), red.skills[2]))
        assertNull(learnWords(open(2, found = found), red.skills[2]))
        // They saw the last one from the right, but one tap would climb the left, which they've never seen.
        val right = fighter.found(listOf(0, 3, 4, 5).map { red.skills[it].id }.toSet(), emptySet())
        assertNull("never teaches one they haven't seen", learnWords(open(8, found = right), red.skills[5]))
        assertEquals("Learn the one before it first", closedWords(open(8, found = right), red.skills[5]))
    }

    @Test
    fun `either skill for a place counts as learning it`() {
        val captain = trees.of("captain")!!
        val yellow = captain.colors.last()
        assertEquals(0, captain.stepsOff("called_back", setOf(yellow.first.id), emptySet()))
        assertEquals(0, captain.stepsOff("inspiring", setOf(yellow.first.id, "called_back"), emptySet()))
    }

    @Test
    fun `it says how many points are left and when the next one comes`() {
        fun left(points: Int, vararg chosen: Int) = OpenTree(fighter, chosen.map { red.skills[it].id }.toSet(), points, lastFromLevel = 12, isAtCampfire = false) {}.unspent
        assertEquals(3, left(5, 0, 1))
        assertEquals(0, left(1, 0))
        assertEquals(0, left(0))
        assertEquals(listOf(2, 4, 12, 18, 22, 25, 28, null), listOf(1, 2, 8, 17, 18, 22, 25, 28).map(trees::nextPointAfter))
    }

    @Test
    fun `both skills for one place show together, and only once the second one can be learned`() {
        val captain = trees.of("captain")!!
        fun names(tree: SkillTree, id: String) = choicesAt(tree, id).map { it.name }
        assertEquals(listOf("Avenged", "Called back"), names(captain, "avenged"))
        assertEquals("the same order whichever they look at", names(captain, "avenged"), names(captain, "called_back"))
        assertEquals(emptyList<String>(), names(captain, "lifted"))
        assertEquals("before the Rider goes by", emptyList<String>(), names(captain.knownTo(emptySet()), "avenged"))
    }

    @Test
    fun `nobody gets both sides of a color, however they tap`() {
        for (color in fighter.colors) for (a in color.skills) for (b in color.skills) for (c in color.skills) {
            val chosen = listOf(a, b, c).fold(emptySet<String>()) { had, tapped -> fighter.tapped(tapped.id, had, 5) }
            assertTrue("$chosen", color.left.none { it.id in chosen } || color.right.none { it.id in chosen })
            assertTrue("$chosen", chosen.size <= 4 && (color.last!!.id !in chosen || chosen.size == 4))
        }
    }
}
