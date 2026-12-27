package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.*
import org.junit.Test

class CombatLevelingTest {

    @Test
    fun `everyone starts with their own stats, and a best stat gains a point every level`() {
        assertEquals(listOf(5, 6, 7, 34), listOf(1, 2, 3, 30).map { pointsAtLevel(starting = 5, perLevel = 1f, level = it) })
    }

    @Test
    fun `a slower stat gains whole points, a few levels apart`() {
        assertEquals(listOf(3, 3, 4, 4, 4, 4, 5), (1..7).map { pointsAtLevel(starting = 3, perLevel = 0.25f, level = it) })
    }

    @Test
    fun `a stat that doesn't grow never changes`() {
        assertEquals(5, pointsAtLevel(starting = 5, perLevel = 0f, level = 50))
    }

    @Test
    fun `a point gained counts for less in a fight than one they started with`() {
        assertEquals(5f, fightValue(starting = 5, points = 5), 0.001f)
        assertEquals(6f, fightValue(starting = 5, points = 10), 0.001f)
    }

    @Test
    fun `growthCurveKeyForRole passes non-fighter roles through as lowercase`() {
        assertEquals("warden", growthCurveKeyForRole(role = "Warden", fighterBuild = "ranged"))
        assertEquals("keeper", growthCurveKeyForRole(role = "keeper", fighterBuild = "melee"))
    }

    @Test
    fun `growthCurveKeyForRole appends fighter build for the fighter role`() {
        assertEquals("fighter_ranged", growthCurveKeyForRole(role = "fighter", fighterBuild = "ranged"))
        assertEquals("fighter_melee", growthCurveKeyForRole(role = "Fighter", fighterBuild = "melee"))
    }

    @Test
    fun `levelForCombatXp is 1 at zero xp`() {
        assertEquals(1, levelForCombatXp(0))
    }

    @Test
    fun `levelForCombatXp increases as xp increases`() {
        val lowXpLevel = levelForCombatXp(0)
        val highXpLevel = levelForCombatXp(50_000)
        assertTrue(highXpLevel > lowXpLevel)
    }

    @Test
    fun `levelForCombatXp never exceeds the level cap`() {
        assertEquals(COMBAT_MAX_LEVEL, levelForCombatXp(Int.MAX_VALUE / 2))
    }

    @Test
    fun `xpToNextCombatLevel returns a positive amount below the cap`() {
        assertTrue(xpToNextCombatLevel(1) > 0)
        assertTrue(xpToNextCombatLevel(25) > 0)
    }

    @Test fun `progress starts empty at each new level`() {
        assertEquals(LevelProgress(1, 0, 20), levelProgress(0))
        assertEquals(LevelProgress(1, 19, 20), levelProgress(19))
        assertEquals(LevelProgress(2, 0, xpToNextCombatLevel(2)), levelProgress(20))
    }

    @Test fun `the bar is full at the last level`() {
        val progress = levelProgress(Int.MAX_VALUE)
        assertEquals(COMBAT_MAX_LEVEL, progress.level)
        assertEquals(1f, progress.fraction, 0f)
    }

    @Test fun `what a level gave is the difference in stats`() {
        assertEquals(MemberStats(1, 0, 2, 0, 1), MemberStats(5, 4, 6, 3, 2) - MemberStats(4, 4, 4, 3, 1))
    }
}
