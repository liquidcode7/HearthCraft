package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.FakePlayerStateDao
import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val TOBY = "old_toby"
private const val TATERS = "taters"
private const val DAY = 9L

/** What each gathering and gardening skill does, on the game's own data. */
class OutdoorSkillsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val land = lands.first()
    private val beds: Garden = json.decodeFromString(read("garden"))
    private val leaf: PipeWeed = json.decodeFromString(read("pipeweed"))
    private val house: House = json.decodeFromString(read("house"))
    private val ale: Ale = json.decodeFromString(read("ale"))
    private fun perks(vararg amounts: Pair<Perk, Int>) = Perks(mapOf(*amounts))

    private val store = InMemoryStore()
    private val dao = FakePlayerStateDao().apply { state = PlayerState(household = Household(built = setOf(SPICE_SHELF), leaves = setOf(TOBY)).saved()) }
    private val player = PlayerRepository(dao)
    private val garden = store.garden(player)
    private val weed = store.pipeWeed(player)
    private val home get() = dao.state!!.home
    private suspend fun have(id: String) = store.inventory.ingredientQty(id)

    // ── Paths ──

    @Test
    fun `trips get quicker sooner, start quicker, and end quicker`() {
        fun minutes(perks: Perks, trips: Int) = stopMinutes(land.with(perks), FieldNote("chetwood", trips = trips))
        assertEquals(10 to 6, minutes(Perks(), 0) to minutes(Perks(), 500))
        assertEquals(9, minutes(perks(Perk.TRIPS_TO_LEARN to 3), 3))
        assertEquals(8, minutes(perks(Perk.NEW_PLACE_MINUTES to 8), 0))
        assertEquals("exploring too", 8, stopMinutes(land.with(perks(Perk.NEW_PLACE_MINUTES to 8)), null))
        assertEquals(4, minutes(perks(Perk.QUICKEST_STOP to 4), 500))
    }

    @Test
    fun `the Road takes two hours at best, both ways`() {
        val quick = lands.map { it.with(perks(Perk.ROAD_MINUTES to 120)) }
        assertEquals(180, roadMinutes(lands, land.id, LONE_LANDS))
        assertEquals(120, roadMinutes(quick, land.id, LONE_LANDS))
        assertEquals(120, roadMinutes(quick, LONE_LANDS, land.id))
    }

    // ── Finds ──

    private val withAnExtra = Stop("chetwood", "boar")
    private val withNone = Stop(land.places.first { it.addInId.isEmpty() && it.opensWith.isEmpty() }.id)
    private fun found(perks: Perks, stops: List<Stop>) = (1..4000).map { addInsFound(land.with(perks), stops, Random(it)) }

    @Test
    fun `sharp eyes find extras more often, and a handful finds two`() {
        assertEquals(1320f, found(perks(Perk.ADD_IN_CHANCE to 33), listOf(withAnExtra)).count { it.isNotEmpty() }.toFloat(), 100f)
        val some = found(perks(Perk.ADD_IN_PAIR to 30), listOf(withAnExtra)).filter { it.isNotEmpty() }
        assertEquals(0.3f, some.count { it.size == 2 } / some.size.toFloat(), 0.05f)
        assertTrue(some.all { it.size <= 2 && it.toSet().size == 1 })
    }

    @Test
    fun `odd corners give places without an extra of their own one from around there`() {
        assertTrue(found(Perks(), listOf(withNone)).all { it.isEmpty() })
        val some = found(perks(Perk.ODD_CORNERS to 10), listOf(withNone))
        assertEquals(400f, some.count { it.isNotEmpty() }.toFloat(), 70f)
        assertEquals(land.addInsHere.toSet(), some.flatten().toSet())
        assertTrue("exploring isn't a place", found(perks(Perk.ODD_CORNERS to 100), listOf(Stop("north"))).all { it.isEmpty() })
    }

    @Test
    fun `not empty-handed only helps a whole day that found nothing`() {
        val half = perks(Perk.NOT_EMPTY_HANDED to 50)
        assertEquals(2000f, found(half, List(land.partsOfDay.size) { withNone }).count { it.isNotEmpty() }.toFloat(), 130f)
        assertTrue("not a whole day", found(half, listOf(withNone)).all { it.isEmpty() })
        val always = land.with(perks(Perk.NOT_EMPTY_HANDED to 100)).copy(addInChance = 100)
        assertEquals("it already found some", land.partsOfDay.size, addInsFound(always, List(land.partsOfDay.size) { withAnExtra }, Random(1)).size)
    }

    // ── Lore ──

    @Test
    fun `green eye adds the same at every level, even at the most`() {
        val keen = land.with(perks(Perk.CLIPPINGS to 8))
        assertEquals(clippingChance(land, 1) + 8, clippingChance(keen, 1))
        assertEquals(clippingChance(land, 90) + 8, clippingChance(keen, 90))
    }

    @Test
    fun `a nose for yeast finds it twice as often`() {
        val state = PlayerState(aleProgress = AleStep.ENTERED.ordinal)
        val apples = listOf(Stop("hedgerows", "apples"))
        fun finds(land: Land) = (1..5000).count { ale.lookForYeast(state, apples, land, DAY, Random(it)).found != null } / 50f
        assertEquals(finds(land) * 2, finds(land.with(perks(Perk.YEAST to 200))), 4f)
    }

    @Test
    fun `gold turns up on the road`() {
        assertEquals(0, coinsFound(land, List(100) { withNone }, Random(1)))
        val gold = coinsFound(land.with(perks(Perk.COINS to 20)), List(5000) { withNone }, Random(1))
        assertEquals(0, gold % 5)
        assertEquals(1000f, gold / 5f, 100f)
    }

    @Test
    fun `chosen surprises come home, and the rest are still luck`() {
        val streams = land.places.first { it.id == "streams" }
        val (going, first, second) = streams.ingredientIds
        fun haul(vararg chosen: String) = (1..50).map { dayOut(land, listOf(Stop(streams.id, going, chosen = chosen.toList())), Travels(), emptySet(), 1, Random(it)).finds.associate { f -> f.ingredientId to f.quantity } }
        assertTrue(haul(first).all { (it[first] ?: 0) >= 1 && it.values.sum() == land.haul + land.surprises })
        assertEquals("the other one is still luck", 2, haul(first).toSet().size)
        assertTrue(haul(first, second).all { it == mapOf(going to land.haul, first to 1, second to 1) })
        assertTrue("two of the same is fine", haul(first, first).all { it == mapOf(going to land.haul, first to 2) })
        assertTrue("never more than there are", haul(first, second, first).all { it.values.sum() == land.haul + land.surprises })
        assertTrue("nor something that isn't there", haul("honeycomb_of_gold").all { "honeycomb_of_gold" !in it })
        assertEquals(Stop("chetwood"), json.decodeFromString<Stop>("""{"placeId":"chetwood"}"""))
    }

    // ── Beds ──

    private suspend fun grown(rules: Garden, crop: String = TATERS, random: Random = Random(1)): String? {
        val ready = garden.observeBeds().first().first().readyAt
        return garden.harvest(rules, 0, now = ready, today = DAY, random = random)
    }
    private suspend fun plantTaters(rules: Garden = beds) { garden.digFirstBed(); player.addCutting(TATERS); assertTrue(garden.plant(rules, 0, TATERS, now = 0)) }

    @Test
    fun `a harvest teaches 10, and 5 more after something else`() = runBlocking {
        plantTaters()
        grown(beds)
        assertEquals("a new bed has nothing to follow", 10, home.gardeningXp)
        assertEquals(setOf(TATERS), home.pickedOn(DAY))
        garden.plant(beds, 0, TATERS, now = 0)
        grown(beds)
        assertEquals(20, home.gardeningXp)
        player.addCutting("sage")
        garden.plant(beds, 0, "sage", now = 0)
        grown(beds)
        assertEquals(35, home.gardeningXp)
    }

    @Test
    fun `good soil speeds up beds and whatever grows back by itself, and nothing else`() {
        val good = perks(Perk.GROWS_FASTER to 20)
        assertEquals(24 to 16, beds.with(good).let { it.minutesToGrow to it.minutesAfterAnotherCrop })
        val builds = house.builds + lands.flatMap { it.builds + it.stills }
        builds.forEach { build ->
            val before = build.makes ?: return@forEach
            assertEquals(build.id, if (before.startsItself) before.minutes * 80 / 100 else before.minutes, build.with(good).makes!!.minutes)
        }
        assertEquals("rosehips go by the hedge", 480, growingMinutes(beds.with(good), "rosehips", TATERS))
    }

    @Test
    fun `a bed can come again, and it's still the player's to change`() = runBlocking {
        val always = beds.with(perks(Perk.COMES_AGAIN to 100))
        plantTaters(always)
        assertEquals(TATERS, grown(always))
        val bed = garden.observeBeds().first().single()
        assertEquals(TATERS, bed.ingredientId)
        assertNull("not ripe twice", garden.harvest(always, 0, now = beds.minutesToGrow * 60_000L, today = DAY))
        assertEquals(beds.harvest, have(TATERS))
        player.addCutting("sage")
        assertTrue(garden.plant(always, 0, "sage", now = 0))
    }

    @Test
    fun `the inn takes a basket once a day, or twice`() = runBlocking {
        player.addCutting(TATERS)
        store.inventory.addIngredient(TATERS, 35)
        store.inventory.addIngredient("boar", 35)
        assertFalse("not without the skill", garden.tradeBasket(beds, TATERS, DAY))
        val once = beds.with(perks(Perk.BASKETS to 1))
        assertFalse("they can't grow boar", garden.tradeBasket(once, "boar", DAY))
        assertTrue(garden.tradeBasket(once, TATERS, DAY))
        assertFalse(garden.tradeBasket(once, TATERS, DAY))
        assertTrue(garden.tradeBasket(beds.with(perks(Perk.BASKETS to 2)), TATERS, DAY))
        assertEquals(15 to 10, have(TATERS) to dao.state!!.money)
        assertTrue(garden.tradeBasket(once, TATERS, DAY + 1))
        assertFalse("only 5 left", garden.tradeBasket(once, TATERS, DAY + 2))
        assertEquals(5, have(TATERS))
    }

    // ── Hedgerow ──

    @Test
    fun `a bed grows rosehips for the spice shelf, but only with the skill and the shelf`() = runBlocking {
        garden.digFirstBed()
        assertFalse(garden.plant(beds, 0, "rosehips", now = 0))
        val hedge = beds.with(perks(Perk.ROSEHIPS to 2))
        assertFalse("mustard is another skill", garden.plant(hedge, 0, "hot_mustard", now = 0))
        assertTrue(garden.plant(hedge, 0, "rosehips", now = 0))
        assertNull(garden.harvest(hedge, 0, now = 8 * HOUR_MS - 1, today = DAY))
        assertEquals("rosehips", garden.harvest(hedge, 0, now = 8 * HOUR_MS, today = DAY))
        assertEquals(mapOf("rosehips" to 2), home.addIns)
        assertEquals("not in the pantry", 0, have("rosehips"))
        assertEquals(10, home.gardeningXp)
        assertEquals(4 * 60, growingMinutes(beds.with(perks(Perk.ROSEHIPS to 1, Perk.HEDGE_HOURS to 4)), "rosehips", null))
        player.changeHome { it.copy(built = emptySet()) }
        assertFalse(garden.plant(hedge, 0, "rosehips", now = 0))
    }

    @Test
    fun `a hedge planted before the points were taken back still gives one`() = runBlocking {
        garden.digFirstBed()
        garden.plant(beds.with(perks(Perk.ROSEHIPS to 2)), 0, "rosehips", now = 0)
        assertEquals("rosehips", garden.harvest(beds.with(perks(Perk.COMES_AGAIN to 100)), 0, now = 8 * HOUR_MS, today = DAY))
        assertEquals(mapOf("rosehips" to 1), home.addIns)
        assertNull("and doesn't come again", garden.observeBeds().first().single().ingredientId)
    }

    @Test
    fun `the hives may give a dark honey too`() = runBlocking {
        val homeRepo = HouseRepository(store.inventory, player, store.combat, store.transactions)
        val always = perks(Perk.DARK_COMB to 100)
        val hives = house.builds.first { it.makes?.id == "honey" }
        val orchard = house.builds.first { it.makes?.id == "apples" }
        assertEquals("dark_honey", hives.with(always).alsoGives(home, Random(1)))
        assertNull(hives.alsoGives(home, Random(1)))
        assertNull(orchard.with(always).alsoGives(home, Random(1)))
        assertNull("nowhere to put it", hives.with(always).alsoGives(Household(), Random(1)))
        player.changeHome { it.copy(built = it.built + hives.id, readyAt = mapOf(hives.id to 0L)) }
        assertTrue(homeRepo.collect(hives, 1_000, now = 0, alsoGives = "dark_honey", today = DAY))
        assertFalse(homeRepo.collect(hives, 1_000, now = 0, alsoGives = "dark_honey", today = DAY))
        assertEquals(mapOf("dark_honey" to 1), home.addIns)
        assertEquals(setOf("honey"), home.pickedOn(DAY))
    }

    // ── Leaf ──

    private suspend fun jars() = weed.observeJars().first()
    private suspend fun growLeaf(rules: PipeWeed, random: Random = Random(1)) {
        assertTrue(weed.plant(rules, 0, TOBY, now = 0))
        assertTrue(weed.harvest(rules, 0, now = rules.minutesToGrow * MINUTE_MS, random = random))
    }

    @Test
    fun `leaf grows faster, packs tighter, and can fill two jars`() = runBlocking {
        weed.digFirstBed()
        growLeaf(leaf)
        assertEquals(listOf(8), jars().map { it.pipefuls })
        assertEquals(40, home.gardeningXp)
        val best = leaf.with(perks(Perk.LEAF_MINUTES to 180, Perk.JAR_PIPES to 10, Perk.JARS to 12, Perk.SECOND_JAR to 100))
        assertEquals(180 to 12, best.minutesToGrow to best.jars)
        growLeaf(best)
        assertEquals(listOf(8, 10, 10), jars().map { it.pipefuls })
        assertEquals("one harvest, however many jars", 80, home.gardeningXp)
    }

    @Test
    fun `with one jar empty, only one is filled`() = runBlocking {
        weed.digFirstBed()
        repeat(leaf.jars - 1) { growLeaf(leaf) }
        growLeaf(leaf.with(perks(Perk.SECOND_JAR to 100)))
        assertEquals(leaf.jars, jars().size)
    }

    @Test
    fun `more jars than the shelf holds after the points are taken back does no harm`() = runBlocking {
        weed.digFirstBed()
        val long = leaf.with(perks(Perk.JARS to 12))
        repeat(12) { growLeaf(long) }
        dao.state = dao.state!!.copy(money = 500)
        assertEquals(0, leaf.emptyJars(jars()))
        assertFalse(leaf.hasEmptyJar(jars()))
        assertFalse(weed.sendForLeaf(leaf, listOf(TOBY, TOBY), now = 0))
        player.changeHome { it.copy(fetching = Fetch(listOf(TOBY, TOBY), backAt = 0)) }
        assertFalse(weed.takeLeaf(leaf, now = 0))
        assertEquals(12, jars().size)
    }

    @Test
    fun `jars the hobbit buys hold 8, and ones from your beds go by your skill`() = runBlocking {
        weed.digFirstBed()
        val tight = leaf.with(perks(Perk.JAR_PIPES to 10))
        weed.plant(tight, 0, TOBY, now = 0)
        dao.state = dao.state!!.copy(money = 500)
        val ripe = tight.minutesToGrow * MINUTE_MS
        assertTrue(weed.sendForLeaf(tight, listOf(TOBY, TOBY), now = ripe))
        assertTrue(weed.takeLeaf(tight, now = ripe + tight.fetching.hours * HOUR_MS))
        assertEquals(listOf(8, 10), jars().map { it.pipefuls }.sorted())
    }
}
