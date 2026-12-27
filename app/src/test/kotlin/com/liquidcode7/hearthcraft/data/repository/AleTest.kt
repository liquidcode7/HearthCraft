package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Ale
import com.liquidcode7.hearthcraft.data.model.AleStep
import com.liquidcode7.hearthcraft.data.model.aleStep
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
    private val dao = FakePlayerStateDao().apply { state = PlayerState(aleProgress = AleStep.SUPPLIES_PONY.ordinal, hasGoodBarrels = true) }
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

    private fun begin(state: PlayerState) { dao.state = state }

    @Test
    fun `the Pony only runs dry once there's a second hearth`() = runBlocking {
        begin(PlayerState())
        assertFalse(inn.takeRecipe())
        begin(PlayerState(hasSecondFire = true))
        assertTrue(inn.takeRecipe())
        assertFalse(inn.takeRecipe())
        assertEquals(AleStep.HAS_RECIPE, dao.state!!.aleStep)
    }

    @Test
    fun `there's no brewing without a cellar, and no cellar without the recipe`() = runBlocking {
        begin(PlayerState(hasSecondFire = true, money = 1000))
        store.inventory.addIngredient(ale.ingredientId, ale.quantity)
        assertFalse(inn.buildCellar(ale))
        inn.takeRecipe()
        assertFalse(inn.fillCask(ale, now = 1))
        assertTrue(inn.buildCellar(ale))
        assertFalse(inn.buildCellar(ale))
        assertEquals(1000 - ale.cellarPrice, dao.state!!.money)
        assertTrue(inn.fillCask(ale, now = 1))
    }

    @Test
    fun `only the first cask pays extra`() = runBlocking {
        begin(PlayerState(aleProgress = AleStep.HAS_CELLAR.ordinal))
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        val young = ale.ages.first()
        inn.fillCask(ale, now = 1)
        assertEquals(young.gold * ale.firstCaskTimes, inn.tapCask(ale, now = 1 + young.hours * HOUR_MS))
        inn.fillCask(ale, now = 1)
        assertEquals(young.gold, inn.tapCask(ale, now = 1 + young.hours * HOUR_MS))
    }

    @Test
    fun `ale only gets old in better barrels, and they come after the first cask`() = runBlocking {
        begin(PlayerState(aleProgress = AleStep.HAS_CELLAR.ordinal, money = 1000))
        assertFalse(inn.buyBarrels(ale))
        begin(PlayerState(aleProgress = AleStep.SUPPLIES_PONY.ordinal, money = 1000))
        store.inventory.addIngredient(ale.ingredientId, ale.quantity * 2)
        inn.fillCask(ale, now = 1)
        assertEquals(ale.ages.last { !it.needsBarrels }.gold, inn.tapCask(ale, now = Long.MAX_VALUE / 2))
        assertTrue(inn.buyBarrels(ale))
        assertFalse(inn.buyBarrels(ale))
        inn.fillCask(ale, now = 1)
        assertEquals(ale.ages.last().gold, inn.tapCask(ale, now = Long.MAX_VALUE / 2))
    }

    @Test
    fun `a cask from before ale had to be earned can still be sold`() = runBlocking {
        begin(PlayerState(hasSecondFire = true, caskFilledAt = 1, hasGoodBarrels = true))
        assertEquals(ale.ages.last().gold, inn.tapCask(ale, now = Long.MAX_VALUE / 2))
        assertEquals(AleStep.PONY_IS_DRY, dao.state!!.aleStep)
    }
}
