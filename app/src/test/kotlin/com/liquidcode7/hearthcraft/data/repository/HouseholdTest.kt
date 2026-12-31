package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.CombatReport
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val STEW = "spiced_mutton_roast"
private const val PIE = "boar_with_apples"
private const val MARSH_WIN = "greycloaks_neekerbreekers"
private const val WAIT = 1_000L
private val FINE = Grade.FINE.ordinal

/** The house, the errands, tonight's supper and the spice shelf, on the game's own data. */
class HouseholdTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val house: House = json.decodeFromString(read("house"))
    private val errands: List<Errand> = json.decodeFromString(read("errands"))
    private val addIns: List<AddIn> = json.decodeFromString(read("addins"))
    private val land: Land = json.decodeFromString(read("land"))
    private val pony: Inn = json.decodeFromString<List<Inn>>(read("inns")).first()
    private val fightIds = json.decodeFromString<List<Encounter>>(read("encounters")).filter { !it.parked }.map { it.id }

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState(money = 1000) }
    private val player = PlayerRepository(dao)
    private val inn = InnRepository(store.inventory, player, store.transactions)
    private val asking = ErrandRepository(store.inventory, player, store.transactions)
    private val homeRepo = HouseRepository(store.inventory, player, store.combat, store.transactions)
    private val home get() = dao.state!!.home

    private fun build(id: String) = house.builds.first { it.id == id }
    private fun errand(id: String) = errands.first { it.id == id }
    private fun starting(home: Household, money: Int = 1000) { dao.state = PlayerState(money = money, household = home.saved()) }
    private suspend fun finish(id: String) = asking.finish(errand(id), errands, land, pony.visitsToTrust)

    @Test
    fun `the household comes back from the save as it was`() {
        val home = Household(built = setOf("house"), visits = mapOf("A dwarf" to 2), supper = Supper(STEW, 6, 27, 5L), mixesKnown = setOf("honey_marrow"))
        assertEquals(home, PlayerState(household = home.saved()).home)
        assertEquals(setOf(SECOND_HEARTH), PlayerState(hasSecondFire = true).home.built)
    }

    @Test
    fun `everything that opens something else is real`() {
        val ids = house.builds.map { it.id } + errands.map { it.id } + fightIds + BEATEN_BY_COLD
        assertEquals(ids.distinct(), ids)
        assertTrue(house.builds.flatMap { it.needs }.all { it in ids + EXPLORED_ALL })
        assertTrue(errands.flatMap { it.comesAfter + listOf(it.opensFight, it.fightId).filter(String::isNotEmpty) }.all { it in ids })
        assertTrue(land.places.map { it.opensWith }.filter { it.isNotEmpty() }.all { it in ids })
        assertTrue((pony.news.flatMap { listOf(it.after, it.until) }.filter { it.isNotEmpty() } + pony.arrives.values + house.keepsakes.keys).all { it in ids })
        assertTrue(errands.filter { it.isGuest }.all { it.who in pony.guests } && pony.arrives.keys.all { it in pony.guests })
        val yeasts = json.decodeFromString<Ale>(read("ale")).yeasts.map { it.id }
        assertTrue(errands.map { it.yeastId }.filter { it.isNotEmpty() }.all { it in yeasts })
        val shelf = addIns.map { it.id }
        assertTrue((errands.flatMap { it.addIns.keys } + land.places.map { it.addInId }.filter { it.isNotEmpty() } + house.builds.mapNotNull { it.makes }.filter { it.goesTo == Shelf.SPICE_SHELF }.map { it.id }).all { it in shelf })
    }

    @Test
    fun `everything in Bree can be built, and every errand finished, starting from nothing`() {
        var done = setOf(EXPLORED_ALL, BEATEN_BY_COLD) + fightIds
        repeat(20) {
            done = done + house.builds.filter { it.isOpen(done) }.map { it.id } + errands.filter { done.containsAll(it.comesAfter) }.map { it.id }
        }
        assertTrue((house.builds.map { it.id } + errands.map { it.id } - done).isEmpty())
    }

    @Test
    fun `winning a fight pays at least what four Common meals would have sold for`() {
        val fourMeals = 4 * pony.gold[Grade.COMMON.ordinal]
        json.decodeFromString<List<Encounter>>(read("encounters")).filter { !it.parked }.forEach { assertTrue(it.id, it.rewardMoneyMin >= fourMeals) }
    }

    @Test
    fun `nothing is built before the house, without the gold, or twice`() = runBlocking {
        assertFalse(homeRepo.build(build(SECOND_HEARTH), land, pony, 0))
        assertTrue(homeRepo.build(build(OLD_HOUSE), land, pony, 0))
        assertTrue(homeRepo.build(build(SECOND_HEARTH), land, pony, 0))
        assertFalse(homeRepo.build(build(SECOND_HEARTH), land, pony, 0))
        assertFalse(homeRepo.build(build(STONE_OVEN), land, pony, 0))
        assertEquals(1000 - build(OLD_HOUSE).price - build(SECOND_HEARTH).price, dao.state!!.money)
        assertTrue(dao.state!!.hasSecondFire)
    }

    @Test
    fun `giving up a skill doesn't make anyone forget what they've seen`() = runBlocking {
        starting(Household())
        val tree = Json.decodeFromString<SkillTrees>(javaClass.classLoader!!.getResourceAsStream("data/skills.json")!!.bufferedReader().readText()).of("fighter")!!
        val (first, next) = tree.colors.first().let { it.first.id to it.left.first().id }
        for (tapped in listOf(first, next, first)) homeRepo.tapSkill("mira", tree, tapped, points = 8, isLastOpen = false)
        val home = dao.state!!.home
        assertEquals(emptySet<String>(), home.skills["mira"])
        assertEquals("it's still clear", 0, tree.stepsOff(next, emptySet(), home.fightSkillsFound["mira"].orEmpty()))
        assertNull("and it's only theirs", home.fightSkillsFound["cael"])
    }

    @Test
    fun `a second hearth and a stone oven cook four things at once`() {
        assertEquals(listOf(0), cookingPlaces(hasSecondHearth = false, hasOven = false))
        assertEquals(COOKING_PLACES, cookingPlaces(hasSecondHearth = true, hasOven = true).size)
        assertEquals(3, cookingPlaces(hasSecondHearth = false, hasOven = true).size)
    }

    @Test
    fun `the orchard pays once each time it's ready, and starts again by itself`() = runBlocking {
        starting(Household(built = setOf("house"), helped = setOf("staddle")))
        val orchard = build("orchard")
        assertTrue(homeRepo.build(orchard, land, pony, WAIT, now = 0))
        assertFalse(homeRepo.collect(orchard, WAIT, now = WAIT - 1))
        assertTrue(homeRepo.collect(orchard, WAIT, now = WAIT))
        assertFalse(homeRepo.collect(orchard, WAIT, now = WAIT))
        assertTrue(homeRepo.collect(orchard, WAIT, now = 2 * WAIT))
        assertEquals(orchard.makes!!.quantity * 2, store.inventory.ingredientQty("apples"))
    }

    @Test
    fun `the smokehouse needs boar, and fills the spice shelf`() = runBlocking {
        starting(Household(built = setOf("house", "smokehouse")))
        val smokehouse = build("smokehouse")
        assertFalse(homeRepo.start(smokehouse, WAIT, now = 0))
        store.inventory.addIngredient("boar", 2)
        assertTrue(homeRepo.start(smokehouse, WAIT, now = 0))
        assertFalse("already smoking", homeRepo.start(smokehouse, WAIT, now = 0))
        assertTrue(homeRepo.collect(smokehouse, WAIT, now = WAIT))
        assertFalse(homeRepo.collect(smokehouse, WAIT, now = 9 * WAIT))
        assertEquals(mapOf("smoked_bacon" to smokehouse.makes!!.quantity), home.addIns)
        assertEquals(1, store.inventory.ingredientQty("boar"))
    }

    @Test
    fun `losing to the cold opens the still-room, and the still-room opens the way to the pepper`() = runBlocking {
        val stillRoom = build(STILL_ROOM)
        starting(Household(built = setOf(OLD_HOUSE)))
        assertFalse(stillRoom.isOpen(home.done))
        starting(Household(built = setOf(OLD_HOUSE), learned = setOf(BEATEN_BY_COLD)))
        assertTrue(homeRepo.build(stillRoom, land, pony, WAIT))
        val (pepper, count) = stillRoom.makes!!.takes.entries.single()
        assertTrue(knownPlaces(land, countsFrom(dao.state!!.explored)).any { pepper in it.ingredientIds })
        store.inventory.addIngredient(pepper, count)
        assertTrue(homeRepo.start(stillRoom, WAIT, now = 0))
        assertTrue(homeRepo.collect(stillRoom, WAIT, now = WAIT))
        assertFalse(homeRepo.collect(stillRoom, WAIT, now = WAIT))
        assertEquals(mapOf(stillRoom.makes!!.id to stillRoom.makes!!.quantity), home.brewed)
    }

    @Test
    fun `a guest asks for help once they've been fed enough times`() = runBlocking {
        val pedlar = errand("pedlar")
        repeat(pony.visitsToTrust) { visit ->
            assertEquals("visit $visit", emptyList<String>(), home.asked)
            dao.state = dao.state!!.copy(guestName = pedlar.who, guestDishId = STEW)
            store.inventory.addPreparedFood(STEW, FINE)
            assertTrue(inn.serveGuest(pony, errands, Serving(STEW, FINE)))
        }
        assertEquals(listOf("pedlar"), home.asked)
    }

    @Test
    fun `strangers come in before people who already trust the player, and some wait for a win`() {
        val trusted = Household(visits = mapOf("A pedlar with a lame pony" to pony.visitsToTrust))
        val guests = (1..200).map { nextGuest(pony, trusted, listOf(STEW), lastDish = "")!!.name }.toSet()
        assertEquals(setOf("A farmer with mud to the knees"), guests)
        val later = (1..500).map { nextGuest(pony, Household(wins = mapOf(MARSH_WIN to 1, "greycloaks_wolves" to 1)), listOf(STEW), "")!!.name }.toSet()
        assertEquals(pony.guests.toSet(), later)
    }

    @Test
    fun `no more than three errands are open, and the next comes up when one is done`() = runBlocking {
        starting(Household(visits = pony.guests.associateWith { 3 }))
        asking.won(MARSH_WIN, errands, land, pony.visitsToTrust)
        assertEquals(listOf("butterbur", "pedlar", "farmer"), home.asked)
        store.inventory.addIngredient("sage", 5)
        assertTrue(finish("pedlar"))
        assertFalse("only once", finish("pedlar"))
        assertEquals(1, store.inventory.ingredientQty("sage"))
        assertEquals(listOf("butterbur", "farmer", "staddle"), home.asked)
        assertEquals(errand("pedlar").addIns, home.addIns)
    }

    @Test
    fun `meals are handed over one at a time, and only ones that will do`() = runBlocking {
        starting(Household(asked = listOf("butterbur", "dwarf")))
        repeat(5) { store.inventory.addPreparedFood(STEW, FINE) }
        assertTrue(asking.giveMeal(errand("butterbur"), Serving(STEW, FINE)))
        assertFalse("the same dish again", asking.giveMeal(errand("butterbur"), Serving(STEW, FINE)))
        assertFalse("not good enough", asking.giveMeal(errand("dwarf"), Serving(STEW, FINE)))
        assertFalse("not asked", asking.giveMeal(errand("ranger"), Serving(STEW, FINE)))
        assertFalse(finish("butterbur"))
        assertEquals(4, store.inventory.preparedFoodQty(STEW))
    }

    @Test
    fun `a win opens its place on the map, and coming home from a day out doesn't close it`() = runBlocking {
        asking.won(MARSH_WIN, errands, land, pony.visitsToTrust)
        player.remember(Travels(explored = mapOf("north" to 1)), sights = 0)
        assertTrue("marsh" in knownPlaces(land, countsFrom(dao.state!!.explored)).map { it.id })
    }

    @Test
    fun `tonight's supper pays once, and pays more for a change`() = runBlocking {
        starting(Household(helped = setOf(SUPPER_SLATE)), money = 0)
        repeat(12) { store.inventory.addPreparedFood(STEW, FINE) }
        assertTrue(inn.startSupper(pony, Serving(STEW, FINE), 6, WAIT, now = 0))
        assertFalse("one a night", inn.startSupper(pony, Serving(STEW, FINE), 6, WAIT, now = 0))
        assertNull(inn.collectSupper(pony, now = WAIT - 1))
        assertEquals(27, inn.collectSupper(pony, now = WAIT))
        assertNull(inn.collectSupper(pony, now = WAIT))
        assertTrue(inn.startSupper(pony, Serving(STEW, FINE), 6, WAIT, now = WAIT))
        assertEquals(18, inn.collectSupper(pony, now = 2 * WAIT))
        assertEquals(45, dao.state!!.money)
        assertFalse("nothing left", inn.startSupper(pony, Serving(STEW, FINE), 1, WAIT))
    }

    @Test
    fun `nobody runs the slate until Butterbur hands it over`() = runBlocking {
        store.inventory.addPreparedFood(STEW, FINE)
        assertFalse(inn.startSupper(pony, Serving(STEW, FINE), 1, WAIT))
    }

    @Test
    fun `someone who eats their favorite shows it, once`() {
        val rosehips = addIns.first { it.id == "rosehips" }
        val after = Household().eaten(mapOf("mira" to rosehips, "cael" to rosehips))
        assertEquals(setOf("mira"), after.favorites)
        assertEquals(setOf("mira"), after.justFound)
        assertTrue(after.eaten(mapOf("mira" to rosehips)).justFound.isEmpty())
    }

    @Test
    fun `everyone has exactly one favorite, and no two people share one`() {
        // Smoked venison is the Lone-lands' smoked bacon, so whoever loves one loves the other.
        val loved = addIns.distinctBy { it.effect }.flatMap { it.lovedBy }
        addIns.groupBy { it.effect }.values.forEach { same -> assertEquals(1, same.map { Triple(it.text, it.amount, it.lovedBy) }.distinct().size) }
        assertEquals(json.decodeFromString<List<BandMember>>(read("band_members")).filter { it.bandId == "greycloaks" }.map { it.id }.sorted(), loved.sorted())
        assertTrue(addIns.all { it.lovedBy.size == 1 })
    }

    @Test
    fun `everyone sits down once after a win, and never without enough meals`() = runBlocking {
        starting(Household(built = setOf(OLD_HOUSE, LONG_TABLE)))
        var given = 0
        val plates = List(house.tableMeals) { Serving(STEW, FINE) }
        suspend fun sitDown() = homeRepo.shareTable(house, LONG_TABLE, "company", plates, winXp = 30) { given += it }
        fun report(outcome: String) = CombatReport("company", "wolves", "Wolves", outcome, 10, 10, "", 0, 0, 0f, 7L, xpGranted = 30)
        store.report = report("DEFEAT")
        repeat(house.tableMeals * 2) { store.inventory.addPreparedFood(STEW, FINE) }
        assertFalse(sitDown())
        store.report = report("VICTORY")
        assertTrue(sitDown())
        assertFalse(sitDown())
        assertEquals(house.tableXp(30), given)
        assertEquals(30 + given, store.report!!.xpGranted)
        assertEquals(house.tableMeals, store.inventory.preparedFoodQty(STEW))
    }
}
