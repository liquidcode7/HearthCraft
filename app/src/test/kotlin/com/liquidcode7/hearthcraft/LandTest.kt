package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.Find
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.afterTrip
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.isComplete
import com.liquidcode7.hearthcraft.data.model.linesLearned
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
    fun `one trip brings home enough for more than one pot`() {
        assertTrue(land.haul >= 2)
    }

    @Test
    fun `a page is finished after three finds in the best weather, however many trips that took`() {
        val rainyTrips = (1..5).fold<Int, FieldNote?>(null) { page, _ -> afterTrip(chetwood, page, badWeather) }!!
        assertFalse(rainyTrips.isComplete)
        val finished = (1..3).fold(rainyTrips) { page, _ -> afterTrip(chetwood, page, chetwood.bestWeather) }
        assertTrue(finished.isComplete)
        assertEquals(8, finished.trips)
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

    @Test
    fun `a stop brings home some of everything that grows there`() {
        val day = dayOut(land, listOf(Stop("chetwood", "after_rain"), Stop("old_camps", "frost")), emptyMap())
        assertEquals(listOf("boar", "mushrooms", "athelas", "thyme").map { Find(it, land.haul) }, day.finds)
        assertEquals(setOf("chetwood", "old_camps"), day.pages.keys)
    }

    @Test
    fun `the weather never changes what comes home`() {
        val days = land.weathers.map { dayOut(land, listOf(Stop("chetwood", it.id)), emptyMap()).finds }
        assertEquals(1, days.distinct().size)
    }

    @Test
    fun `two stops in one place come home as one pile, and both count on its page`() {
        val day = dayOut(land, listOf(Stop("chetwood", "frost"), Stop("chetwood", "after_rain")), mapOf("chetwood" to note(1)))
        assertEquals(listOf(Find("boar", land.haul * 2), Find("mushrooms", land.haul * 2)), day.finds)
        assertEquals(note(3, bestFinds = 1), day.pages["chetwood"])
    }

    @Test
    fun `a day only takes as long as its stops`() {
        assertEquals(land.minutesPerStop * 60_000L, dayLengthMs(land, stops = 1))
        assertEquals(land.minutesPerStop * 3 * 60_000L, dayLengthMs(land, stops = 3))
    }
}
