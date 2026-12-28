package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Errand
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.Recipe
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "spiced_mutton_roast"
private val FINE = Grade.FINE.ordinal

/** Spare meals go to the guests at the inn, for gold. */
class ServeGuestsTest {
    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val guests = InnRepository(store.inventory, PlayerRepository(dao), store.transactions)
    private val errands: List<Errand> = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/errands.json")!!.bufferedReader().readText()
    )
    private val pony: Inn = Json.decodeFromString<List<Inn>>(
        javaClass.classLoader!!.getResourceAsStream("data/inns.json")!!.bufferedReader().readText()
    ).single()

    @Test
    fun `guests pay for every plate`() = runBlocking {
        repeat(3) { store.inventory.addPreparedFood(STEW, FINE) }
        assertTrue(guests.serve(pony, Serving(STEW, FINE), count = 2))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals(pony.gold[FINE] * 2, dao.state!!.money)
    }

    @Test
    fun `serving more plates than there are does nothing at all`() = runBlocking {
        store.inventory.addPreparedFood(STEW, FINE)
        assertFalse(guests.serve(pony, Serving(STEW, FINE), count = 2))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals(0, dao.state!!.money)
    }

    @Test
    fun `the hungry guest never asks for a remedy`() = runBlocking {
        dao.state = PlayerState(discoveredRecipeIds = "poultice,stew")
        val known = listOf(Recipe("poultice", "Poultice", recipeClass = "hoh"), Recipe("stew", "Stew"))
        repeat(20) {
            guests.welcomeGuest(pony, known)
            assertEquals("stew", dao.state!!.guestDishId)
            dao.state = dao.state!!.copy(guestName = "", guestDishId = "")
        }
    }

    @Test
    fun `better food pays better, and there's a price for every quality`() {
        assertEquals(Grade.entries.size, pony.gold.size)
        assertEquals(pony.gold.sorted().distinct(), pony.gold)
    }

    private val pie = Recipe("pie", "Pie")
    private val stew = Recipe(STEW, "Stew")

    private fun waitingFor(dish: String) { dao.state = PlayerState(guestName = "A dwarf", guestDishId = dish) }

    @Test
    fun `the hungry guest pays extra once, then leaves`() = runBlocking {
        waitingFor(STEW)
        repeat(2) { store.inventory.addPreparedFood(STEW, FINE) }
        assertTrue(guests.serveGuest(pony, errands, Serving(STEW, FINE)))
        assertFalse(guests.serveGuest(pony, errands, Serving(STEW, FINE)))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals(pony.gold[FINE] * pony.guestGoldTimes, dao.state!!.money)
    }

    @Test
    fun `the guest turns down anything they didn't ask for`() = runBlocking {
        waitingFor("pie")
        store.inventory.addPreparedFood(STEW, FINE)
        assertFalse(guests.serveGuest(pony, errands, Serving(STEW, FINE)))
        assertEquals(1, store.inventory.preparedFoodQty(STEW))
        assertEquals("A dwarf", dao.state!!.guestName)
    }

    @Test
    fun `a waiting guest never gives up and never changes their mind`() = runBlocking {
        dao.state = PlayerState(guestName = "A dwarf", guestDishId = STEW, discoveredRecipeIds = "$STEW,pie")
        repeat(20) { guests.welcomeGuest(pony, listOf(stew, pie)) }
        assertEquals("A dwarf", dao.state!!.guestName)
        assertEquals(STEW, dao.state!!.guestDishId)
    }

    @Test
    fun `the next guest wants a different dish, and only one the player knows`() = runBlocking {
        repeat(20) {
            dao.state = PlayerState(guestDishId = STEW, discoveredRecipeIds = "$STEW,pie")
            guests.welcomeGuest(pony, listOf(stew, pie, Recipe("bannock", "Bannock")))
            assertEquals("pie", dao.state!!.guestDishId)
        }
    }

    @Test
    fun `with one dish known, that's what they ask for`() = runBlocking {
        dao.state = PlayerState(guestDishId = STEW, discoveredRecipeIds = STEW)
        guests.welcomeGuest(pony, listOf(stew, pie))
        assertTrue(dao.state!!.guestName in pony.guests)
        assertEquals(STEW, dao.state!!.guestDishId)
    }
}
