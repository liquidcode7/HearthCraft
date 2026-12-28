package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.SkillEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the report says each skill did. */
class SkillReportTest {
    @Test
    fun `every skill says something, even when it did nothing`() {
        assertTrue(SkillEffect.entries.all { skillWords(it, 0f, isEnemyDead = false).isNotEmpty() })
    }

    @Test
    fun `the player learns that the dead don't bleed`() {
        assertEquals("the dead don't bleed", skillWords(SkillEffect.BLEEDING, 0f, isEnemyDead = true))
        assertEquals("+40 damage", skillWords(SkillEffect.BLEEDING, 40f, isEnemyDead = false))
    }

    @Test
    fun `one of something isn't many`() {
        assertEquals("1 dodge", skillWords(SkillEffect.DODGES, 1f, isEnemyDead = false))
        assertEquals("3 lucky blows", skillWords(SkillEffect.LUCKIER, 3f, isEnemyDead = false))
    }

    @Test
    fun `a level says how many points came with it`() {
        assertEquals(listOf("", "+1 skill point", "+2 skill points"), (0..2).map(::skillPointWords))
    }
}
