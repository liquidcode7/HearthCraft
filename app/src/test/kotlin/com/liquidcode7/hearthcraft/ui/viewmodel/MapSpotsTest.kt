package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.ui.screen.Place
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the player can tap on the map, and how the game points them to what they're missing. */
class MapSpotsTest {
    private val land: Land = Json { ignoreUnknownKeys = true }
        .decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/land.json")!!.bufferedReader().readText())
    private val everything = land.directions.associate { it.id to it.finds.size }

    private fun spots(explored: Map<String, Int> = emptyMap(), pages: Map<String, FieldNote> = emptyMap(), wanted: String? = null) =
        mapSpots(land, explored, pages, wanted) { it }
    private fun List<MapSpot>.wanted() = filter { it.isWanted }.map { it.id }.toSet()

    @Test
    fun `a new player sees the two places they know, mist every way, and the Barrow-downs`() {
        val spots = spots()
        assertEquals(land.startingPlaces.toSet(), spots.filterIsInstance<KnownSpot>().map { it.id }.toSet())
        assertEquals(land.directions.map { it.id }, spots.filterIsInstance<MistySpot>().map { it.id })
        assertEquals(listOf("barrow_downs"), spots.filterIsInstance<ClosedSpot>().map { it.id })
    }

    @Test
    fun `the mist says how many more trips it takes, and is gone once they've been`() {
        fun north(trips: Int) = spots(mapOf("north" to trips)).filterIsInstance<MistySpot>().find { it.id == "north" }
        assertEquals(2, north(0)?.tripsLeft)
        assertEquals(1, north(1)?.tripsLeft)
        assertNull(north(2))
    }

    @Test
    fun `once everything is found there's no mist left`() {
        val spots = spots(everything)
        assertTrue(spots.none { it is MistySpot })
        assertEquals(land.places.size, spots.filterIsInstance<KnownSpot>().size)
        assertEquals(land.sights.size, spots.filterIsInstance<SightSpot>().size)
    }

    @Test
    fun `everything is on the map, and no two things to tap sit on top of each other`() {
        for (spots in listOf(spots(), spots(everything))) {
            assertTrue(spots.all { it.x in 0.05f..0.95f && it.y in 0.05f..0.95f })
            for (a in spots) for (b in spots) if (a.id < b.id) {
                assertTrue("${a.id} and ${b.id}", maxOf(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y)) > 0.1f)
            }
        }
    }

    @Test
    fun `looking for something points at its place, or at all the mist while it's still out there`() {
        assertEquals(setOf("chetwood"), spots(wanted = "boar").wanted())
        assertEquals(land.directions.map { it.id }.toSet(), spots(wanted = "trout").wanted())
        assertEquals(setOf("streams"), spots(mapOf("south" to 1), wanted = "trout").wanted())
        assertTrue(spots().wanted().isEmpty())
    }

    @Test
    fun `staying longer brings home more, and the best weather only counts once it's known`() {
        fun haul(trips: Int, weathers: List<String>): HaulDetail {
            val pages = if (trips == 0) emptyMap() else mapOf("chetwood" to FieldNote("chetwood", trips))
            return haulFor(land, spots(pages = pages).filterIsInstance<KnownSpot>().first { it.id == "chetwood" }, weathers)
        }
        val best = land.places.first { it.id == "chetwood" }.bestWeather
        assertEquals(HaulDetail(land.haul, land.surprises), haul(0, listOf(best)))
        assertEquals(HaulDetail(land.haul * 3, land.surprises * 3 + land.bestWeatherSurprises), haul(2, listOf(best, "other", "other")))
    }

    @Test
    fun `every length of stay has a name`() = assertEquals(land.partsOfDay.size, land.stays.size)

    @Test
    fun `a missing ingredient says where to go for it`() {
        assertEquals(Source("The Chetwood", "Gather", Place.MAP), sourceOf("boar", land, emptyMap()))
        assertEquals("Explore", sourceOf("trout", land, emptyMap()).button)
        assertEquals("Gather", sourceOf("trout", land, everything).button)
        assertEquals(Place.GARDEN, sourceOf("taters", land, emptyMap()).place)
    }
}
