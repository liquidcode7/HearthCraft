package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.PROPER_KITCHEN
import com.liquidcode7.hearthcraft.data.model.SECOND_HEARTH
import com.liquidcode7.hearthcraft.data.model.Travels
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What gold adds to the camp, and what seeing something beautiful does. */
class CampTest {
    private val dao = FakePlayerStateDao().apply { state = PlayerState(money = 50) }
    private val player = PlayerRepository(dao)

    @Test
    fun `an upgrade is paid for once`() = runBlocking {
        assertTrue(player.buildAtHome(SECOND_HEARTH, price = 20))
        assertFalse(player.buildAtHome(SECOND_HEARTH, price = 20))
        assertTrue(dao.state!!.hasSecondFire)
        assertEquals(30, dao.state!!.money)
    }

    @Test
    fun `without the gold, nothing is built or spent`() = runBlocking {
        assertFalse(player.buildAtHome(PROPER_KITCHEN, price = 51))
        assertFalse(dao.state!!.hasKitchen)
        assertEquals(50, dao.state!!.money)
    }

    @Test
    fun `each beautiful thing they see helps in one fight`() = runBlocking {
        player.remember(Travels(), sights = 1)
        assertEquals(1, dao.state!!.newStrength)
        repeat(2) { player.spendStrength() }
        assertEquals(0, dao.state!!.newStrength)
    }
}
