package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.cuttings
import com.liquidcode7.hearthcraft.data.model.plantable
import com.liquidcode7.hearthcraft.ui.viewmodel.canDig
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
private const val SAGE = "sage"        // from the south slope, along with rosemary and mutton
private const val SLOPE = "south_slope"

class GardenTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val rules: Garden = json.decodeFromString(read("garden"))
    private val land: Land = json.decodeFromString(read("land"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val garden = store.garden(player)

    private suspend fun walk(stops: Int) = player.startNewDay(emptyList(), stops)
    private suspend fun have(id: String) = store.inventory.ingredientQty(id)
    private suspend fun emptyBed() {
        garden.plantFirstBed(rules)
        walk(rules.stopsToGrow)
        garden.harvest(rules, 0)
        store.inventory.removeIngredient(TATERS, rules.harvest)
    }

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
    fun `without anything to plant, nothing is spent`() = runBlocking {
        emptyBed()
        assertFalse(garden.plant(rules, 0, SAGE))
        store.inventory.addIngredient(SAGE, rules.plants)
        assertTrue(garden.plant(rules, 0, SAGE))
        assertEquals(0, have(SAGE))
    }

    @Test
    fun `cooking the last tater never leaves the player stuck`() = runBlocking {
        emptyBed()
        assertEquals(0, have(TATERS))
        assertTrue(garden.plant(rules, 0, TATERS))
    }

    @Test
    fun `only taters are ever free`() = runBlocking {
        emptyBed()
        assertFalse(garden.plant(rules, 0, SAGE))
    }

    @Test
    fun `a bed that's growing can't be planted over`() = runBlocking {
        garden.plantFirstBed(rules)
        store.inventory.addIngredient(TATERS, 5)
        assertFalse(garden.plant(rules, 0, TATERS))
        assertEquals(5, have(TATERS))
    }

    @Test
    fun `planting while out doesn't count the stops already under way`() = runBlocking {
        emptyBed()
        val threeStops = List(3) { """{"placeId":"chetwood","weather":"frost"}""" }.joinToString(",", "[", "]")
        store.sessions.startGathering(GatheringSession(stopsJson = threeStops, startedAtMs = 0, durationMs = 1, workRequestId = "job"))
        garden.plant(rules, 0, TATERS)
        walk(3)
        assertNull(garden.harvest(rules, 0))
        walk(rules.stopsToGrow)
        assertNotNull(garden.harvest(rules, 0))
    }

    @Test
    fun `harvest and plant again puts the same crop straight back`() = runBlocking {
        garden.plantFirstBed(rules)
        walk(rules.stopsToGrow)
        garden.harvest(rules, 0, plantAgain = true)
        assertEquals(rules.harvest - rules.plants, have(TATERS))
        assertEquals(TATERS, garden.observeBeds().first().single().ingredientId)
    }

    @Test
    fun `digging adds up over days, and stops at the most beds`() = runBlocking {
        garden.plantFirstBed(rules)
        repeat(rules.stopsToDig - 1) { garden.dig(rules, 1) }
        assertEquals(1, garden.observeBeds().first().size)
        garden.dig(rules, 1)
        assertEquals(2, garden.observeBeds().first().size)
        repeat(10) { garden.dig(rules, rules.stopsToDig) }
        assertEquals(rules.mostBeds, garden.observeBeds().first().size)
    }

    @Test
    fun `finishing a place's page is what lets the player grow what's there, and dig another bed`() {
        fun growable(bestFinds: Int) =
            plantable(rules, land, ingredients, mapOf(SLOPE to FieldNote(SLOPE, trips = 5, bestFinds = bestFinds)), emptySet())
        assertEquals(listOf(TATERS), growable(FINDS_TO_FINISH - 1).map { it.id })
        assertFalse(canDig(rules, beds = 1, growable(FINDS_TO_FINISH - 1)))
        assertEquals(setOf(TATERS, SAGE, "rosemary"), growable(FINDS_TO_FINISH).map { it.id }.toSet())
        assertTrue(canDig(rules, beds = 1, growable(FINDS_TO_FINISH)))
    }

    @Test
    fun `a cutting brought home can be grown without finishing its page`() = runBlocking {
        player.addCutting(SAGE)
        player.addCutting(SAGE)
        val cuttings = dao.state!!.cuttings
        assertEquals(setOf(SAGE), cuttings)
        assertTrue(plantable(rules, land, ingredients, emptyMap(), cuttings).any { it.id == SAGE })
        assertTrue(canDig(rules, beds = 1, plantable(rules, land, ingredients, emptyMap(), cuttings)))
    }

    @Test
    fun `meat can't be grown`() {
        val everyPage = land.places.associate { it.id to FieldNote(it.id, trips = 9, bestFinds = 9) }
        assertFalse(plantable(rules, land, ingredients, everyPage, emptySet()).any { it.kind == "meat" || it.kind == "fish" })
    }

    @Test
    fun `a crop gives back more than it took`() {
        assertTrue(rules.harvest > rules.plants)
    }
}
