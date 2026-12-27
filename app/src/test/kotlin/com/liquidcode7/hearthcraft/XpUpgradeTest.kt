package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.practiceFromBatches
import com.liquidcode7.hearthcraft.data.db.xpFromPractice
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.isMastered
import com.liquidcode7.hearthcraft.data.model.practiceFrom
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Saves from before XP. Nobody loses any practice, and nobody gains any. */
class XpUpgradeTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )

    @Test
    fun `every dish stays exactly as far along as it was`() {
        for (practice in 0..80) assertEquals("at $practice", practice * rules.mostPractice / 80, practiceFrom(rules, xpFromPractice(practice)))
        assertTrue(isMastered(rules, xpFromPractice(80)))
    }

    @Test
    fun `a save from before the daily lessons goes all the way through`() {
        val xp = countsFrom(xpFromPractice(practiceFromBatches("trout:10,roast:40")))
        assertEquals(15, practiceFrom(rules, xp.getValue("trout")))
        assertTrue(isMastered(rules, xp.getValue("roast")))
        assertEquals("", xpFromPractice(practiceFromBatches("")))
    }
}
