package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.Find
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.afterTrip
import com.liquidcode7.hearthcraft.data.model.betterChance
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.forecast
import com.liquidcode7.hearthcraft.data.model.isBestWeatherKnown
import com.liquidcode7.hearthcraft.data.model.isComplete
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.qualityFound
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
    private fun note(trips: Int, bestFinds: Int = 0) = FieldNote(chetwood.ingredientId, trips, bestFinds)

    @Test
    fun `everything wild has exactly one place to find it`() {
        val wild = ingredients.filter { it.gatheringMode == "forage" }.map { it.id }
        assertEquals(wild.toSet(), land.places.map { it.ingredientId }.toSet())
        assertEquals(wild.size, land.places.size)
    }

    @Test
    fun `some place is at its best in every kind of weather`() {
        assertEquals(land.weathers.map { it.id }.toSet(), land.places.map { it.bestWeather }.toSet())
    }

    @Test
    fun `one trip brings home enough to lead a pot`() {
        assertTrue(land.haul >= 2)
    }

    @Test
    fun `knowing the place and catching its weather each make the find one step better`() {
        assertEquals(Grade.COMMON, qualityFound(chetwood, null, badWeather))
        assertEquals(Grade.FINE, qualityFound(chetwood, null, chetwood.bestWeather))
        assertEquals(Grade.FINE, qualityFound(chetwood, note(1), badWeather))
        assertEquals(Grade.SUPERB, qualityFound(chetwood, note(1), chetwood.bestWeather))
    }

    @Test
    fun `only a finished page and the right weather find Pristine`() {
        assertEquals(Grade.SUPERB, qualityFound(chetwood, note(3, bestFinds = 3), badWeather))
        assertEquals(Grade.PRISTINE, qualityFound(chetwood, note(3, bestFinds = 3), chetwood.bestWeather))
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
    fun `every stop in a day brings home its own find`() {
        val day = dayOut(land, listOf(Stop("chetwood", "after_rain"), Stop("old_camps", "frost")), emptyMap())
        assertEquals(
            listOf(Find("hog", Grade.FINE, land.haul), Find("athelas", Grade.FINE, land.haul)),
            day.finds
        )
        assertEquals(setOf("hog", "athelas"), day.pages.keys)
    }

    @Test
    fun `what the morning teaches helps in the evening`() {
        val day = dayOut(land, listOf(Stop("chetwood", "frost"), Stop("chetwood", "after_rain")), emptyMap())
        assertEquals(listOf(Grade.COMMON, Grade.SUPERB), day.finds.map { it.grade })
        assertEquals(FieldNote("hog", trips = 2, bestFinds = 1), day.pages["hog"])
    }

    @Test
    fun `two stops that find the same thing come home as one pile`() {
        val known = mapOf("hog" to note(1))
        val day = dayOut(land, listOf(Stop("chetwood", "frost"), Stop("chetwood", "dry_spell")), known)
        assertEquals(listOf(Find("hog", Grade.FINE, land.haul * 2)), day.finds)
    }

    @Test
    fun `a day only takes as long as its stops`() {
        assertEquals(land.minutesPerStop * 60_000L, dayLengthMs(land, stops = 1))
        assertEquals(land.minutesPerStop * 3 * 60_000L, dayLengthMs(land, stops = 3))
    }

    @Test
    fun `a gathering level can only make a find better, one step at a time`() {
        val stops = listOf(Stop("chetwood", "frost"))
        assertEquals(Grade.COMMON, dayOut(land, stops, emptyMap(), betterChance = 0f).finds.single().grade)
        assertEquals(Grade.FINE, dayOut(land, stops, emptyMap(), betterChance = 1f).finds.single().grade)
    }

    @Test
    fun `nothing is ever better than Pristine`() {
        val best = listOf(Stop("chetwood", chetwood.bestWeather))
        val find = dayOut(land, best, mapOf("hog" to note(3, bestFinds = 3)), betterChance = 1f).finds.single()
        assertEquals(Grade.PRISTINE, find.grade)
    }

    @Test
    fun `a new gatherer gets no extra chance, and each level adds the same`() {
        assertEquals(0f, betterChance(land, gatheringLevel = 1), 0.0001f)
        assertEquals(land.betterChancePerLevel * 9, betterChance(land, gatheringLevel = 10), 0.0001f)
    }
}
