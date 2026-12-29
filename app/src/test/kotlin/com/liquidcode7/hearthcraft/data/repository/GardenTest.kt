package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.ui.viewmodel.gardenDetail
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

    private val lands = landsFrom(listOf(read("land"), read("lone_lands")))
    private val bree = lands.first()
    private val loneLands = lands.last()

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
        garden.buyBed(rules, bree)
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
        assertFalse(garden.buyBed(rules, bree))
        dao.state = dao.state!!.copy(money = rules.bedPrices.sum())
        rules.bedPrices.forEach { assertTrue(garden.buyBed(rules, bree)) }
        assertEquals(0, dao.state!!.money)
        assertEquals(1 + rules.bedPrices.size, garden.observeBeds().first().size)
        dao.state = dao.state!!.copy(money = 10_000)
        assertFalse(garden.buyBed(rules, bree))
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

    private suspend fun bedsIn(land: Land) = garden.observeBeds().first().filter { it.landId == land.id }

    @Test
    fun `every land has one free bed, and only ever one`() = runBlocking {
        garden.digFirstBed()
        repeat(2) { garden.digFirstBed(loneLands.id) }
        assertEquals(1 to 1, bedsIn(bree).size to bedsIn(loneLands).size)
        assertEquals("they don't share a number", 2, garden.observeBeds().first().map { it.id }.toSet().size)
    }

    @Test
    fun `more beds in the Lone-lands need the field, and don't use up the room in Bree`() = runBlocking {
        garden.digFirstBed()
        garden.digFirstBed(loneLands.id)
        dao.state = dao.state!!.copy(money = 10_000)
        assertFalse(garden.buyBed(rules, loneLands))
        assertEquals(10_000, dao.state!!.money)

        player.changeHome { it.copy(learned = setOf(loneLands.bedsNeed)) }
        rules.bedPrices.forEach { assertTrue(garden.buyBed(rules, loneLands)) }
        assertFalse(garden.buyBed(rules, loneLands))
        assertTrue(garden.buyBed(rules, bree))
        assertEquals(2 to 1 + rules.bedPrices.size, bedsIn(bree).size to bedsIn(loneLands).size)
    }

    @Test
    fun `a harvest leaves the bed where it was`() = runBlocking {
        garden.digFirstBed(loneLands.id)
        player.addCutting(TATERS)
        val bed = bedsIn(loneLands).single().id
        garden.plant(rules, bed, TATERS, now = 0)
        garden.harvest(rules, bed, now = fullTime)
        assertEquals(TATERS, bedsIn(loneLands).single().lastCropId)
    }

    @Test
    fun `the garden shows the beds where they are, counted from 1`() = runBlocking {
        garden.digFirstBed()
        garden.digFirstBed(loneLands.id)
        fun shown(land: Land, home: Household = Household()) = runBlocking { gardenDetail(rules, land, PlayerState(household = home.saved()), garden.observeBeds().first(), ingredients) }
        assertEquals(listOf(1), shown(loneLands).beds.map { it.number })
        assertNull(shown(loneLands).bedPrice)
        assertEquals(loneLands.bedsNote, shown(loneLands).note)
        assertEquals(rules.bedPrices.first() to "", shown(loneLands, Household(learned = setOf(loneLands.bedsNeed))).let { it.bedPrice to it.note })
        assertEquals(rules.bedPrices.first() to "", shown(bree).let { it.bedPrice to it.note })
        assertTrue(shown(bree).hasLeafBeds && !shown(loneLands).hasLeafBeds)
    }

    @Test
    fun `what the draughts are brewed from can be grown, except juniper, honey from the hives, and what a fight brings home`() {
        val all = ingredients.map { it.id }.toSet()
        assertTrue(plantable(ingredients, all).map { it.id }.containsAll(loneLands.stills.flatMap { it.makes!!.takes.keys } - setOf("spider_venom", "juniper", "honey")))
    }
}
