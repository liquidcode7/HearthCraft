package com.liquidcode7.hearthcraft.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatheringLevelCurveTest {

    @Test
    fun `MAX_LEVEL is 100`() {
        assertEquals(100, PlayerRepository.MAX_LEVEL)
    }

    @Test
    fun `totalXpForLevel is monotonically increasing up to MAX_LEVEL`() {
        var previous = -1
        for (level in 1..PlayerRepository.MAX_LEVEL) {
            val total = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.GATHERING)
            assertTrue(
                "level $level total XP ($total) should exceed level ${level - 1} ($previous)",
                total > previous
            )
            previous = total
        }
    }

    @Test
    fun `levelForTotalXp round-trips with totalXpForLevel`() {
        for (level in listOf(1, 10, 11, 20, 21, 30, 100)) {
            val xp = PlayerRepository.totalXpForLevel(level, PlayerRepository.Track.GATHERING)
            assertEquals(level, PlayerRepository.levelForTotalXp(xp, PlayerRepository.Track.GATHERING))
        }
    }

    @Test
    fun `levelForTotalXp never exceeds MAX_LEVEL`() {
        val level = PlayerRepository.levelForTotalXp(Int.MAX_VALUE / 2, PlayerRepository.Track.GATHERING)
        assertEquals(PlayerRepository.MAX_LEVEL, level)
    }
}
