package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.FINDS_TO_FINISH
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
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
private const val BERRY = "hedgerow_berry"

class GardenTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val rules: Garden = json.decodeFromString(read("garden"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val fine = rules.crops[0]
    private val superb = rules.crops[1]
    private val pristine = rules.crops[2]

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState(compost = 100) }
    private val player = PlayerRepository(dao)
    private val garden = store.garden(player)

    private suspend fun walk(stops: Int) = player.startNewDay(emptyList(), stops)
    private suspend fun have(id: String) = store.inventory.ingredientQty(id)
    private suspend fun emptyBed() {
        garden.plantFirstBed(rules)
        walk(fine.stops)
        garden.harvest(rules, 0)
        store.inventory.removeIngredient(TATERS, rules.harvest)
    }

    @Test
    fun `a new game has taters growing, ready after the first stops`() = runBlocking {
        garden.plantFirstBed(rules)
        assertNull(garden.harvest(rules, 0))
        walk(fine.stops)
        assertNotNull(garden.harvest(rules, 0))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `a harvest is only given once`() = runBlocking {
        garden.plantFirstBed(rules)
        walk(fine.stops)
        garden.harvest(rules, 0)
        assertNull(garden.harvest(rules, 0))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `the quality chosen is the quality grown, whatever was planted`() = runBlocking {
        emptyBed()
        store.inventory.addIngredient(TATERS, Grade.CRUDE.ordinal, pristine.plants)
        assertTrue(garden.plant(rules, 0, TATERS, pristine))
        assertEquals(100 - pristine.compost, dao.state!!.compost)
        walk(pristine.stops - 1)
        assertNull(garden.harvest(rules, 0))
        walk(1)
        assertEquals(Grade.PRISTINE.ordinal, garden.harvest(rules, 0)!!.grade)
    }

    @Test
    fun `the worst plants go in the ground first`() = runBlocking {
        emptyBed()
        store.inventory.addIngredient(TATERS, Grade.CRUDE.ordinal, superb.plants)
        store.inventory.addIngredient(TATERS, Grade.PRISTINE.ordinal, 1)
        garden.plant(rules, 0, TATERS, superb)
        assertEquals(listOf(Grade.PRISTINE.ordinal), store.inventory.allIngredients().map { it.grade })
    }

    @Test
    fun `without the plants or the compost, nothing is spent`() = runBlocking {
        emptyBed()
        store.inventory.addIngredient(TATERS, Grade.FINE.ordinal, pristine.plants - 1)
        assertFalse(garden.plant(rules, 0, TATERS, pristine))
        dao.state = dao.state!!.copy(compost = superb.compost - 1)
        assertFalse(garden.plant(rules, 0, TATERS, superb))
        assertEquals(pristine.plants - 1, have(TATERS))
        assertEquals(superb.compost - 1, dao.state!!.compost)
    }

    @Test
    fun `cooking the last tater never leaves the player stuck`() = runBlocking {
        emptyBed()
        assertEquals(0, have(TATERS))
        assertTrue(garden.plant(rules, 0, TATERS, fine))
    }

    @Test
    fun `only taters are ever free`() = runBlocking {
        emptyBed()
        assertFalse(garden.plant(rules, 0, BERRY, fine))
    }

    @Test
    fun `a bed that's growing can't be planted over`() = runBlocking {
        garden.plantFirstBed(rules)
        store.inventory.addIngredient(TATERS, Grade.FINE.ordinal, 5)
        assertFalse(garden.plant(rules, 0, TATERS, fine))
        assertEquals(5, have(TATERS))
    }

    @Test
    fun `planting while out doesn't count the stops already under way`() = runBlocking {
        emptyBed()
        val threeStops = List(3) { """{"placeId":"chetwood","weather":"frost"}""" }.joinToString(",", "[", "]")
        store.sessions.startGathering(GatheringSession(stopsJson = threeStops, startedAtMs = 0, durationMs = 1, workRequestId = "job"))
        garden.plant(rules, 0, TATERS, fine)
        walk(3)
        assertNull(garden.harvest(rules, 0))
        walk(fine.stops)
        assertNotNull(garden.harvest(rules, 0))
    }

    @Test
    fun `harvest and plant again puts the same crop straight back`() = runBlocking {
        garden.plantFirstBed(rules)
        walk(fine.stops)
        garden.harvest(rules, 0, plantAgain = true)
        assertEquals(rules.harvest - fine.plants, have(TATERS))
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
    fun `a finished page is what opens up a new plant and a new bed`() {
        val started = mapOf(BERRY to FieldNote(BERRY, trips = 5, bestFinds = FINDS_TO_FINISH - 1))
        val finished = mapOf(BERRY to FieldNote(BERRY, trips = 5, bestFinds = FINDS_TO_FINISH))
        assertEquals(listOf(TATERS), plantable(rules, ingredients, started, emptySet()).map { it.id })
        assertFalse(canDig(rules, beds = 1, plantable(rules, ingredients, started, emptySet())))
        assertEquals(setOf(TATERS, BERRY), plantable(rules, ingredients, finished, emptySet()).map { it.id }.toSet())
        assertTrue(canDig(rules, beds = 1, plantable(rules, ingredients, finished, emptySet())))
    }

    @Test
    fun `a cutting brought home can be grown without finishing its page`() = runBlocking {
        player.addCutting(BERRY)
        player.addCutting(BERRY)
        val cuttings = dao.state!!.cuttings
        assertEquals(setOf(BERRY), cuttings)
        assertTrue(plantable(rules, ingredients, emptyMap(), cuttings).any { it.id == BERRY })
        assertTrue(canDig(rules, beds = 1, plantable(rules, ingredients, emptyMap(), cuttings)))
    }

    @Test
    fun `meat can't be grown`() {
        val hog = mapOf("hog" to FieldNote("hog", trips = 9, bestFinds = 9))
        assertFalse(plantable(rules, ingredients, hog, emptySet()).any { it.id == "hog" })
    }

    @Test
    fun `better crops cost more and take longer, and every crop gives back more than it took`() {
        rules.crops.zipWithNext { plain, better ->
            assertTrue(better.grade > plain.grade)
            assertTrue(better.plants > plain.plants && better.compost > plain.compost && better.stops > plain.stops)
        }
        assertTrue(rules.crops.all { it.plants < rules.harvest })
    }
}
