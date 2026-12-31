package com.liquidcode7.hearthcraft.data.repository

import kotlinx.coroutines.flow.first
import com.liquidcode7.hearthcraft.ui.viewmodel.houseNotice
import com.liquidcode7.hearthcraft.ui.viewmodel.withDraughts
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.data.model.cameThrough
import com.liquidcode7.hearthcraft.data.model.HomeBuild
import com.liquidcode7.hearthcraft.data.model.stillsAt
import com.liquidcode7.hearthcraft.data.model.OLD_HOUSE
import com.liquidcode7.hearthcraft.data.model.House
import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.EncounterSession
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Draught
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Trip
import com.liquidcode7.hearthcraft.data.model.PACKS
import com.liquidcode7.hearthcraft.data.model.cookingPlacesAt
import com.liquidcode7.hearthcraft.data.model.countsFrom
import com.liquidcode7.hearthcraft.data.model.hasKitchenAt
import com.liquidcode7.hearthcraft.data.model.home
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.isAt
import com.liquidcode7.hearthcraft.data.model.isOnTheRoad
import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.roadMinutes
import com.liquidcode7.hearthcraft.data.model.saved
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.liquidcode7.hearthcraft.data.model.SkillTrees
import com.liquidcode7.hearthcraft.data.model.passingNow
import org.junit.Assert.assertNull
import org.junit.Test

private const val WAIT = 1_000L
private const val BAND = "greycloaks"

/** Going to another land and back, on the game's own data. */
class TravelTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val bree = lands.first()
    private val loneLands = lands[1]
    private val recipes: List<Recipe> = json.decodeFromString(read("recipes"))
    private val fights: List<Encounter> = json.decodeFromString<List<Encounter>>(read("encounters")).filter { !it.parked }

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val travel = TravelRepository(player, store.sessions, store.garden(player), store.transactions)
    private val home get() = dao.state!!.home

    private fun starting(home: Household = Household(built = setOf(PACKS))) {
        dao.state = PlayerState(chosenBandId = BAND, household = home.saved())
    }
    private suspend fun goEast(now: Long = 0) = travel.setOff(loneLands, WAIT, now)

    @Test
    fun `they need their packs, and then the road takes as long as it takes`() = runBlocking {
        starting(Household())
        assertFalse(goEast())
        assertEquals(BREE_LAND, home.landId)
        starting()
        assertTrue(goEast())
        assertTrue(home.isOnTheRoad(WAIT - 1))
        assertFalse(home.isAt(LONE_LANDS, WAIT - 1))
        assertTrue(home.isAt(LONE_LANDS, WAIT))
        assertFalse(home.isAt(BREE_LAND, WAIT))
    }

    @Test
    fun `nobody turns round halfway, and there's no going where they already are`() = runBlocking {
        starting()
        assertFalse(travel.setOff(bree, WAIT, now = 0))
        goEast()
        assertFalse(travel.setOff(bree, WAIT, now = WAIT - 1))
        assertFalse(goEast(now = WAIT))
        assertTrue(travel.setOff(bree, WAIT, now = WAIT))
        assertTrue(home.isAt(BREE_LAND, 2 * WAIT))
    }

    @Test
    fun `the innkeeper lends them the still before the goblins are beaten, and it pays out once`() = runBlocking {
        val still = loneLands.stills.first()
        val makes = still.makes!!
        val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
        val inn = loneLands.closed.single { it.gives.isNotEmpty() }
        assertEquals(listOf(inn.gives), still.needs)
        assertTrue(fights.any { it.id == inn.opensWith && it.landId == LONE_LANDS })
        assertTrue(json.decodeFromString<List<Draught>>(read("draughts")).any { it.id == makes.id } && loneLands.places.any { it.ingredientIds.containsAll(makes.takes.keys) })
        val (sloes, count) = makes.takes.entries.single()
        store.inventory.addIngredient(sloes, 2 * count)
        starting(Household(landId = LONE_LANDS))
        assertFalse("nobody has lent it to them yet", work.start(still, WAIT, now = 0))
        work.learn(inn.gives)
        assertTrue(work.start(still, WAIT, now = 0))
        assertFalse("already brewing", work.start(still, WAIT, now = 0))
        assertFalse(work.collect(still, WAIT, now = WAIT - 1))
        assertTrue(work.collect(still, WAIT, now = WAIT))
        assertFalse(work.collect(still, WAIT, now = WAIT))
        assertEquals(mapOf(makes.id to makes.quantity), home.brewed)
        assertEquals("a batch teaches healing, once", PlayerRepository.XP_HOH_REPEAT, dao.state!!.hohXp)
        assertEquals(count, store.inventory.ingredientQty(sloes))
    }

    @Test
    fun `the Hope draught takes three things, and brewing it opens the way to Weathertop`() = runBlocking {
        val still = loneLands.stills.single { it.makes!!.id == "hope_draught" }
        val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
        val hill = fights.single { it.id == "greycloaks_weathertop" }
        starting(Household(landId = LONE_LANDS, learned = setOf("inn_still_lent"), wins = mapOf("greycloaks_rhudaur_men" to 1)))
        assertEquals(setOf("juniper", "athelas", "honey"), still.makes!!.takes.keys)
        val (missing, count) = still.makes!!.takes.entries.last()
        (still.makes!!.takes - missing).forEach { (id, needed) -> store.inventory.addIngredient(id, needed) }
        assertFalse("not without all of it", work.start(still, WAIT, now = 0))
        store.inventory.addIngredient(missing, count)
        assertTrue(work.start(still, WAIT, now = 0))
        assertTrue("all of it is used", still.makes!!.takes.keys.all { store.inventory.ingredientQty(it) == 0 })
        assertFalse("not until there's a draught to take", hill.needs in home.done)
        assertTrue(work.collect(still, WAIT, now = WAIT))
        assertTrue(hill.needs in home.done)
        assertTrue("enough for everyone", home.brewed.getValue("hope_draught") >= 4)
    }

    @Test
    fun `a Rider goes by once, after the Rhudaur Men, and opens Aldric's other skill`() {
        val tree = json.decodeFromString<SkillTrees>(read("skills")).of("captain")!!
        val before = Household(wins = mapOf("greycloaks_spiders" to 1))
        assertNull(loneLands.passingNow(before.done))
        val beaten = before.copy(wins = before.wins + ("greycloaks_rhudaur_men" to 1))
        val rider = loneLands.passingNow(beaten.done)!!
        assertNull("nor in Bree", bree.passingNow(beaten.done))
        assertNull("the other skill isn't there yet", tree.knownTo(beaten.done).otherChoice("avenged"))
        val after = beaten.copy(learned = setOf(rider.id))
        assertNull("only once", loneLands.passingNow(after.done))
        assertEquals("called_back", tree.knownTo(after.done).otherChoice("avenged")!!.id)
    }

    @Test
    fun `draughts are brewed in the Houses of Healing, with whatever still is where they are`() {
        val house = json.decodeFromString<House>(read("house"))
        val stillRoom = house.builds.single { it.isStill }
        val (lent, second, last) = loneLands.stills
        val fights = json.decodeFromString<List<Encounter>>(read("encounters"))
        val gift = lent.needs.single()
        assertEquals(emptyList<HomeBuild>(), stillsAt(bree, house, Household()))
        assertEquals(listOf(stillRoom), stillsAt(bree, house, Household(built = setOf(OLD_HOUSE, stillRoom.id), learned = setOf(gift))))
        assertEquals("the still-room is back in Bree", emptyList<HomeBuild>(), stillsAt(loneLands, house, Household(built = setOf(OLD_HOUSE, stillRoom.id))))
        assertEquals(listOf(lent), stillsAt(loneLands, house, Household(learned = setOf(gift))))
        val beatenSpiders = Household(learned = setOf(gift), wins = mapOf("greycloaks_goblins" to 1, "greycloaks_spiders" to 1))
        assertEquals("beating the spiders gives venom, but not what it's for", listOf(lent), stillsAt(loneLands, house, beatenSpiders))
        val rhudaur = fights.single { it.id == "greycloaks_rhudaur_men" }
        assertEquals("they find that out from the Rhudaur Men", listOf(lent, second), stillsAt(loneLands, house, beatenSpiders.cameThrough(rhudaur, isWon = false, emptyMap(), wereCold = false)))
        assertTrue("and one more is written on the wall of their fort, once they're beaten", last in stillsAt(loneLands, house, beatenSpiders.copy(wins = beatenSpiders.wins + (rhudaur.id to 1))))
        val draughts = json.decodeFromString<List<Draught>>(read("draughts"))
        val toBeHad = loneLands.places.flatMap { it.ingredientIds } + fights.flatMap { it.spoils.keys }
        for (still in loneLands.stills) assertTrue(still.id, draughts.any { it.id == still.makes!!.id } && toBeHad.containsAll(still.makes!!.takes.keys - "honey"))

        val done = Household(built = setOf(OLD_HOUSE, stillRoom.id), readyAt = mapOf(stillRoom.id to WAIT))
        val well = Notice("All well")
        assertEquals(well, withDraughts(well, listOf(stillRoom), done, now = WAIT - 1))
        assertEquals(Notice("Draughts ready", needsYou = true), withDraughts(well, listOf(stillRoom), done, now = WAIT))
        assertEquals("someone hurt comes first", Notice("1 recovering", true), withDraughts(Notice("1 recovering", true), listOf(stillRoom), done, now = WAIT))
        assertFalse("not the house's business", houseNotice(done, house, gold = 0).needsYou)
    }

    @Test
    fun `clearing draughts from an older save go back to burdock, once`() = runBlocking {
        starting(Household(landId = LONE_LANDS, brewed = mapOf("clearing_draught" to 2, "sloe_draught" to 1), readyAt = mapOf("inn_still_clearing" to 5L), drinks = mapOf("mira" to "clearing_draught")))
        val work = HouseRepository(store.inventory, player, store.combat, store.transactions)
        val before = store.inventory.ingredientQty("burdock")
        repeat(2) { work.returnClearingDraughts() }
        assertEquals("two thirds of a batch, and one that was brewing", 3 + 4, store.inventory.ingredientQty("burdock") - before)
        assertEquals(mapOf("sloe_draught" to 1), home.brewed)
        assertTrue(home.readyAt.isEmpty() && home.drinks.isEmpty())
    }

    @Test
    fun `everyone has to be home first`() = runBlocking {
        starting()
        store.sessions.startGathering(GatheringSession(stopsJson = "[]", startedAtMs = 0, durationMs = 1, workRequestId = "x"))
        assertFalse("someone is out gathering", goEast())
        store.sessions.clearGathering()
        store.sessions.startEncounter(EncounterSession(bandId = BAND, encounterId = "x", startedAtMs = 0, durationMs = 1, workRequestId = "x"))
        assertFalse("the company is in a fight", goEast())
        store.sessions.clearEncounter(BAND)
        starting(Household(built = setOf(PACKS), trip = Trip("x", emptyMap())))
        assertFalse("they're at a campfire", goEast())
        starting()
        assertTrue(goEast())
    }

    @Test
    fun `the road teaches the dishes that can be cooked on the first day there`() = runBlocking {
        starting()
        goEast()
        assertEquals(loneLands.teaches.toSet(), player.getDiscoveredRecipeIds())
        val growsThere = knownPlaces(loneLands, emptyMap()).flatMap { it.ingredientIds }
        for (id in loneLands.teaches) assertTrue(id, recipes.first { it.id == id }.ingredients.all { it.id in growsThere })
    }

    @Test
    fun `the proper kitchen and the oven stay in Bree, and the camp has two fires`() {
        val state = PlayerState(hasSecondFire = true, hasKitchen = true, household = Household(built = setOf(PACKS, "stone_oven")).saved())
        assertEquals(4, cookingPlacesAt(state, now = 0).size)
        assertTrue(hasKitchenAt(state, now = 0))
        val away = state.copy(household = state.home.copy(landId = LONE_LANDS).saved())
        assertEquals(listOf(0, 1), cookingPlacesAt(away, now = 0))
        assertFalse(hasKitchenAt(away, now = 0))
    }

    @Test
    fun `nobody cooks on the road, in either direction`() = runBlocking {
        starting(Household(built = setOf(PACKS)))
        goEast()
        assertEquals(emptyList<Int>(), cookingPlacesAt(player.get()!!, now = WAIT - 1))
        assertEquals(listOf(0, 1), cookingPlacesAt(player.get()!!, now = WAIT))
        travel.setOff(bree, WAIT, now = WAIT)
        assertEquals(emptyList<Int>(), cookingPlacesAt(player.get()!!, now = 2 * WAIT - 1))
        assertEquals(listOf(0), cookingPlacesAt(player.get()!!, now = 2 * WAIT))
    }

    @Test
    fun `the way there and back takes the same time, a few hours`() {
        assertEquals(roadMinutes(lands, BREE_LAND, LONE_LANDS), roadMinutes(lands, LONE_LANDS, BREE_LAND))
        assertTrue(roadMinutes(lands, BREE_LAND, LONE_LANDS) in 120..300)
    }

    @Test
    fun `a new land leaves out whatever is the same as Bree-land`() {
        assertEquals(bree.haul, loneLands.haul)
        assertEquals(bree.partsOfDay, loneLands.partsOfDay)
        assertEquals(bree.sights, loneLands.sights)
    }

    @Test
    fun `no two lands share a place or a way, because they're saved together`() {
        val ids = lands.flatMap { land -> land.places.map { it.id } + land.directions.map { it.id } }
        assertEquals(ids.distinct(), ids)
    }

    @Test
    fun `everything in the Lone-lands can be found, cooked and learned there`() {
        val ingredients = json.decodeFromString<List<Ingredient>>(read("ingredients")).map { it.id }
        val wild = loneLands.places.filter { it.opensWith.isEmpty() }
        val found = loneLands.directions.flatMap { it.finds }.filter { it.isNotEmpty() }
        assertEquals(wild.map { it.id }.toSet(), loneLands.startingPlaces.toSet() + found)
        assertTrue(loneLands.places.flatMap { it.ingredientIds }.all { it in ingredients })
        assertTrue(loneLands.directions.flatMap { it.brings }.all { it in ingredients })
        val dishes = recipes.filter { it.recipeClass == FOOD_CLASS && it.landId == LONE_LANDS }
        assertEquals(4, dishes.size)
        assertTrue(dishes.flatMap { it.ingredients }.all { needed -> wild.any { needed.id in it.ingredientIds } })
        assertEquals(dishes.map { it.id }.toSet(), loneLands.teaches.toSet() + loneLands.places.map { it.teaches }.filter { it.isNotEmpty() })
        assertTrue(loneLands.places.map { it.opensWith }.filter { it.isNotEmpty() }.all { opener -> fights.any { it.id == opener && it.landId == LONE_LANDS } })
    }

    @Test
    fun `finding a place teaches its dish, once`() = runBlocking {
        starting()
        player.learnFrom(loneLands, listOf("hazel_copse"))
        player.learnFrom(loneLands, listOf("hazel_copse", "red_marsh"))
        assertEquals(setOf("hazelnut_dumplings"), player.getDiscoveredRecipeIds())
    }

    @Test
    fun `a win on the road opens a place there and nothing in Bree`() = runBlocking {
        starting()
        val fight = fights.first { it.landId == LONE_LANDS }
        ErrandRepository(store.inventory, player, store.transactions).won(fight.id, emptyList(), loneLands, visitsToTrust = 3)
        val explored = countsFrom(dao.state!!.explored)
        assertTrue(knownPlaces(loneLands, explored).any { it.opensWith == fight.id })
        assertEquals(bree.startingPlaces.toSet(), knownPlaces(bree, explored).map { it.id }.toSet())
    }

    @Test
    fun `there's a bed for them at the camp, and just the one however often they go`() = runBlocking {
        starting()
        goEast()
        travel.setOff(bree, WAIT, now = WAIT)
        goEast(now = 2 * WAIT)
        val beds = store.garden(player).observeBeds().first()
        assertEquals(1, beds.count { it.landId == LONE_LANDS })
    }
}
