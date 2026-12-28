package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.db.FieldNote
import com.liquidcode7.hearthcraft.data.db.GatheringSession
import com.liquidcode7.hearthcraft.data.model.DayOut
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Stop
import com.liquidcode7.hearthcraft.data.model.Travels
import com.liquidcode7.hearthcraft.data.model.clippingChance
import com.liquidcode7.hearthcraft.data.model.dayLengthMs
import com.liquidcode7.hearthcraft.data.model.stopMinutes
import com.liquidcode7.hearthcraft.data.model.tripsUntilQuicker
import com.liquidcode7.hearthcraft.data.model.dayOut
import com.liquidcode7.hearthcraft.data.model.hasMore
import com.liquidcode7.hearthcraft.data.model.PipeWeed
import com.liquidcode7.hearthcraft.data.model.addInsFound
import com.liquidcode7.hearthcraft.data.model.leavesFound
import com.liquidcode7.hearthcraft.data.model.homecoming
import com.liquidcode7.hearthcraft.data.model.knownPlaces
import com.liquidcode7.hearthcraft.data.model.linesLearned
import com.liquidcode7.hearthcraft.data.model.stopsOf
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Where things grow, and what the player learns by going. */
class LandTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()

    private val land: Land = json.decodeFromString(read("land"))
    private val ingredients: List<Ingredient> = json.decodeFromString(read("ingredients"))
    private val explorable = land.places.filter { it.opensWith.isEmpty() }
    private val everything = land.directions.associate { it.id to it.finds.size }
    private val chetwood = land.places.first { it.id == "chetwood" }
    private fun note(trips: Int) = FieldNote(chetwood.id, trips)

    @Test
    fun `exploring finds everything wild, in exactly one place each`() {
        val wild = ingredients.filter { it.gatheringMode == "forage" && it.region == land.name }.map { it.id } - "heartflame_pepper"
        assertEquals(wild.sorted(), explorable.flatMap { it.ingredientIds }.sorted())
    }

    @Test
    fun `places opened by a win or an errand only have things that grow elsewhere too`() {
        val opened = land.places - explorable.toSet()
        assertEquals(4, opened.size)
        // The pepper only makes draughts, so it stays out of the way until they can be made.
        assertEquals(setOf("heartflame_pepper"), opened.flatMap { it.ingredientIds }.toSet() - explorable.flatMap { it.ingredientIds }.toSet())
        for (place in opened) {
            assertFalse(place in knownPlaces(land, everything))
            assertTrue(place in knownPlaces(land, mapOf(place.id to 1)))
        }
    }

    @Test
    fun `pipe-weed is found by luck where it grows, and only once`() {
        val stops = List(500) { Stop("south_slope") }
        assertEquals(setOf("southlinch"), leavesFound(land, stops, emptySet(), 1, Random(1)))
        assertEquals(emptySet<String>(), leavesFound(land, stops, setOf("southlinch"), 1, Random(1)))
        assertEquals(emptySet<String>(), leavesFound(land, List(500) { Stop("north") }, emptySet(), 1, Random(1)))
        val days = (1..2000).count { leavesFound(land, stops.take(1), emptySet(), 1, Random(it)).isNotEmpty() }
        assertEquals(land.clippingChance / 100f, days / 2000f, 0.02f)
    }

    @Test
    fun `every leaf grows in exactly one place`() {
        val leaves = Json { ignoreUnknownKeys = true }.decodeFromString<PipeWeed>(javaClass.classLoader!!.getResourceAsStream("data/pipeweed.json")!!.bufferedReader().readText()).leaves
        assertEquals(leaves.map { it.id }.sorted(), land.places.map { it.leafId }.filter { it.isNotEmpty() }.sorted())
    }

    @Test
    fun `add-ins turn up now and then, only at places that have one, and one a stop at most`() {
        val stops = List(1000) { Stop("chetwood", "boar") } + List(1000) { Stop("old_camps") } + List(1000) { Stop("north") }
        val found = addInsFound(land, stops, Random(1))
        assertEquals(setOf("dark_honey"), found.toSet())
        assertEquals(land.addInChance * 10f, found.size.toFloat(), 50f)
    }

    @Test
    fun `each trip adds a line to the page until it has them all`() {
        assertEquals(0, linesLearned(chetwood, null).size)
        assertEquals(chetwood.lines.take(1), linesLearned(chetwood, note(1)))
        assertEquals(chetwood.lines, linesLearned(chetwood, note(50)))
    }

    private val growable = ingredients.filter { it.cultivatable }.map { it.id }.toSet()
    private fun go(vararg stops: Stop, before: Travels = Travels(), level: Int = 1, seed: Int = 1) =
        dayOut(land, stops.toList(), before, growable, level, Random(seed))
    private fun DayOut.count(id: String) = finds.find { it.ingredientId == id }?.quantity ?: 0
    private val DayOut.total get() = finds.sumOf { it.quantity }

    @Test
    fun `the player always gets what they went for, and a few surprises from the same place`() {
        repeat(50) { seed ->
            val day = go(Stop("chetwood", "boar"), seed = seed)
            assertTrue(day.count("boar") >= land.haul)
            assertEquals(land.haul + land.surprises, day.total)
            assertTrue(day.finds.all { it.ingredientId in chetwood.ingredientIds })
        }
    }

    @Test
    fun `a bit of everything is as much as any other stop, shared out evenly`() {
        for (place in land.places) repeat(20) { seed ->
            val day = go(Stop(place.id), seed = seed)
            assertEquals(land.haul + land.surprises, day.total)
            assertEquals(place.ingredientIds.toSet(), day.finds.map { it.ingredientId }.toSet())
            assertTrue(day.finds.maxOf { it.quantity } - day.finds.minOf { it.quantity } <= 1)
        }
    }

    @Test
    fun `two stops in one place come home as one pile each, and both count on its page`() {
        val day = go(Stop("chetwood", "boar"), Stop("chetwood", "boar"), before = Travels(mapOf("chetwood" to note(1))))
        assertEquals(day.finds.size, day.finds.distinctBy { it.ingredientId }.size)
        assertEquals(land.haul * 2, day.count("boar"))
        assertEquals(note(3), day.travels.pages["chetwood"])
    }

    private fun daysWithClipping(stop: Stop, level: Int, days: Int = 4000) =
        (1..days).count { go(stop, level = level, seed = it).travels.clippings.isNotEmpty() }

    @Test
    fun `a clipping is rare at first, and comes more often as the gathering level goes up`() {
        assertTrue(clippingChance(land, 1) <= 10)
        assertTrue((1..99).all { clippingChance(land, it) <= clippingChance(land, it + 1) })
        assertEquals(land.clippingMostChance, clippingChance(land, 100))
        for (stop in listOf(Stop("hedgerows", "sage"), Stop("north"))) {
            val (early, late) = listOf(1, 10).map { daysWithClipping(stop, it) }
            assertTrue("$early then $late", early > 0 && late > early * 2)
        }
    }

    @Test
    fun `nobody starts with anything to plant, and a clipping is only of something they carried home`() {
        val days = (1..500).map { go(Stop("hedgerows", "sage"), Stop("west"), level = 10, seed = it) }
        assertTrue(days.any { it.travels.clippings.isEmpty() })
        days.forEach { day -> assertTrue(day.travels.clippings.all { it in growable && day.count(it) > 0 }) }
    }

    @Test
    fun `going for a plant makes its clipping the likeliest`() {
        val found = (1..4000).flatMap { go(Stop("hedgerows", "sage"), level = 10, seed = it).travels.clippings }
        assertTrue(found.count { it == "sage" } > found.size / 2)
    }

    @Test
    fun `some things can only be gathered, never grown`() {
        for (id in listOf("boar", "trout", "mutton", "apples", "mushrooms")) assertFalse(id, id in growable)
        assertEquals(0, (1..500).count { go(Stop("chetwood", "boar"), level = 100, seed = it).travels.clippings.isNotEmpty() })
    }

    @Test
    fun `exploring finds the same things in the same order, whatever the luck`() {
        for (way in land.directions) {
            val trips = List(way.finds.size) { Stop(way.id) }.toTypedArray()
            val found = (1..30).map { go(*trips, seed = it).discovered }.distinct()
            assertEquals(listOf(way.finds.filter { it.isNotEmpty() }), found)
        }
    }

    @Test
    fun `being struck by beauty is rare, and just as likely wherever they go`() {
        val days = 10_000   // enough that luck is worth less than half a point
        fun seen(vararg stops: Stop) = 100f * (1..days).count { go(*stops, seed = it).sightId != null } / days
        for (stop in listOf(Stop("chetwood", "boar"), Stop("hedgerows", "sage"), Stop("north"), Stop("west"))) {
            assertEquals("$stop", land.sightChance.toFloat(), seen(stop), 0.6f)
        }
        assertTrue(seen(Stop("north"), Stop("chetwood", "boar"), Stop("chetwood", "boar")) in 13f..15.5f)      // three chances at 5%
    }

    @Test
    fun `being struck by beauty doesn't take the place of anything else, and comes home to be shown`() {
        val days = (1..500).map { go(Stop("chetwood", "boar"), seed = it) }
        val (seen, unseen) = days.partition { it.sightId != null }
        assertEquals(unseen.first().total, seen.first().total)
        assertEquals(listOf(seen.first().sightId), homecoming(land, ingredients, seen.first(), emptySet()).sightIds)
        assertTrue(homecoming(land, ingredients, unseen.first(), emptySet()).sightIds.isEmpty())
    }

    @Test
    fun `nobody comes home empty from exploring, even with nothing left to find`() {
        for (way in land.directions) {
            val allSeen = Travels(explored = mapOf(way.id to way.finds.size))
            assertFalse(hasMore(way, allSeen.explored))
            assertEquals(land.haul, go(Stop(way.id), before = allSeen).total)
        }
    }

    @Test
    fun `exploring every way finds every place`() {
        assertEquals(explorable, knownPlaces(land, everything))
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
        val stops = listOf(Stop("south"), Stop("hedgerows", "sage"))
        val home = (1..500).map { homecoming(land, ingredients, dayOut(land, stops, before, growable, 1, Random(it)), before.clippings) }
            .first { it.news.size > 1 }
        assertEquals(listOf("You found a new place: Streams near Staddle.", "You found a clipping: Sage."), home.news)
    }

    @Test
    fun `a day only takes as long as its stops`() {
        assertEquals(10 * 60_000L, dayLengthMs(listOf(Stop("chetwood", "boar", minutes = 10))))
        assertEquals(27 * 60_000L, dayLengthMs(listOf(Stop("chetwood", "boar", minutes = 7), Stop("north", minutes = 10), Stop("hedgerows", "sage", minutes = 10))))
    }

    @Test
    fun `the better a place is known the quicker the trip, down to a limit`() {
        val minutes = (0..200).map { stopMinutes(land, FieldNote("chetwood", trips = it)) }
        assertEquals(land.minutesPerStop, minutes.first())
        assertEquals(land.minutesPerStop, minutes[land.tripsPerMinuteSaved - 1])
        assertEquals(land.minutesPerStop - 1, minutes[land.tripsPerMinuteSaved])
        assertEquals(land.quickestStop, minutes.last())
        assertTrue(land.quickestStop < land.minutesPerStop)
    }

    @Test
    fun `somewhere new takes the full time, and so does exploring`() {
        assertEquals(land.minutesPerStop, stopMinutes(land, note = null))
    }

    @Test
    fun `the player is told how many trips until it gets quicker, until it can't`() {
        val each = land.tripsPerMinuteSaved
        assertEquals(each, tripsUntilQuicker(land, note = null))
        assertEquals(1, tripsUntilQuicker(land, FieldNote("chetwood", trips = each - 1)))
        assertEquals(each, tripsUntilQuicker(land, FieldNote("chetwood", trips = each)))
        assertNull(tripsUntilQuicker(land, FieldNote("chetwood", trips = each * (land.minutesPerStop - land.quickestStop))))
    }

    @Test
    fun `a day out that began before weather was taken out still comes home`() {
        val old = """[{"placeId":"chetwood","weather":"after_rain","goingFor":"boar"},{"placeId":"north","weather":"frost"}]"""
        val outing = GatheringSession(stopsJson = old, startedAtMs = 0L, durationMs = 1L, workRequestId = "")
        assertEquals(listOf(Stop("chetwood", "boar"), Stop("north")), stopsOf(outing))
    }
}
