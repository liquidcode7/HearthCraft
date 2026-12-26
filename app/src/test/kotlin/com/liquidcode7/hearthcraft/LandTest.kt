package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.DayOut
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.clippingChance
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.model.hasMore
import com.liquidcode7.hearthcraft.data.model.homecoming
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.sightsSeen
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Where things grow, what weather they like, and what the player learns by going. */
class LandTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val land: Land = json.decodeFromString(read("land"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val chetwood = land.places.first { it.id == "chetwood" }
    private val badWeather = land.weathers.first { it.id != chetwood.bestWeather }.id
    private fun note(trips: Int, bestFinds: Int = 0) = FieldNote(chetwood.id, trips, bestFinds)

    @Test
    fun `everything wild has exactly one place to find it`() {
        val wild = ingredients.filter { it.gatheringMode == "forage" }.map { it.id }
        assertEquals(wild.sorted(), land.places.flatMap { it.ingredientIds }.sorted())
    }

    @Test
    fun `some place is at its best in every kind of weather`() {
        assertEquals(land.weathers.map { it.id }.toSet(), land.places.map { it.bestWeather }.toSet())
    }

    @Test
    fun `each trip adds a line to the page until it has them all`() {
        assertEquals(0, linesLearned(chetwood, null).size)
        assertEquals(chetwood.lines.take(1), linesLearned(chetwood, note(1)))
        assertEquals(chetwood.lines, linesLearned(chetwood, note(50)))
    }

    @Test
    fun `the player learns the best weather on the second trip, or sooner by catching it`() {
        assertFalse(isBestWeatherKnown(null))
        assertFalse(isBestWeatherKnown(note(1)))
        assertTrue(isBestWeatherKnown(note(2)))
        assertTrue(isBestWeatherKnown(note(1, bestFinds = 1)))
    }

    @Test
    fun `a day's forecast has weather for each part of it, never the same twice running`() {
        val days = (1..40).map { forecast(land, Random(it)) }
        assertTrue(days.all { it.size == land.partsOfDay.size })
        days.flatMap { it.zipWithNext() }.forEach { (now, next) -> assertNotEquals(now, next) }
        assertEquals(land.weathers.map { it.id }.toSet(), days.flatten().toSet())
    }

    private val growable = ingredients.filter { it.cultivatable }.map { it.id }.toSet()
    private fun go(vararg stops: Stop, before: Travels = Travels(), level: Int = 1, seed: Int = 1) =
        dayOut(land, stops.toList(), before, growable, level, Random(seed))
    private fun DayOut.count(id: String) = finds.find { it.ingredientId == id }?.quantity ?: 0
    private val DayOut.total get() = finds.sumOf { it.quantity }

    @Test
    fun `the player always gets what they went for, and a few surprises from the same place`() {
        repeat(50) { seed ->
            val day = go(Stop("chetwood", badWeather, "boar"), seed = seed)
            assertTrue(day.count("boar") >= land.haul)
            assertEquals(land.haul + land.surprises, day.total)
            assertTrue(day.finds.all { it.ingredientId in chetwood.ingredientIds })
        }
    }

    @Test
    fun `the best weather gives an extra surprise, and never changes what they went for`() {
        val good = go(Stop("chetwood", chetwood.bestWeather, "boar"))
        val bad = go(Stop("chetwood", badWeather, "boar"))
        assertEquals(land.bestWeatherSurprises, good.total - bad.total)
        assertEquals(bad.count("boar"), good.count("boar"))
    }

    @Test
    fun `two stops in one place come home as one pile each, and both count on its page`() {
        val day = go(Stop("chetwood", badWeather, "boar"), Stop("chetwood", chetwood.bestWeather, "boar"), before = Travels(mapOf("chetwood" to note(1))))
        assertEquals(day.finds.size, day.finds.distinctBy { it.ingredientId }.size)
        assertEquals(land.haul * 2, day.count("boar"))
        assertEquals(note(3, bestFinds = 1), day.travels.pages["chetwood"])
    }

    private fun daysWithClipping(stop: Stop, level: Int, days: Int = 4000) =
        (1..days).count { go(stop, level = level, seed = it).travels.clippings.isNotEmpty() }

    @Test
    fun `a clipping is rare at first, and comes more often as the gathering level goes up`() {
        assertTrue(clippingChance(land, 1) <= 10)
        assertTrue((1..99).all { clippingChance(land, it) <= clippingChance(land, it + 1) })
        assertEquals(land.clippingMostChance, clippingChance(land, 100))
        for (stop in listOf(Stop("hedgerows", badWeather, "sage"), Stop("north", badWeather))) {
            val (early, late) = listOf(1, 10).map { daysWithClipping(stop, it) }
            assertTrue("$early then $late", early > 0 && late > early * 2)
        }
    }

    @Test
    fun `nobody starts with anything to plant, and a clipping is only of something they carried home`() {
        val days = (1..500).map { go(Stop("hedgerows", badWeather, "sage"), Stop("west", badWeather), level = 10, seed = it) }
        assertTrue(days.any { it.travels.clippings.isEmpty() })
        days.forEach { day -> assertTrue(day.travels.clippings.all { it in growable && day.count(it) > 0 }) }
    }

    @Test
    fun `going for a plant makes its clipping the likeliest`() {
        val found = (1..4000).flatMap { go(Stop("hedgerows", badWeather, "sage"), level = 10, seed = it).travels.clippings }
        assertTrue(found.count { it == "sage" } > found.size / 2)
    }

    @Test
    fun `some things can only be gathered, never grown`() {
        for (id in listOf("boar", "trout", "mutton", "apples", "mushrooms")) assertFalse(id, id in growable)
        assertEquals(0, (1..500).count { go(Stop("chetwood", badWeather, "boar"), level = 100, seed = it).travels.clippings.isNotEmpty() })
    }

    @Test
    fun `exploring finds the same things in the same order, whatever the luck`() {
        for (way in land.directions) {
            val trips = List(way.finds.size) { Stop(way.id, badWeather) }.toTypedArray()
            val found = (1..30).map { go(*trips, seed = it).discovered }.distinct()
            assertEquals(listOf(way.finds.filter { it.isNotEmpty() }), found)
        }
    }

    @Test
    fun `nobody comes home empty from exploring, even with nothing left to find`() {
        for (way in land.directions) {
            val allSeen = Travels(explored = mapOf(way.id to way.finds.size))
            assertFalse(hasMore(way, allSeen.explored))
            assertEquals(land.haul, go(Stop(way.id, badWeather), before = allSeen).total)
        }
    }

    @Test
    fun `exploring every way finds every place and every sight`() {
        val everything = land.directions.associate { it.id to it.finds.size }
        assertEquals(land.places, knownPlaces(land, everything))
        assertEquals(land.sights, sightsSeen(land, everything))
        assertEquals(land.startingPlaces.toSet(), knownPlaces(land, emptyMap()).map { it.id }.toSet())
    }

    @Test
    fun `what turns up along the way is real`() {
        val wild = land.places.flatMap { it.ingredientIds }
        assertTrue(land.directions.flatMap { it.brings }.all { it in wild })
    }

    @Test
    fun `coming home says what was found and which clippings are new`() {
        val before = Travels(clippings = growable - "sage")
        val stops = listOf(Stop("south", badWeather), Stop("hedgerows", badWeather, "sage"))
        val home = (1..500).map { homecoming(land, ingredients, dayOut(land, stops, before, growable, 1, Random(it)), before.clippings) }
            .first { it.news.size > 1 }
        assertEquals(listOf("You found a new place: Streams near Staddle.", "You found a clipping: Sage."), home.news)
    }

    @Test
    fun `a day only takes as long as its stops`() {
        assertEquals(land.minutesPerStop * 60_000L, dayLengthMs(land, stops = 1))
        assertEquals(land.minutesPerStop * 3 * 60_000L, dayLengthMs(land, stops = 3))
    }
}
