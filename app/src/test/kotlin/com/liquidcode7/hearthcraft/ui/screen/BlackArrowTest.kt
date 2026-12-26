package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.engine.TickSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class BlackArrowTest {

    // The arrow comes on tick 5 and is on screen until tick 9.
    private val fight = (0..12).map { TickSnapshot(it, 100f, emptyMap(), inspired = if (it in 5..9) setOf("black_arrow") else emptySet()) }

    @Test
    fun `the arrow is found by the tick it came on, for as long as it shows`() {
        assertEquals(listOf(null, 5, 5, 5, null), listOf(4, 5, 7, 9, 10).map { arrowCameAt(fight, it) })
    }

    @Test
    fun `the enemy isn't hurt on screen until the arrow has crossed it`() {
        assertEquals(listOf(4, 4, 4, 4, 8, 9), (4..9).map { tickBeforeArrowHits(it, arrowCameAt(fight, it)) })
    }

    @Test
    fun `an arrow on the very first tick doesn't look back past the start`() =
        assertEquals(0, tickBeforeArrowHits(0, 0))
}
