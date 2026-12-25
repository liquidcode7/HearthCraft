package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Chance
import com.liquidcode7.hearthcraft.data.model.OddsGuide
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the player is shown about their chances. */
class OddsGuideTest {
    private val guide: OddsGuide = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/odds.json")!!.bufferedReader().readText()
    )

    @Test
    fun `the color gets better as the chance does, and every color is used`() {
        val chances = (0..100).map { guide.chance(it / 100f) }
        assertEquals(chances.sorted(), chances)
        assertEquals(Chance.entries, chances.distinct())
    }

    @Test
    fun `the right plan with Fine food looks good but not certain`() = assertEquals(Chance.GOOD, guide.chance(0.70f))

    @Test
    fun `the same chance reads differently when it's the best there is`() {
        assertEquals(guide.ready, guide.readiness(now = 0.70f, best = 0.73f))
        assertEquals(guide.notReady, guide.readiness(now = 0.70f, best = 0.98f))
    }

    @Test
    fun `doing better than the best plan we found counts as ready`() = assertEquals(guide.ready, guide.readiness(now = 0.85f, best = 0.80f))
}
