package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.cuttings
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
private const val SAGE = "sage"        // also grows wild

class GardenTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val rules: Garden = json.decodeFromString(read("garden"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))

    private val fullTime = rules.minutesToGrow * 60_000L
    private val rotated = rules.minutesAfterAnotherCrop * 60_000L

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState() }
    private val player = PlayerRepository(dao)
    private val garden = store.garden(player)

    private suspend fun have(id: String) = store.inventory.ingredientQty(id)
    private suspend fun bareBedAndTaters() { garden.digFirstBed(); player.addCutting(TATERS) }

    @Test
    fun `a new game has one bare bed, and nothing to plant`() = runBlocking {
        garden.digFirstBed()
        assertEquals(listOf(null), garden.observeBeds().first().map { it.ingredientId })
        assertTrue(plantable(ingredients, dao.state!!.cuttings).isEmpty())
        assertFalse(garden.plant(rules, 0, TATERS, now = 0))
        assertNull(garden.harvest(rules, 0, now = fullTime))
    }

    @Test
    fun `a bed planted with fast timers on is ready sooner`() = runBlocking {
        bareBedAndTaters()
        assertTrue(garden.plant(rules, 0, TATERS, now = 0) { timerMs(it, isFast = true) })
        assertNull(garden.harvest(rules, 0, now = fullTime / 60 - 1))
        assertEquals(TATERS, garden.harvest(rules, 0, now = fullTime / 60))
    }

    @Test
    fun `a bed is ready when its time is up, and not before`() = runBlocking {
        bareBedAndTaters()
        assertTrue(garden.plant(rules, 0, TATERS, now = 1000))
        assertNull(garden.harvest(rules, 0, now = 999 + fullTime))
        assertEquals(TATERS, garden.harvest(rules, 0, now = 1000 + fullTime))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `a harvest is only given once, however long the player was away`() = runBlocking {
        bareBedAndTaters()
        garden.plant(rules, 0, TATERS, now = 0)
        val muchLater = fullTime * 10
        garden.harvest(rules, 0, muchLater)
        assertNull(garden.harvest(rules, 0, muchLater))
        assertEquals(rules.harvest, have(TATERS))
    }

    @Test
    fun `harvesting leaves the bed bare, and the same clipping plants it again`() = runBlocking {
        bareBedAndTaters()
        garden.plant(rules, 0, TATERS, now = 0)
        garden.harvest(rules, 0, now = fullTime)
        assertNull(garden.observeBeds().first().single().ingredientId)
        assertTrue(garden.plant(rules, 0, TATERS, now = fullTime))
        assertEquals(TATERS, garden.harvest(rules, 0, now = fullTime * 2))
        assertEquals(rules.harvest * 2, have(TATERS))
    }

    @Test
    fun `nothing grows without a clipping, and one is enough for good`() = runBlocking {
        bareBedAndTaters()
        assertFalse(garden.plant(rules, 0, SAGE))
        player.addCutting(SAGE)
        assertTrue(garden.plant(rules, 0, SAGE))
        assertTrue(garden.plant(rules, 0, TATERS))
        assertTrue(garden.plant(rules, 0, SAGE))
    }

    @Test
    fun `a different crop from last time grows faster, and the same one doesn't`() = runBlocking {
        bareBedAndTaters()
        player.addCutting(SAGE)
        assertTrue(rotated < fullTime)
        garden.plant(rules, 0, TATERS, now = 0)
        garden.harvest(rules, 0, now = fullTime)

        garden.plant(rules, 0, TATERS, now = 0)
        assertNull(garden.harvest(rules, 0, now = rotated))
        assertEquals(TATERS, garden.harvest(rules, 0, now = fullTime))

        garden.plant(rules, 0, SAGE, now = 0)
        assertEquals(SAGE, garden.harvest(rules, 0, now = rotated))
        garden.plant(rules, 0, TATERS, now = 0)
        assertEquals(TATERS, garden.harvest(rules, 0, now = rotated))
    }

    @Test
    fun `swapping a crop before it's harvested doesn't count as a different one`() = runBlocking {
        bareBedAndTaters()
        player.addCutting(SAGE)
        garden.plant(rules, 0, SAGE, now = 0)
        garden.plant(rules, 0, TATERS, now = 0)     // nothing has been harvested here yet
        assertNull(garden.harvest(rules, 0, now = rotated))
        garden.harvest(rules, 0, now = fullTime)

        garden.plant(rules, 0, SAGE, now = 0)
        garden.plant(rules, 0, TATERS, now = 0)     // back to what grew here last
        assertNull(garden.harvest(rules, 0, now = rotated))
    }

    @Test
    fun `each bed remembers its own last crop`() = runBlocking {
        bareBedAndTaters()
        dao.state = dao.state!!.copy(money = rules.bedPrices.first())
        garden.buyBed(rules)
        garden.plant(rules, 0, TATERS, now = 0)
        garden.harvest(rules, 0, now = fullTime)
        assertEquals(listOf(TATERS, null), garden.observeBeds().first().sortedBy { it.id }.map { it.lastCropId })
    }

    @Test
    fun `planting what's already there doesn't start it again`() = runBlocking {
        bareBedAndTaters()
        garden.plant(rules, 0, TATERS, now = 0)
        assertFalse(garden.plant(rules, 0, TATERS, now = 500))
        assertNotNull(garden.harvest(rules, 0, now = fullTime))
    }

    @Test
    fun `beds cost gold, once each, until there's no more room`() = runBlocking {
        garden.digFirstBed()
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
    fun `a bed gives more than a whole day spent gathering the same thing`() {
        val land: Land = json.decodeFromString(read("land"))
        assertTrue(rules.harvest > land.haul * land.partsOfDay.size)
    }

    @Test
    fun `meat can't be grown`() {
        val everything = ingredients.map { it.id }.toSet()
        assertFalse(plantable(ingredients, everything).any { it.kind == "meat" || it.kind == "fish" })
    }
}
