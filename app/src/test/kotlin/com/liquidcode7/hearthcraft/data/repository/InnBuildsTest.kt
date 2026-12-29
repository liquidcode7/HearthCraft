package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.INN_KITCHEN
import com.liquidcode7.hearthcraft.data.model.INN_OVEN
import com.liquidcode7.hearthcraft.data.model.INN_TABLE
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Inn
import com.liquidcode7.hearthcraft.data.model.JobKind
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.LONG_TABLE
import com.liquidcode7.hearthcraft.data.model.Shelf
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.cookingPlacesAt
import com.liquidcode7.hearthcraft.data.model.cuttingsWanted
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.hasKitchenAt
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.isJobDone
import com.liquidcode7.hearthcraft.data.model.jobSoFar
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.saved
import com.liquidcode7.hearthcraft.data.model.tableIn
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.ui.viewmodel.campNotice
import com.liquidcode7.hearthcraft.ui.viewmodel.innNotice
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val WAIT = 1_000L
private const val GOBLINS = "greycloaks_goblins"
private const val BAND = "greycloaks"

/** Fixing up the Forsaken Inn, on the game's own data. */
class InnBuildsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val land = landsFrom(listOf(read("land"), read("lone_lands"))).last()
    private val house: House = json.decodeFromString(read("house"))
    private val inn = json.decodeFromString<List<Inn>>(read("inns")).first { it.landId == LONE_LANDS }
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val addIns: List<AddIn> = json.decodeFromString(read("addins"))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
    private val state get() = dao.state!!

    private fun starting(home: Household = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1)), gold: Int = 1000, cuttings: String = "") {
        dao.state = PlayerState(chosenBandId = BAND, money = gold, household = home.saved(), cuttingIds = cuttings)
    }
    private fun build(id: String): HomeBuild = land.builds.first { it.id == id }
    private fun job(kind: JobKind): HomeBuild = land.builds.first { it.job?.kind == kind }
    private suspend fun pay(build: HomeBuild) = work.build(build, land, inn, WAIT, now = 0)

    @Test
    fun `everything they make or ask for is in the game, and grows somewhere here`() {
        val wild = land.places.flatMap { it.ingredientIds }
        assertTrue(land.builds.mapNotNull { it.job }.filter { it.what.isNotEmpty() }.all { it.what in wild })
        for (makes in land.builds.mapNotNull { it.makes }) {
            if (makes.goesTo == Shelf.SPICE_SHELF) assertTrue(addIns.any { it.id == makes.id }) else assertTrue(ingredients.any { it.id == makes.id })
            assertTrue(wild.containsAll(makes.takes.keys))
        }
        assertTrue("nothing shares a name with something in Bree", land.builds.none { build -> house.builds.any { it.id == build.id } })
        assertTrue(land.builds.all { it.opensWith.isNotEmpty() })
    }

    @Test
    fun `nothing can be fixed up until the goblins are beaten, and then the oven is only a matter of gold`() = runBlocking {
        val oven = build(INN_OVEN)
        starting(Household(landId = LONE_LANDS))
        assertFalse(pay(oven))
        starting(gold = oven.price - 1)
        assertFalse(pay(oven))
        starting(gold = oven.price)
        assertTrue(pay(oven))
        assertFalse("only once", pay(oven))
        assertEquals(0, state.money)
    }

    @Test
    fun `the inn's oven and kitchen work at the inn, and not in Bree`() {
        val built = setOf(INN_OVEN, INN_KITCHEN)
        starting(Household(landId = LONE_LANDS))
        assertEquals(listOf(0, 1), cookingPlacesAt(state, 0))
        assertFalse(hasKitchenAt(state, 0))
        starting(Household(landId = LONE_LANDS, built = built))
        assertEquals(listOf(0, 1, 2, 3), cookingPlacesAt(state, 0))
        assertTrue(hasKitchenAt(state, 0))
        starting(Household(landId = BREE_LAND, built = built))
        assertEquals(listOf(0), cookingPlacesAt(state, 0))
        assertFalse(hasKitchenAt(state, 0))
    }

    @Test
    fun `the kitchen waits for enough Superb meals from here`() = runBlocking {
        val kitchen = job(JobKind.COOK_SUPERB)
        val wanted = kitchen.job!!.count
        starting()
        player.cookedSuperb(BREE_LAND, 9)
        player.cookedSuperb(LONE_LANDS, wanted - 1)
        assertEquals(wanted - 1, kitchen.jobSoFar(state, land, inn))
        assertFalse(pay(kitchen))
        player.cookedSuperb(LONE_LANDS, 3)
        assertEquals("it stops at what was asked for", wanted, kitchen.jobSoFar(state, land, inn))
        assertTrue(pay(kitchen))
    }

    @Test
    fun `the table waits for guests fed at this inn, not at the Pony`() = runBlocking {
        val table = job(JobKind.FEED_GUESTS)
        val wanted = table.job!!.count
        fun fed(count: Int) = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), visits = mapOf("A hobbit from Staddle" to 9, inn.guests[0] to 1, inn.guests[1] to count - 1))
        starting(fed(wanted - 1))
        assertFalse(pay(table))
        starting(fed(wanted))
        assertTrue(pay(table))
    }

    @Test
    fun `the shed takes the juniper once, and then smokes venison`() = runBlocking {
        val shed = job(JobKind.BRING)
        val (_, count, what) = shed.job!!
        starting()
        store.inventory.addIngredient(what, count - 1)
        assertFalse("not enough", work.bring(shed))
        assertEquals(count - 1, store.inventory.ingredientQty(what))
        assertFalse(pay(shed))
        store.inventory.addIngredient(what, count + 1)
        assertTrue(work.bring(shed))
        assertFalse("already brought", work.bring(shed))
        assertEquals(count, store.inventory.ingredientQty(what))
        assertTrue(pay(shed))
        store.inventory.addIngredient("venison", 1)
        assertTrue(work.start(shed, WAIT, now = 0))
        assertTrue(work.collect(shed, WAIT, now = WAIT))
        assertFalse(work.collect(shed, WAIT, now = 9 * WAIT))
        assertEquals(mapOf("smoked_venison" to shed.makes!!.quantity), state.home.addIns)
    }

    @Test
    fun `nobody can hand over juniper before the inn is open`() = runBlocking {
        val shed = job(JobKind.BRING)
        starting(Household(landId = LONE_LANDS))
        store.inventory.addIngredient(shed.job!!.what, 9)
        assertFalse(work.bring(shed))
        assertEquals(9, store.inventory.ingredientQty(shed.job!!.what))
    }

    @Test
    fun `a cutting opens the trees, and they grow back by themselves`() = runBlocking {
        val trees = build("inn_hazels")
        starting(cuttings = "bilberries")
        assertFalse(pay(trees))
        starting(cuttings = "bilberries,hazelnuts")
        assertTrue(pay(trees))
        assertFalse(work.collect(trees, WAIT, now = WAIT - 1))
        assertTrue(work.collect(trees, WAIT, now = WAIT))
        assertEquals(trees.makes!!.quantity, store.inventory.ingredientQty("hazelnuts"))
        assertTrue(innNotice(Notice("Nobody waiting"), state, inn, land, now = 2 * WAIT).needsYou)
    }

    @Test
    fun `days out here can find both cuttings`() {
        assertEquals(setOf("hazelnuts", "bilberries"), land.cuttingsWanted())
        for (what in land.cuttingsWanted()) {
            val place = land.places.first { what in it.ingredientIds }
            val stops = listOf(Stop(place.id, what))
            assertTrue(what, (1..200).any { seed -> what in dayOut(land, stops, Travels(), land.cuttingsWanted(), 1, Random(seed)).travels.clippings })
        }
    }

    @Test
    fun `sitting down at the inn's table needs that table, and pays once`() = runBlocking {
        assertEquals(LONG_TABLE, tableIn(BREE_LAND))
        assertEquals(INN_TABLE, tableIn(LONE_LANDS))
        val dish = "hazelnut_dumplings"
        val plates = List(house.tableMeals) { Serving(dish, Grade.FINE.ordinal) }
        repeat(house.tableMeals * 2) { store.inventory.addPreparedFood(dish, Grade.FINE.ordinal) }
        store.report = CombatReport(BAND, GOBLINS, "Goblins", "VICTORY", 10, 10, "", 0, 0, 0f, 7L, xpGranted = 200)
        var given = 0
        suspend fun sitDown() = work.shareTable(house, INN_TABLE, BAND, plates, winXp = 200) { given += it }
        starting(Household(landId = LONE_LANDS, built = setOf(LONG_TABLE)))
        assertFalse("the long table stayed in Bree", sitDown())
        starting(Household(landId = LONE_LANDS, built = setOf(INN_TABLE)))
        assertTrue(sitDown())
        assertFalse(sitDown())
        assertEquals(house.tableXp(200), given)
    }

    @Test
    fun `the inn's button says when something there is ready, and the camp's stays quiet`() {
        val home = Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), built = setOf("inn_hives"), readyAt = mapOf("inn_hives" to WAIT))
        fun notice(now: Long) = innNotice(Notice("Nobody waiting"), PlayerState(household = home.saved()), inn, land, now)
        assertFalse(notice(WAIT - 1).needsYou)
        assertEquals(Notice("The innkeeper's hives: ready", needsYou = true), notice(WAIT))
        assertEquals(Notice("Two fires"), campNotice(home, WAIT))
    }

    @Test
    fun `each land's bees only make honey there`() = runBlocking {
        starting(Household(landId = LONE_LANDS, wins = mapOf(GOBLINS to 1), built = setOf("beehives"), readyAt = mapOf("beehives" to 0L)))
        assertFalse("not before the heather", pay(build("inn_hives")))
        store.inventory.addIngredient("heather_tips", 6)
        assertTrue(work.bring(build("inn_hives")))
        assertEquals(0, store.inventory.ingredientQty("heather_tips"))
        assertFalse("Bree's hives stayed in Bree", "inn_hives" in state.home.built)
        assertTrue(pay(build("inn_hives")))
        assertTrue(work.collect(build("inn_hives"), WAIT, now = WAIT))
        assertFalse("they have to fill the combs again", work.collect(build("inn_hives"), WAIT, now = WAIT))
        assertEquals(build("inn_hives").makes!!.quantity, store.inventory.ingredientQty("honey"))
    }

    @Test
    fun `everything together costs what was agreed`() {
        assertEquals(580, land.builds.filter { it.id != "inn_hives" }.sumOf { it.price })     // Weathertop's shelf is the other 20
        assertEquals("the hives came later, and cost the same as Bree's", house.builds.single { it.id == "beehives" }.price, build("inn_hives").price)
        starting()
        assertTrue(land.builds.filter { it.job == null }.all { it.isJobDone(state, land, inn) })
    }
}
