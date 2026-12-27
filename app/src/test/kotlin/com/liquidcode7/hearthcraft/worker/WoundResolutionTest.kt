package com.liquidcode7.hearthcraft.worker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MINUTE = 60_000L

/** Who rests after a fight, and for how long. */
class WoundResolutionTest {
    private fun minutes(outcome: String, wounds: Int, hasRemedy: Boolean = false) =
        restAfter(outcome, wounds, hasRemedy)?.let { it.durationMs / MINUTE }

    @Test
    fun `any wound means resting, even after a win`() {
        assertNull(minutes("VICTORY", wounds = 0))
        for (wounds in 1..5) assertEquals(10L, minutes("VICTORY", wounds, hasRemedy = true))
    }

    @Test
    fun `running out of time counts the same as a win`() {
        assertNull(minutes("STALEMATE", wounds = 0))
        assertEquals(10L, minutes("STALEMATE", wounds = 1))
    }

    @Test
    fun `lose, and everyone rests, even someone with no wounds`() {
        for (wounds in 0..4) assertEquals(30L, minutes("DEFEAT", wounds))
    }

    @Test
    fun `someone out for good in a lost fight needs a remedy, or two hours without one`() {
        assertEquals(120L, minutes("DEFEAT", wounds = 5))
        assertFalse(restAfter("DEFEAT", 5, hohAvailable = false)!!.grievous)
        assertTrue(restAfter("DEFEAT", 5, hohAvailable = true)!!.grievous)
    }
}
