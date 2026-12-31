package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.landsFrom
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

    // The west has nothing left to find, so it has no mist.
    private val unexplored = land.directions.filter { it.finds.isNotEmpty() }.map { it.id }

    @Test
    fun `a new player sees the two places they know, and mist every way`() {
        val spots = spots()
        assertEquals(land.startingPlaces.toSet(), spots.filterIsInstance<KnownSpot>().map { it.id }.toSet())
        assertEquals(unexplored, spots.filterIsInstance<MistySpot>().map { it.id })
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
        assertEquals(land.places.count { it.opensWith.isEmpty() }, spots.filterIsInstance<KnownSpot>().size)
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
    fun `everything in the Lone-lands is on its map too, clear of everything else`() {
        fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
        val loneLands = landsFrom(listOf(read("land"), read("lone_lands"))).last()
        val found = loneLands.directions.associate { it.id to it.finds.size } + loneLands.places.associate { it.id to 1 }
        for (explored in listOf(emptyMap(), found)) {
            val spots = mapSpots(loneLands, explored, emptyMap(), wanted = null) { it }
            assertTrue(spots.all { it.x in 0.05f..0.95f && it.y in 0.05f..0.95f })
            for (a in spots) for (b in spots) if (a.id < b.id) assertTrue("${a.id} and ${b.id}", maxOf(kotlin.math.abs(a.x - b.x), kotlin.math.abs(a.y - b.y)) > 0.1f)
        }
    }

    @Test
    fun `every hidden place can be tapped, clear of the inn and everything that grows`() {
        fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
        for (land in landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell")))) {
            val marks = land.hidden.map { Triple(it.id, it.x, it.y) } + land.places.map { Triple(it.id, it.x, it.y) } + land.closed.map { Triple(it.id, it.x, it.y) }
            for (hidden in land.hidden) {
                assertTrue(hidden.id, hidden.x in 0.05f..0.95f && hidden.y in 0.05f..0.95f)
                for ((id, x, y) in marks) if (id != hidden.id) assertTrue("${hidden.id} and $id", maxOf(kotlin.math.abs(hidden.x - x), kotlin.math.abs(hidden.y - y)) > 0.1f)
            }
        }
    }

    @Test
    fun `an ingredient from another land says which one, with no button to a map it isn't on`() {
        fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
        val lands = landsFrom(listOf(read("land"), read("lone_lands")))
        assertEquals(Source("Only in Bree-land.", ""), sourceOf("boar", lands.last(), emptyMap(), lands))
        assertEquals(Source("Only in the Lone-lands.", ""), sourceOf("venison", lands.first(), emptyMap(), lands))
        assertEquals("Gather", sourceOf("hare", lands.last(), emptyMap(), lands).button)
    }

    @Test
    fun `looking for something points at its place, or at all the mist while it's still out there`() {
        assertEquals(setOf("chetwood"), spots(wanted = "boar").wanted())
        assertEquals(unexplored.toSet(), spots(wanted = "trout").wanted())
        assertEquals(setOf("streams"), spots(mapOf("south" to 1), wanted = "trout").wanted())
        assertTrue(spots().wanted().isEmpty())
    }

    @Test
    fun `staying longer brings home more`() {
        assertEquals(HaulDetail(land.haul, land.surprises), haulFor(land, parts = 1))
        assertEquals(HaulDetail(land.haul * 3, land.surprises * 3), haulFor(land, parts = 3))
    }

    @Test
    fun `a missing ingredient says where to go for it`() {
        assertEquals(Source("The Chetwood", "Gather"), sourceOf("boar", land, emptyMap()))
        assertEquals("Explore", sourceOf("trout", land, emptyMap()).button)
        assertEquals("Gather", sourceOf("trout", land, everything).button)
    }
}
