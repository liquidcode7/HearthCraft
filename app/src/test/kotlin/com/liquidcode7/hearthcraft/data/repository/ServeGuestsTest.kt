package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Inn
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "goodmans_stew"
private val FINE = Grade.FINE.ordinal

/** Spare meals go to the guests at the inn, for coins and a little cooking XP. */
class ServeGuestsTest {
    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val guests = InnRepository(store.inventory, PlayerRepository(dao), store.transactions)
    private val pony: Inn = Json.decodeFromString<List<Inn>>(
        javaClass.classLoader!!.getResourceAsStream("data/inns.json")!!.bufferedReader().readText()
    ).single()

    @Test
    fun `guests pay for every plate, and the cook learns from it`() = runBlocking {
        repeat(3) { store.inventory.addPreparedFood(STEW, FINE) }
        assertTrue(guests.serve(pony, Serving(STEW, FINE), count = 2))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals(pony.coins[FINE] * 2, dao.state!!.money)
        assertEquals(pony.cookXp * 2, dao.state!!.cookingXp)
    }

    @Test
    fun `serving more plates than there are does nothing at all`() = runBlocking {
        store.inventory.addPreparedFood(STEW, FINE)
        assertFalse(guests.serve(pony, Serving(STEW, FINE), count = 2))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals(0, dao.state!!.money)
        assertEquals(0, dao.state!!.cookingXp)
    }

    @Test
    fun `better food pays better, and there's a price for every quality`() {
        assertEquals(Grade.entries.size, pony.coins.size)
        assertEquals(pony.coins.sorted().distinct(), pony.coins)
    }

    @Test
    fun `feeding guests teaches less than cooking the pot did`() {
        assertTrue(pony.cookXp * 2 < PlayerRepository.XP_COOK)
    }
}
