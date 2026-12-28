package com.liquidcode7.hearthcraft.ui.screen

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
    private fun words(skill: Int, points: Int, vararg chosen: Int): String? =
        learnWords(OpenTree(fighter, chosen.map { red.skills[it].id }.toSet(), points, isAtCampfire = false) {}, red.skills[skill])

    @Test
    fun `it says what will happen before it does`() {
        assertEquals("Learn it", words(skill = 0, points = 1))
        assertEquals("Learn it, and what comes before it", words(skill = 2, points = 3))
        assertEquals("Swap to this side", words(skill = 3, points = 3, 0, 1))
        assertEquals("Give it up", words(skill = 1, points = 3, 0, 1))
        assertNull("not enough points", words(skill = 2, points = 2))
    }

    @Test
    fun `nobody gets more than three skills of one color, however they tap`() {
        for (color in fighter.colors) for (a in color.skills) for (b in color.skills) for (c in color.skills) {
            val chosen = listOf(a, b, c).fold(emptySet<String>()) { had, tapped -> fighter.tapped(tapped.id, had, 5) }
            assertTrue("$chosen", chosen.size <= 3)
        }
    }
}
