package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Practice is just a count of pots, kept for each dish. */
class CountPotTest {
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)

    @Test
    fun `every pot counts for its own dish`() = runBlocking {
        repeat(3) { player.countPot("trout") }
        player.countPot("roast")
        assertEquals(mapOf("trout" to 3, "roast" to 1), dao.state!!.potsCooked)
    }

    @Test
    fun `a new cook has made nothing yet`() {
        assertEquals(emptyMap<String, Int>(), PlayerState().potsCooked)
    }

    @Test
    fun `a pot counts once when its job runs twice`() = runBlocking {
        val sessions = InMemoryStore().sessions
        sessions.startCookingInSlot(CookingSession(0, "trout", 0L, 1L, "job"))
        repeat(2) { sessions.finishCooking(0, "job") { player.countPot("trout") } }
        assertEquals(mapOf("trout" to 1), dao.state!!.potsCooked)
    }
}
