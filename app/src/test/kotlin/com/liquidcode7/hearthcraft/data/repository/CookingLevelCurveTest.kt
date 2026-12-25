package com.liquidcode7.hearthcraft.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CookingLevelCurveTest {

    @Test
    fun `MAX_LEVEL is 100`() {
        assertEquals(100, PlayerRepository.MAX_LEVEL)
    }

    private fun cost(level: Int) = PlayerRepository.xpToNext(level, PlayerRepository.Track.COOKING)

    @Test
    fun `in every zone, each cook level costs more than the one before`() {
        for (zoneStart in listOf(1, 11, 21)) {
            val costs = (zoneStart..zoneStart + 9).map(::cost)
            assertEquals(costs.sorted().distinct(), costs)
        }
    }

    @Test
    fun `the first levels of a new zone are quick again, but slower than the last zone's first`() {
        assertTrue(cost(11) < cost(10))
        assertTrue(cost(11) > cost(1))
    }

    @Test
    fun `totalXpForLevel is monotonically increasing up to MAX_LEVEL`() {
        var previous = -1
        for (level in 1..PlayerRepository.MAX_LEVEL) {
            val total = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.COOKING)
            assertTrue(
                "level $level total XP ($total) should exceed level ${level - 1} ($previous)",
                total > previous
            )
            previous = total
        }
    }

    @Test
    fun `levelForTotalXp round-trips with totalXpForLevel at the edges of zones`() {
        for (level in listOf(1, 10, 11, 20, 21, 30, 100)) {
            val xp = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.COOKING)
            assertEquals(level, PlayerRepository.levelForTotalXp(xp, PlayerRepository.Track.COOKING))
        }
    }

    @Test
    fun `levelForTotalXp never exceeds MAX_LEVEL`() {
        val level = PlayerRepository.levelForTotalXp(Int.MAX_VALUE / 2, PlayerRepository.Track.COOKING)
        assertEquals(PlayerRepository.MAX_LEVEL, level)
    }

    @Test
    fun `reaching Pristine takes more pots than the fights along the way use up`() {
        // The economy runs (tools/economy.py) reach level 9 after about 43 fights at two pots each.
        val potsForFights = 43 * 2
        val potsToPristine = PlayerRepository.totalXpForLevel(9, PlayerRepository.Track.COOKING) / PlayerRepository.XP_COOK
        assertTrue("$potsToPristine pots", potsToPristine > potsForFights)
    }
}
