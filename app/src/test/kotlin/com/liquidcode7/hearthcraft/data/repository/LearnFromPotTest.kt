package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Recipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearnFromPotTest {
    private val player = PlayerRepository(FakePlayerStateDao().apply { state = PlayerState(discoveredRecipeIds = "stew") })
    private val pie = Recipe("pie", "Pie", lead = "berry", staple = "flour")
    private val plain = Recipe("plain_berry", "Plain Berry Supper", lead = "berry", plain = true)

    @Test
    fun `a real dish is discovered once, and stays known`() = runBlocking {
        assertTrue(player.learnFromPot(pie, "flour"))
        assertFalse(player.learnFromPot(pie, "flour"))
        assertEquals(setOf("stew", "pie"), player.getDiscoveredRecipeIds())
    }

    @Test
    fun `a plain supper isn't a discovery, but the pairing is remembered`() = runBlocking {
        assertFalse(player.learnFromPot(plain, "honey"))
        assertFalse(player.learnFromPot(plain, "butter"))
        assertEquals(setOf("stew"), player.getDiscoveredRecipeIds())
        assertEquals(setOf("berry+honey", "berry+butter"), player.observeTriedPairings().first())
    }
}
