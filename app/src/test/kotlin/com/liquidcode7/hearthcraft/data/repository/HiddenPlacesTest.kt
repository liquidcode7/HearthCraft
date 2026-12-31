package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.PlayerState
import com.liquidcode7.hearthcraft.data.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private const val GOBLINS = "greycloaks_goblins"
private const val SPIDERS = "greycloaks_spiders"

/** The four places where something happens. */
class HiddenPlacesTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val lands = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))
    private val bree = lands.first()
    private val loneLands = lands[1]
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val addIns: List<AddIn> = json.decodeFromString(read("addins"))
    private val growable = ingredients.filter { it.cultivatable }.map { it.id }.toSet()
    private fun place(id: String) = lands.flatMap { it.hidden }.first { it.id == id }
    private val stone get() = place("waystone")
    private fun go(place: HiddenPlace, home: Household, cuttings: Set<String> = emptySet(), isStruck: Boolean = false) =
        visit(place, loneLands, home, cuttings, growable, isStruck, Random(1))
    private val explored = loneLands.directions.associate { it.id to it.finds.size }

    @Test
    fun `there are four in the Lone-lands and one in the Trollshaws, and nothing in the game explains them`() {
        assertEquals(listOf(0, 4, 1, 0), lands.map { it.hidden.size })
        val lore = lands.flatMap { it.hidden }.flatMap { it.words + it.later }
        for (line in listOf("The bowl was empty. It had been washed.", "The meal is where you left it. There is frost on it.",
            "The wood was stacked and kept dry. The word to light it never came.", "Far to the north, a light answered. It has not been seen since.",
            "The herbs still come up in rows. There is a doorstep, and nothing behind it.", "One row was dug and never planted.",
            "Two seats are cut into the rock, looking west. Only one is worn.", "They sat in the worn one. It did not seem right to take the other.")) assertTrue(line, line in lore)
        assertTrue(lands.flatMap { it.hidden }.all { it.hint.isNotEmpty() })
    }

    @Test
    fun `each opens its own way, and an old save that has done it already finds it open`() {
        fun open(home: Household, trips: Map<String, Int> = emptyMap()) = openHidden(loneLands, PlayerState(household = home.saved(), explored = trips.asText())).map { it.id }.toSet()
        assertEquals(emptySet<String>(), open(Household()))
        assertEquals(setOf("beacon"), open(Household(wins = mapOf(SPIDERS to 1))))
        assertEquals(setOf("lost_garden"), open(Household(built = setOf("inn_hives"))))
        assertEquals(setOf("two_seats"), open(Household(), explored))
        assertEquals(setOf("waystone"), open(Household(learned = setOf(loneLands.leafGround!!.id) + loneLands.leafGround!!.soil.map { it.id })))
    }

    @Test
    fun `there's nothing to find west of Bree, and a save that has been to the stone still works`() {
        val west = bree.directions.first { it.id == "west" }
        assertFalse(hasMore(west, emptyMap()))
        val been = PlayerState(
            explored = bree.directions.associate { it.id to maxOf(it.finds.size, 1) }.asText(),
            household = Household(kept = listOf("greenway_stone"), hiddenVisits = mapOf("greenway_stone" to 1), learned = setOf("coin_shown")).saved()
        )
        assertTrue(EXPLORED_ALL in doneSoFar(been, bree))
        assertTrue(openHidden(bree, been).isEmpty())
    }

    @Test
    fun `someone on their way to the stone when it goes still comes home with the rest of the day`() {
        val day = dayOut(bree, listOf(Stop("greenway_stone"), Stop("chetwood", "boar")), Travels(), growable, 1, Random(1))
        assertEquals(bree.haul + bree.surprises, day.finds.sumOf { it.quantity })
    }

    @Test
    fun `three meals are traded for something, the fourth stays, and then it's over`() {
        var home = Household()
        val left = mutableListOf<Map<String, Int>>()
        assertTrue(stone.wantsMeal(home))
        assertEquals(stone.words, go(stone, home).also { home = it.home }.words)
        repeat(3) {
            assertTrue(stone.wantsMeal(home))
            val visit = go(stone, home)
            assertEquals("The bowl was empty. It had been washed.", visit.words.single())
            left += visit.addIns
            home = visit.home
        }
        assertEquals(3, left.distinct().size)
        assertTrue(left.all { it.values.single() == 2 && addIns.any { addIn -> addIn.id == it.keys.single() } })
        assertTrue(home.kept.isEmpty())
        assertFalse("there's nothing left to take", stone.wantsMeal(home))
        val last = go(stone, home)
        assertEquals("The meal is where you left it. There is frost on it.", last.words.single())
        assertEquals(listOf("waystone"), last.home.kept)
        val after = go(stone, last.home)
        assertTrue(after.addIns.isEmpty())
        assertEquals("kept once", listOf("waystone"), after.home.kept)
        assertEquals(left.fold(emptyMap<String, Int>()) { all, one -> all + one }, after.home.addIns)
    }

    @Test
    fun `the beacon is lit once, and only by someone who's been there`() {
        val beacon = place("beacon")
        assertNull(beacon.lit(loneLands, Household()))
        val been = go(beacon, Household()).home
        assertTrue(been.kept.isEmpty())
        val lit = beacon.lit(loneLands, been)!!
        assertTrue(BEACON_LIT in lit.done)
        assertEquals(listOf("beacon"), lit.kept)
        assertNull(beacon.lit(loneLands, lit))
    }

    @Test
    fun `the garden gives a clipping they don't have, honey if they have them all, and only once`() {
        val garden = place("lost_garden")
        val first = go(garden, Household())
        assertTrue(first.clipping in growable)
        assertEquals("One row was dug and never planted.", first.words.last())
        assertEquals(listOf("lost_garden"), first.home.kept)
        assertEquals("sage", go(garden, Household(), growable - "sage").clipping)
        val full = go(garden, Household(), growable)
        assertNull(full.clipping)
        assertEquals(garden.honey, full.honey)
        val again = go(garden, first.home)
        assertTrue(again.clipping == null && again.honey == 0)
    }

    @Test
    fun `the first time at the two seats is always beautiful, and after that it's luck`() {
        val seats = place("two_seats")
        val first = go(seats, Household())
        assertTrue(first.isBeautiful)
        assertEquals(listOf("Two seats are cut into the rock, looking west. Only one is worn.", "They sat in the worn one. It did not seem right to take the other."), first.words)
        assertTrue(first.home.kept.isEmpty())
        assertFalse(go(seats, first.home).isBeautiful)
        assertEquals(1, go(seats, first.home).words.size)
        assertEquals(2, go(seats, first.home, isStruck = true).words.size)
    }

    @Test
    fun `the first thing kept out here opens the shelf over the bar`() {
        val shelf = loneLands.builds.first { it.id == INN_SHELF }
        val before = Household(wins = mapOf(GOBLINS to 1))
        assertFalse(shelf.isOpen(before.done))
        assertTrue(shelf.isOpen(go(place("lost_garden"), before).home.done))
    }

    @Test
    fun `a day can stop at one, and it brings home nothing to cook with`() = runBlocking {
        assertTrue(loneLands.has("beacon"))
        val day = dayOut(loneLands, listOf(Stop("beacon")), Travels(), growable, 1, Random(3))
        assertTrue(day.finds.isEmpty())
        assertEquals(listOf("beacon"), hiddenVisited(loneLands, listOf(Stop("beacon"), Stop("beacon"))).map { it.id })
    }

    @Test
    fun `the map table hints at the next one they haven't been to`() {
        assertEquals(stone.hint, hiddenHint(loneLands, Household()))
        assertEquals(place("beacon").hint, hiddenHint(loneLands, Household(hiddenVisits = mapOf("waystone" to 1))))
        assertNull(hiddenHint(loneLands, Household(hiddenVisits = loneLands.hidden.associate { it.id to 1 })))
    }
}
