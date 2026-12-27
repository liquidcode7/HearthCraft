package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.dishXp
import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** XP adds up for each dish, and a batch is only ever counted once. */
class CountPotTest {
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)

    @Test
    fun `what a batch teaches counts for its own dish`() = runBlocking {
        repeat(3) { player.learn("trout", 2) }
        player.learn("roast", 5)
        player.learn("roast", 0)
        assertEquals(mapOf("trout" to 6, "roast" to 5), dao.state!!.dishXp)
    }

    @Test
    fun `a new cook has made nothing yet`() {
        assertEquals(emptyMap<String, Int>(), PlayerState().dishXp)
    }

    @Test
    fun `a pot counts once when its job runs twice`() = runBlocking {
        val sessions = InMemoryStore().sessions
        sessions.startCookingInSlot(CookingSession(0, "trout", 0L, 1L, "job"))
        repeat(2) { sessions.finishCooking(0, "job") { player.learn("trout", 3) } }
        assertEquals(mapOf("trout" to 3), dao.state!!.dishXp)
    }

    @Test
    fun `a finished pot waits to be seen, and only once when its job runs twice`() = runBlocking {
        val sessions = InMemoryStore().sessions
        sessions.startCookingInSlot(CookingSession(0, "trout", 0L, 1L, "job"))
        repeat(2) { sessions.finishCooking(0, "job") { player.potIsDone("trout", 2, servings = 3) } }
        assertEquals(listOf(DonePot("trout", 2, servings = 3)), dao.state!!.donePots)
    }

    @Test
    fun `a pot that finishes while they look at another isn't lost`() = runBlocking {
        player.potIsDone("trout", 2, servings = 3)
        player.potIsDone("trout", 4, servings = 3)
        player.potsSeen(1)
        assertEquals(listOf(DonePot("trout", 4, servings = 3)), dao.state!!.donePots)
        player.potsSeen(1)
        assertEquals(emptyList<DonePot>(), dao.state!!.donePots)
    }

    @Test
    fun `a batch that came off the hearth before servings were saved made two`() =
        assertEquals(listOf(DonePot("trout", 2, servings = 2)), PlayerState(finishedPots = "trout:2").donePots)
}
