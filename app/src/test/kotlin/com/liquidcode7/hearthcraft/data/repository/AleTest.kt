package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.HOUR_MS
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AleTest {
    private val ale: Ale = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/ale.json")!!.bufferedReader().readText()
    )
    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val inn = store.inn(PlayerRepository(dao))

    @Test
    fun `a cask takes its barley once, and can't be filled twice`() = runBlocking {
        assertFalse(inn.fillCask(ale, now = 1))
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        assertTrue(inn.fillCask(ale, now = 1))
        assertFalse(inn.fillCask(ale, now = 2))
        assertEquals(ale.quantity, store.inventory.ingredientQty(ale.ingredientId))
    }

    @Test
    fun `it pays by its age, once`() = runBlocking {
        for (age in ale.ages) {
            store.inventory.addIngredient(ale.ingredientId, ale.quantity)
            dao.state = dao.state!!.copy(money = 0)
            inn.fillCask(ale, now = 1)
            assertEquals(age.gold, inn.tapCask(ale, now = 1 + age.hours * HOUR_MS))
            assertNull(inn.tapCask(ale, now = Long.MAX_VALUE / 2))
            assertEquals(age.gold, dao.state!!.money)
        }
    }

    @Test
    fun `it can't be sold before it's fit to drink, and stays in the cask`() = runBlocking {
        store.inventory.addIngredient(ale.ingredientId, ale.quantity)
        inn.fillCask(ale, now = 1)
        assertNull(inn.tapCask(ale, now = ale.ages.first().hours * HOUR_MS))
        assertEquals(1L, dao.state!!.caskFilledAt)
    }

    @Test
    fun `waiting always pays better for each hour`() {
        ale.ages.zipWithNext().forEach { (sooner, later) -> assertTrue(later.gold / later.hours.toFloat() > sooner.gold / sooner.hours.toFloat()) }
    }
}
