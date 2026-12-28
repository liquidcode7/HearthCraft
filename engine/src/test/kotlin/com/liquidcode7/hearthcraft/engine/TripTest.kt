package com.liquidcode7.hearthcraft.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the fire does for everyone between two fights. */
class TripTest {
    private fun result(wounds: Map<String, Int>, health: Map<String, Float>) = EncounterResult(
        outcome = Outcome.VICTORY, woundsByMember = wounds, rescuesUsed = 0, wardGuardsUsed = 0,
        resolveRemainingFraction = 0f, endedAtSec = 100, healthLeft = health
    )

    private fun fire(wounds: Int, health: Float) =
        atTheFire(mapOf("borin" to Condition()), result(mapOf("borin" to wounds), mapOf("borin" to health))).getValue("borin")

    @Test
    fun `everyone gets back half of the health they've lost`() {
        assertEquals(0.7f, fire(wounds = 0, health = 0.4f).health, 0.001f)
        assertEquals("even someone still down", 0.5f, fire(wounds = 1, health = 0f).health, 0.001f)
    }

    @Test
    fun `a good rest gives them a little more`() {
        val rested = atTheFire(mapOf("borin" to Condition()), result(mapOf("borin" to 0), mapOf("borin" to 0.4f)), mapOf("borin" to Comfort.GOOD_REST))
        assertEquals(0.73f, rested.getValue("borin").health, 0.001f)
    }

    @Test
    fun `the fire heals no wounds, and the fifth puts someone out`() {
        assertEquals(4, fire(wounds = 4, health = 1f).wounds)
        assertFalse(fire(wounds = 4, health = 1f).isOut)
        assertTrue(fire(wounds = 5, health = 0f).isOut)
    }

    @Test
    fun `someone who sat the fight out is as they were`() {
        val out = Condition(0.2f, wounds = 5)
        assertEquals(out, atTheFire(mapOf("mira" to out), result(mapOf("borin" to 0), mapOf("borin" to 1f))).getValue("mira"))
    }
}
