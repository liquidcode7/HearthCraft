package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository
import com.liquidcode7.hearthcraft.data.repository.PlayerRepository.Track
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TODAY = 100L

class HomeSkillsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val skills: HomeSkills = json.decodeFromString(read("home_skills"))
    private val cooking: Cooking = json.decodeFromString(read("cooking"))
    private val fire = skills.tree(Craft.COOKING).branches.first().skills

    private fun Household.with(vararg ids: String, level: Int = 20, craft: Craft = Craft.COOKING): Household =
        ids.fold(this) { home, id -> this@HomeSkillsTest.skills.withPoint(home, craft, id, level) }

    @Test
    fun `there's a point at every level from 2 to 25, and none after`() {
        assertEquals(0, skills.pointsAt(1))
        assertEquals(1, skills.pointsAt(2))
        assertEquals("the end of Bree-land", 9, skills.pointsAt(10))
        assertEquals(19, skills.pointsAt(20))
        assertEquals("enough to fill one tree", skills.trees.first().skills.size * skills.mostInASkill, skills.pointsAt(25))
        assertEquals("gathering goes on past 25", 24, skills.pointsAt(60))
    }

    @Test
    fun `each tree has three branches of four, and the last one can't be filled along with the rest`() {
        assertEquals(Craft.entries.toSet(), skills.trees.map { it.craft }.toSet())
        skills.trees.forEach { tree ->
            assertEquals(listOf(4, 4, 4), tree.branches.map { it.skills.size })
            assertTrue(tree.skills.size * skills.mostInASkill > skills.pointsAt(20))
        }
        val all = skills.trees.flatMap { it.skills }
        assertEquals("every perk belongs to one skill", Perk.entries.toSet(), all.map { it.perk }.toSet())
        assertEquals(Perk.entries.size, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { assertEquals(it.id, listOf(2, 2), listOf(it.amounts.size, it.words.size)) }
    }

    @Test
    fun `a skill needs a point in the one before it, and holds two`() {
        val (coals, change) = fire
        assertFalse(skills.canAdd(Household(), Craft.COOKING, change.id, level = 20))
        assertTrue(skills.canAdd(Household(), Craft.COOKING, coals.id, level = 20))
        val one = Household().with(coals.id)
        assertTrue(skills.canAdd(one, Craft.COOKING, change.id, level = 20))
        val two = one.with(coals.id)
        assertFalse(skills.canAdd(two, Craft.COOKING, coals.id, level = 20))
        assertEquals("a third point goes nowhere", two, two.with(coals.id))
    }

    @Test
    fun `points can't be spent twice, and each craft has its own`() {
        val spent = Household().with(fire[0].id, level = 2)
        assertEquals(0, skills.pointsLeft(spent, Craft.COOKING, level = 2))
        assertFalse(skills.canAdd(spent, Craft.COOKING, fire[1].id, level = 2))
        assertEquals(1, skills.pointsLeft(spent, Craft.GATHERING, level = 2))
        assertFalse("not in that tree", skills.canAdd(spent, Craft.GATHERING, fire[1].id, level = 5))
    }

    @Test
    fun `what a skill does goes by its points, and is nothing without one`() {
        assertEquals(0, skills.perksOf(Household())[Perk.CAREFUL_FASTER])
        assertEquals(5, skills.perksOf(Household().with(fire[0].id))[Perk.CAREFUL_FASTER])
        assertEquals(10, skills.perksOf(Household().with(fire[0].id, fire[0].id))[Perk.CAREFUL_FASTER])
    }

    @Test
    fun `a tree's points come back once a day, and only that tree's`() {
        val home = Household().with(fire[0].id, fire[1].id).with("green_eye", craft = Craft.GATHERING)
        assertTrue(skills.canTakeBack(home, Craft.COOKING, TODAY))
        val back = skills.takenBack(home, Craft.COOKING, TODAY)
        assertEquals(0, skills.pointsSpent(back, Craft.COOKING))
        assertEquals(1, skills.pointsSpent(back, Craft.GATHERING))
        val again = back.with(fire[0].id)
        assertFalse(skills.canTakeBack(again, Craft.COOKING, TODAY))
        assertEquals(again, skills.takenBack(again, Craft.COOKING, TODAY))
        assertTrue("each tree has its own day", skills.canTakeBack(again, Craft.GATHERING, TODAY))
        assertTrue(skills.canTakeBack(again, Craft.COOKING, TODAY + 1))
        assertFalse("nothing to take back", skills.canTakeBack(Household(), Craft.COOKING, TODAY))
    }

    @Test
    fun `an old save has every point its levels have earned, and starts gardening at level 1`() {
        val gathered = PlayerRepository.totalXpForLevel(7, Track.GATHERING)
        val old = PlayerState(gatheringXp = gathered, gatheringLevel = 7, practiceLearned = "stew:${cookingXpForLevel(cooking, 5)}", household = "{}")
        assertEquals(7, levelOf(Craft.GATHERING, old, cooking).level)
        assertEquals(5, levelOf(Craft.COOKING, old, cooking).level)
        assertEquals(LevelProgress(1, 0, 20), levelOf(Craft.GARDENING, old, cooking))
        val grown = old.copy(household = Household(gardeningXp = gathered + 3).saved())
        assertEquals(LevelProgress(7, 3, 277), levelOf(Craft.GARDENING, grown, cooking))
    }

    @Test
    fun `skills are kept in the save`() {
        val home = skills.takenBack(Household().with(fire[0].id), Craft.COOKING, TODAY).with(fire[0].id)
        assertEquals(home, PlayerState(household = home.saved()).home)
    }
}
