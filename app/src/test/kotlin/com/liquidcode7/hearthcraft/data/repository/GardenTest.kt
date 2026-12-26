package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.plantable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TATERS = "taters"
private const val SAGE = "sage"        // wild, so it takes a clipping

class GardenTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val rules: Garden = json.decodeFromString(read("garden"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val garden = store.garden(player)

    private suspend fun walk(stops: Int) = player.startNewDay(emptyList(), stops)
    private suspend fun have(id: String) = store.inventory.ingredientQty(id)
    @Test
    fun `a new game has taters growing, ready after the first stops`() = runBlocking {
        garden.plantFirstBed(rules)
        assertNull(garden.harvest(rules, 0))
        walk(rules.stopsToGrow)
        assertNotNull(garden.harvest(rules, 0))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `a harvest is only given once`() = runBlocking {
        garden.plantFirstBed(rules)
        walk(rules.stopsToGrow)
        garden.harvest(rules, 0)
        assertNull(garden.harvest(rules, 0))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `a bed keeps growing after a harvest, and costs nothing more`() = runBlocking {
        garden.plantFirstBed(rules)
        repeat(3) { walk(rules.stopsToGrow); assertEquals(TATERS, garden.harvest(rules, 0)) }
        assertEquals(rules.harvest * 3, have(TATERS))
    }

    @Test
    fun `nothing grows without a clipping, and one is enough for good`() = runBlocking {
        garden.plantFirstBed(rules)
        assertFalse(garden.plant(rules, 0, SAGE))
        player.addCutting(SAGE)
        assertTrue(garden.plant(rules, 0, SAGE))
        assertTrue(garden.plant(rules, 0, TATERS))
        assertTrue(garden.plant(rules, 0, SAGE))
    }

    @Test
    fun `taters can always be grown, so nobody is ever stuck without them`() = runBlocking {
        garden.plantFirstBed(rules)
        player.addCutting(SAGE)
        garden.plant(rules, 0, SAGE)
        assertTrue(garden.plant(rules, 0, TATERS))
    }

    @Test
    fun `planting what's already there changes nothing`() = runBlocking {
        garden.plantFirstBed(rules)
        walk(rules.stopsToGrow)
        assertFalse(garden.plant(rules, 0, TATERS))
        assertNotNull(garden.harvest(rules, 0))
    }

    @Test
    fun `planting while out doesn't count the stops already under way`() = runBlocking {
        garden.plantFirstBed(rules)
        player.addCutting(SAGE)
        val threeStops = List(3) { """{"placeId":"chetwood","weather":"frost"}""" }.joinToString(",", "[", "]")
        store.sessions.startGathering(GatheringSession(stopsJson = threeStops, startedAtMs = 0, durationMs = 1, workRequestId = "job"))
        garden.plant(rules, 0, SAGE)
        walk(3)
        assertNull(garden.harvest(rules, 0))
        walk(rules.stopsToGrow)
        assertNotNull(garden.harvest(rules, 0))
    }

    @Test
    fun `beds cost gold, once each, until there's no more room`() = runBlocking {
        garden.plantFirstBed(rules)
        assertFalse(garden.buyBed(rules))
        dao.state = dao.state!!.copy(money = rules.bedPrices.sum())
        rules.bedPrices.forEach { assertTrue(garden.buyBed(rules)) }
        assertEquals(0, dao.state!!.money)
        assertEquals(1 + rules.bedPrices.size, garden.observeBeds().first().size)
        dao.state = dao.state!!.copy(money = 10_000)
        assertFalse(garden.buyBed(rules))
        assertEquals(10_000, dao.state!!.money)
    }

    @Test
    fun `meat can't be grown`() {
        val everything = ingredients.map { it.id }.toSet()
        assertFalse(plantable(rules, ingredients, everything).any { it.kind == "meat" || it.kind == "fish" })
    }
}
