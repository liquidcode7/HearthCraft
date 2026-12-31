package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import com.liquidcode7.hearthcraft.ui.viewmodel.Notice
import com.liquidcode7.hearthcraft.ui.viewmodel.innNotice
import com.liquidcode7.hearthcraft.ui.viewmodel.upgradesIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val BRIDGE_TROLL = "greycloaks_bridge_troll"
private const val TROLL_BAND = "greycloaks_troll_band"
private const val CHASE = "greycloaks_weathertop_chase"
private const val WAIT = 1_000L
private val PLATE = Serving("goose_and_crab_apples", Grade.FINE.ordinal)

/** The Trollshaws: nobody lives there, so a lamp in the window does what an inn's common room does elsewhere. */
class WatchHouseTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws")))
    private val land = lands.last()
    private val inn = json.decodeFromString<List<Inn>>(read("inns")).first { it.landId == TROLLSHAWS }
    private val lamp = inn.lamp!!
    private val house: House = json.decodeFromString(read("house"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val recipes: List<Recipe> = json.decodeFromString(read("recipes"))
    private val addIns: List<AddIn> = json.decodeFromString(read("addins"))
    private val fights = json.decodeFromString<List<com.liquidcode7.hearthcraft.data.model.Encounter>>(read("encounters")).filter { it.landId == TROLLSHAWS }

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao()
    private val player = PlayerRepository(dao)
    private val guests = InnRepository(store.inventory, player, store.transactions)
    private val state get() = dao.state!!
    private val home get() = state.home
    private val lit get() = state.at(inn).lamp

    private fun starting(home: Household = Household()) {
        dao.state = PlayerState(chosenBandId = "greycloaks", household = home.copy(landId = TROLLSHAWS, wins = home.wins + (BRIDGE_TROLL to 1), built = home.built + SPICE_SHELF).saved())
    }

    /** Lights it and waits. [luck] decides whether anyone comes. */
    private suspend fun oneNight(luck: Int = 1): LampMorning? {
        store.inventory.addPreparedFood(PLATE.recipeId, PLATE.grade)
        assertTrue(guests.lightLamp(inn, PLATE, WAIT, now = 0, random = Random(luck)))
        return guests.answerLamp(inn, land, now = WAIT)
    }

    @Test
    fun `lighting it takes the meal, and nothing happens until the night is over`() = runBlocking {
        starting()
        assertFalse("there's no meal", guests.lightLamp(inn, PLATE, WAIT, now = 0))
        store.inventory.addPreparedFood(PLATE.recipeId, PLATE.grade)
        assertTrue(guests.lightLamp(inn, PLATE, WAIT, now = 0))
        assertEquals(0, store.inventory.preparedFoodQty(PLATE.recipeId))
        assertNull(guests.answerLamp(inn, land, now = WAIT - 1))
        store.inventory.addPreparedFood(PLATE.recipeId, PLATE.grade)
        assertFalse("one lamp", guests.lightLamp(inn, PLATE, WAIT, now = 0))
        assertTrue(guests.answerLamp(inn, land, now = WAIT) != null)
        assertNull("only once", guests.answerLamp(inn, land, now = WAIT))
        assertNull(lit)
    }

    @Test
    fun `the first night always brings the first visitor, who eats and leaves something behind`() = runBlocking {
        for (luck in 1..20) {
            starting()
            val morning = oneNight(luck)!!
            assertEquals(lamp.first, morning.visitor)
            assertTrue(morning.words.isNotEmpty())
            assertEquals(1, home.addIns.values.sum())
            assertTrue(home.addIns.keys.single() in land.addInsHere)
        }
        assertEquals("the plate was eaten", 1, home.visits[lamp.first])
    }

    @Test
    fun `later on somebody comes about two nights in three, and otherwise you get your meal back`() = runBlocking {
        var came = 0
        val nights = 600
        repeat(nights) { luck ->
            starting(Household(visits = mapOf(lamp.first to 1), heard = mapOf(lamp.first to 1)))
            val before = store.inventory.preparedFoodQty(PLATE.recipeId)
            val morning = oneNight(luck)!!
            if (morning.visitor.isEmpty()) {
                assertEquals("they keep the meal", before + 1, store.inventory.preparedFoodQty(PLATE.recipeId))
                assertTrue(morning.words in lamp.nobody)
                assertTrue(home.addIns.isEmpty())
            } else came++
        }
        assertEquals(lamp.comesPercent.toFloat(), came * 100f / nights, 6f)
    }

    @Test
    fun `once the stone is back on the bridge, somebody comes every night`() = runBlocking {
        for (luck in 1..60) {
            starting(Household(visits = mapOf(lamp.first to 1), learned = setOf(lamp.alwaysAfter)))
            assertTrue(oneNight(luck)!!.visitor.isNotEmpty())
        }
    }

    @Test
    fun `everyone gives what they came with on their second visit, once, and it opens what it says`() = runBlocking {
        val opened = lamp.gives.values.map { it.id }
        val used = land.builds.flatMap { it.needs } + land.places.map { it.opensWith } + land.passings.map { it.after } + land.leafGround!!.needs
        assertTrue("$opened", used.containsAll(opened))
        for ((who, gift) in lamp.gives) {
            assertTrue(who, who in inn.guests && inn.lines.getValue(who).size >= 2)
            starting(Household(visits = inn.guests.associateWith { if (it == who) gift.visits - 1 else 9 }, wins = inn.arrives.values.associateWith { 1 }, learned = (opened - gift.id).toSet() + lamp.alwaysAfter))
            val morning = oneNight()!!
            assertEquals("whoever still has something to give comes first", who, morning.visitor)
            assertEquals(gift.words, morning.gift)
            assertTrue(gift.id in home.done)
            val places = land.places.filter { it.opensWith == gift.id }.map { it.id }
            assertTrue(countsFrom(state.explored).keys.containsAll(places))
            var again: LampMorning
            do again = oneNight(Random.nextInt())!! while (again.visitor != who)
            assertEquals("", again.gift)
        }
    }

    @Test
    fun `the watch-house opens when the troll is off the bridge, and its page says when someone's at the door`() = runBlocking {
        assertFalse(inn.isOpen(land, emptySet()))
        assertTrue(inn.isOpen(land, setOf(BRIDGE_TROLL)))
        starting()
        fun notice(now: Long) = innNotice(Notice("Nobody's waiting"), state, inn, land, now)
        assertFalse(notice(0).needsYou)
        store.inventory.addPreparedFood(PLATE.recipeId, PLATE.grade)
        guests.lightLamp(inn, PLATE, WAIT, now = 0)
        assertFalse(notice(WAIT - 1).needsYou)
        assertTrue(notice(WAIT).needsYou)
    }

    @Test
    fun `no hungry guest ever sits down there`() = runBlocking {
        starting()
        player.discoverRecipes(recipes.map { it.id })
        guests.welcomeGuest(inn, recipes)
        assertNull(state.at(inn).guest)
    }

    @Test
    fun `the way there is shut until the ring is off Weathertop`() = runBlocking {
        val travel = TravelRepository(player, store.sessions, store.garden(player), store.transactions)
        fun ready(vararg won: String) { dao.state = PlayerState(chosenBandId = "greycloaks", household = Household(landId = LONE_LANDS, built = setOf(PACKS), wins = won.associateWith { 1 }).saved()) }
        ready()
        assertFalse(land.canGoThere(home.done))
        assertFalse(travel.setOff(land, WAIT, now = 0))
        ready(CHASE)
        assertTrue(land.canGoThere(home.done))
        assertTrue(travel.setOff(land, WAIT, now = 0))
        assertTrue(lands.dropLast(1).all { it.canGoThere(emptySet()) })
        assertEquals(360, roadMinutes(lands, BREE_LAND, TROLLSHAWS))
        assertTrue(land.teaches.isNotEmpty())
    }

    @Test
    fun `its own oven, kitchen, table and shelf work there and nowhere else`() {
        val built = setOf(WATCH_OVEN, WATCH_KITCHEN)
        fun at(landId: String, built: Set<String>) = PlayerState(household = Household(landId = landId, built = built).saved())
        assertEquals(4, cookingPlacesAt(at(TROLLSHAWS, built), 0).size)
        assertTrue(hasKitchenAt(at(TROLLSHAWS, built), 0))
        assertEquals(2, cookingPlacesAt(at(LONE_LANDS, built), 0).size)
        assertFalse(hasKitchenAt(at(LONE_LANDS, built), 0))
        assertEquals(2, cookingPlacesAt(at(TROLLSHAWS, setOf(INN_OVEN, INN_KITCHEN)), 0).size)
        assertFalse(hasKitchenAt(at(TROLLSHAWS, setOf(INN_OVEN, INN_KITCHEN)), 0))
        assertEquals(WATCH_TABLE, tableIn(TROLLSHAWS))
        assertEquals("nobody holds an ale competition out here", AleStep.NO_COMPETITION, at(TROLLSHAWS, built + INN_OVEN).aleStepHere)
        assertTrue(land.builds.map { it.id }.containsAll(listOf(WATCH_OVEN, WATCH_KITCHEN, WATCH_TABLE, WATCH_SHELF)))
    }

    @Test
    fun `everything there is free, since nobody's buying, and all of it can be done without leaving`() {
        val everything = land.builds + land.stills
        assertTrue(everything.all { it.price == 0 })
        assertTrue(land.bedPrices!!.all { it == 0 })
        val fightIds = fights.map { it.id }
        val gifts = lamp.gives.values.map { it.id }
        for (build in everything) {
            assertTrue(build.id, build.needs.all { it in fightIds || it in gifts || it == "kept_$TROLLSHAWS" })
            assertTrue("${build.id} says what to do", build.isStill || build.needs.all { it in build.hints } && (build.job == null || "job" in build.hints))
            build.makes?.takes?.keys?.forEach { need -> assertTrue(need, land.places.any { need in it.ingredientIds }) }
        }
        assertTrue(land.bedsNeed in fightIds)
        assertTrue(upgradesIn(land.builds, isHome = true, PlayerState(household = Household(landId = TROLLSHAWS).saved()), land, inn).none { it.words.isEmpty() })
    }

    @Test
    fun `the food for every dish grows here, and every dish can be learned here`() {
        val dishes = recipes.filter { it.landId == TROLLSHAWS && it.recipeClass == FOOD_CLASS }
        assertEquals(4, dishes.size)
        val here = land.places.flatMap { it.ingredientIds }.toSet()
        for (dish in dishes) assertTrue(dish.id, here.containsAll(dish.ingredients.map { it.id }))
        assertEquals(dishes.map { it.id }.toSet(), (land.teaches + land.places.map { it.teaches }.filter { it.isNotEmpty() }).toSet())
        val known = ingredients.map { it.id }
        assertTrue(here.all { it in known } && land.directions.flatMap { it.brings }.all { it in here })
        val start = land.places.filter { it.id in land.startingPlaces }.flatMap { it.ingredientIds }
        for (dish in land.teaches) assertTrue("$dish can be cooked on the first day", start.containsAll(recipes.first { it.id == dish }.ingredients.map { it.id }))
        assertTrue(land.places.all { it.ingredientIds.size in 2..4 && it.lines.size == 3 })
        assertEquals("every place can be reached", land.places.map { it.id }.toSet(),
            (land.startingPlaces + land.directions.flatMap { it.finds }.filter { it.isNotEmpty() } + land.places.filter { it.opensWith in fights.map { f -> f.id } || it.opensWith in lamp.gives.values.map { g -> g.id } }.map { it.id }).toSet())
        assertTrue(land.addInsHere.all { id -> addIns.any { it.id == id } })
        assertTrue(listOf("dark_honey", "hot_mustard", "marrow_bone", "rosehips").all { it in land.addInsHere })
    }

    @Test
    fun `the older Ranger brings seedlings, so the patch is a bed as soon as the ground is mended`() = runBlocking {
        val ground = land.leafGround!!
        val weed = store.pipeWeed(player)
        starting(Household(leaves = setOf("southlinch")))
        assertFalse("nobody has offered", weed.askAbout(ground))
        player.changeHome { it.copy(learned = it.learned + ground.needs) }
        assertTrue(weed.askAbout(ground))
        player.changeHome { it.withSoil(ground.soilFrom(land.places.map { place -> Stop(place.id) }, it)) }
        repeat(9) { player.changeHome { it.withSoil(ground.ashFrom(it)) } }
        ground.soil.forEachIndexed { i, part ->
            assertTrue(weed.observeBeds().first().none { it.landId == TROLLSHAWS })
            assertTrue("$i", weed.digIn(ground, part.id, TROLLSHAWS))
        }
        assertEquals(1, weed.observeBeds().first().count { it.landId == TROLLSHAWS })
    }

    // ── The stones that are trolls ──

    private val stones = land.hidden.first { it.kind == HiddenKind.SHADOWS }
    private val evening = land.partsOfDay.lastIndex
    private fun go(part: Int, home: Household = Household(landId = TROLLSHAWS)) =
        visitAll(listOf(stones), land, home, emptySet(), emptySet(), isStruck = false, Random(1), listOf(Stop(stones.id, part = part))).single()

    @Test
    fun `only the evening's long shadows show where the cave is`() {
        assertEquals(TROLL_BAND, stones.opensWith)
        for (part in listOf(-1, 0, 1)) {
            assertFalse(stones.gives in go(part).home.done)
            assertTrue(go(part).words.isNotEmpty())
        }
        val found = go(evening)
        assertTrue(stones.gives in found.home.done)
        assertTrue(found.words != go(0).words)
        assertTrue("there's something to keep", stones.id in found.home.kept && "kept_$TROLLSHAWS" in found.home.done)
        assertEquals("the fight is what it opens", stones.gives, fights.single { it.needs.isNotEmpty() }.needs)
        assertEquals("and it's right there", stones.x to stones.y, fights.single { it.needs.isNotEmpty() }.let { it.x to it.y })
    }

    @Test
    fun `the stones come off the map once they've told all they know`() {
        fun open(home: Household) = openHidden(land, PlayerState(household = home.saved())).map { it.id }
        assertTrue(open(Household()).isEmpty())
        val beaten = Household(landId = TROLLSHAWS, wins = mapOf(TROLL_BAND to 1))
        assertEquals(listOf(stones.id), open(beaten))
        assertEquals(listOf(stones.id), open(go(0, beaten).home))
        assertTrue(open(go(evening, beaten).home).isEmpty())
    }

    @Test
    fun `a day saved before stops knew what time it was still opens`() {
        assertEquals(-1, json.decodeFromString<Stop>("""{"placeId":"beech_wood"}""").part)
    }
}
