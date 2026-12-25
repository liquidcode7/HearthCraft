package com.liquidcode7.hearthcraft.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the player sees while a fight plays. */
class LiveFightTest {
    private fun fight(damageEachTick: Float, ticks: Int) = (0 until ticks).map {
        TickSnapshot(tick = it, bossResolve = 1f, memberHp = emptyMap(), cumDamage = mapOf("mira" to it * damageEachTick))
    }

    private fun meter(fight: List<TickSnapshot>, tick: Int) = perSecond(fight, tick) { it.cumDamage["mira"] ?: 0f }

    @Test
    fun `the meter reads damage for each second the player watches`() {
        assertEquals(10f * FIGHT_SPEED, meter(fight(10f, 100), 60), 0.01f)
        assertEquals(10f * FIGHT_SPEED, meter(fight(10f, 100), 3), 0.01f)
    }

    @Test
    fun `the meter drops to nothing once someone stops hitting`() {
        val stopped = fight(10f, 50) + List(50) { fight(10f, 50).last().copy(tick = 50 + it) }
        assertEquals(0f, meter(stopped, 99), 0.01f)
    }

    @Test
    fun `the meter is safe at the very start, past the end, and with no fight at all`() {
        assertEquals(0f, meter(fight(10f, 100), 0), 0f)
        assertTrue(meter(fight(10f, 100), 500) > 0f)
        assertEquals(0f, meter(emptyList(), 5), 0f)
    }
}
