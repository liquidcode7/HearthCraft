package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.db.practiceFromBatches
import com.liquidcode7.hearthcraft.data.db.xpFromPractice
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.cookingLevel
import com.liquidcode7.hearthcraft.data.model.cookingXp
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Older saves. Nobody loses any XP. */
class XpUpgradeTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )

    private fun levelFrom(practiceLearned: String) = cookingLevel(rules, PlayerState(practiceLearned = practiceLearned).cookingXp).level

    @Test
    fun `the XP from every dish is added up to set the cooking level`() {
        assertEquals(720, PlayerState(practiceLearned = "trout:120,roast:600").cookingXp)
        assertEquals(1, levelFrom(""))
        assertTrue(levelFrom("trout:120,roast:600") > levelFrom("trout:120"))
    }

    @Test
    fun `someone who had mastered every dish has nothing left to learn in Bree-land`() =
        assertTrue(rules.levelsPerLand <= levelFrom("trout:1500,roast:1500,supper:1500,boar:1500"))

    @Test
    fun `a save from before the daily lessons goes all the way through`() {
        assertEquals(mapOf("trout" to 375, "roast" to 1500), countsFrom(xpFromPractice(practiceFromBatches("trout:10,roast:40"))))
        assertEquals("", xpFromPractice(practiceFromBatches("")))
    }
}
