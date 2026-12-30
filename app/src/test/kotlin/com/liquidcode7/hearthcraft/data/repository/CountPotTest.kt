package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.cookingXp
import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CookingSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** XP from every dish adds up, and a batch is only ever counted once. */
class CountPotTest {
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)

    @Test
    fun `what every dish teaches counts toward one level`() = runBlocking {
        repeat(3) { player.learn("trout", 2) }
        player.learn("roast", 5)
        player.learn("roast", 0)
        assertEquals(11, dao.state!!.cookingXp)
    }

    @Test
    fun `a new cook has made nothing yet`() {
        assertEquals(0, PlayerState().cookingXp)
    }

    @Test
    fun `a pot counts once when its job runs twice`() = runBlocking {
        val sessions = InMemoryStore().sessions
        sessions.startCookingInSlot(CookingSession(0, "trout", 0L, 1L, "job"))
        repeat(2) { sessions.finishCooking(0, "job") { player.learn("trout", 3) } }
        assertEquals(3, dao.state!!.cookingXp)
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
        player.potIsDone("trout", 4, servings = 3, extras = "honey_marrow")
        player.potsSeen(1)
        assertEquals(listOf(DonePot("trout", 4, servings = 3, extras = "honey_marrow")), dao.state!!.donePots)
        player.potsSeen(1)
        assertEquals(emptyList<DonePot>(), dao.state!!.donePots)
    }

    @Test
    fun `a batch that came off the hearth before servings were saved made two, and before extras had none`() {
        assertEquals(listOf(DonePot("trout", 2, servings = 2)), PlayerState(finishedPots = "trout:2").donePots)
        assertEquals(listOf(DonePot("trout", 2, servings = 3)), PlayerState(finishedPots = "trout:2:3").donePots)
    }
}
