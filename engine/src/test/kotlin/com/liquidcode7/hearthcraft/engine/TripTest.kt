package com.liquidcode7.hearthcraft.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the fire does for everyone between two fights. */
class TripTest {
    private val before = mapOf("borin" to Condition())

    private fun fire(falls: Int, health: Float) = atTheFire(before, result(mapOf("borin" to falls), mapOf("borin" to health))).getValue("borin")

    private fun result(falls: Map<String, Int>, health: Map<String, Float>) = EncounterResult(
        outcome = Outcome.VICTORY, woundsByMember = falls, rescuesUsed = 0, wardGuardsUsed = 0,
        resolveRemainingFraction = 0f, endedAtSec = 100, healthLeft = health
    )

    @Test
    fun `someone who never fell gets back a third of what they lost`() = assertEquals(0.6f, fire(falls = 0, health = 0.4f).health, 0.001f)

    @Test
    fun `the fire can't heal anyone who fell`() {
        val once = fire(falls = 1, health = 0.4f)
        assertEquals(0.4f, once.health, 0f)
        assertFalse(once.isOut)
    }

    @Test
    fun `someone still down gets up badly hurt`() = assertEquals(0.1f, fire(falls = 1, health = 0f).health, 0f)

    @Test
    fun `falling twice puts them out`() = assertTrue(fire(falls = 2, health = 0.9f).isOut)

    @Test
    fun `someone who sat the fight out is as they were`() {
        val out = Condition(0.2f, falls = 2)
        assertEquals(out, atTheFire(mapOf("mira" to out), result(mapOf("borin" to 0), mapOf("borin" to 1f))).getValue("mira"))
    }

    @Test
    fun `half the mana he used comes back`() = assertEquals(0.75f, manaAtTheFire(0.5f), 0f)
}
