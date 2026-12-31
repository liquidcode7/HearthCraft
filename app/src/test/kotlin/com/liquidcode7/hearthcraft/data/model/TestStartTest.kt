package com.liquidcode7.hearthcraft.data.model

import com.liquidcode7.hearthcraft.data.db.PlayerState
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestStartTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private val starts: List<TestStart> = json.decodeFromString(read("test_starts"))
    private val house: House = json.decodeFromString(read("house"))
    private val pipeWeed: PipeWeed = json.decodeFromString(read("pipeweed"))
    private val garden: Garden = json.decodeFromString(read("garden"))
    private val ale: Ale = json.decodeFromString(read("ale"))
    private val cooking: Cooking = json.decodeFromString(read("cooking"))
    private val people = chosenMembers(json.decodeFromString(read("band_members")), "greycloaks", "ranged")
    private val world = TestWorld(
        landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell"))), cooking, json.decodeFromString(read("encounters")), json.decodeFromString(read("relics")),
        json.decodeFromString(read("ingredients")), json.decodeFromString(read("errands")), json.decodeFromString(read("house")), visitsToTrust = 3, company = people
    )
    private val bree = world.lands.first()
    private fun begun(start: TestStart) = start.from(PlayerState(chosenBandId = "greycloaks"), world)

    @Test
    fun `every name in the starts is something in the game`() {
        for (start in starts) {
            assertEquals(start.id, emptySet<String>(), start.wins.toSet() - world.fights.filter { !it.parked }.map { it.id }.toSet())
            assertEquals(start.id, emptySet<String>(), start.built - world.lands.flatMap { it.builds }.map { it.id }.toSet() - house.builds.map { it.id }.toSet())
            assertEquals(start.id, emptySet<String>(), start.helped - world.errands.map { it.id }.toSet())
            assertEquals(start.id, emptySet<String>(), start.leaves - pipeWeed.leaves.map { it.id }.toSet())
            assertEquals(start.id, emptySet<String>(), start.yeasts.toSet() - ale.yeasts.map { it.id }.toSet())
            assertTrue(start.id, start.gardenBeds <= garden.bedPrices.size + 1 && start.leafBeds <= pipeWeed.bedPrices.size + 1)
        }
    }

    @Test
    fun `nothing is built that couldn't have been`() {
        for (start in starts) {
            val done = doneSoFar(begun(start), bree)
            for (build in house.builds.filter { it.id in start.built }) assertTrue("${start.id}: ${build.id}", build.isOpen(done))
        }
    }

    @Test
    fun `everything in the lands behind them has been found`() {
        for (start in starts.filter { it.landId != BREE_LAND }) {
            val state = begun(start)
            val found = state.discoveredIngredientIds.split(",").toSet()
            for (land in world.lands.takeWhile { it.id != start.landId }) {
                val shown = land.directions.flatMap { it.finds }.toSet()
                val missing = land.places.filter { it.id in shown }.flatMap { it.ingredientIds }.toSet() - found
                assertEquals("${start.id}: ${land.id}", emptySet<String>(), missing)
            }
        }
    }

    @Test
    fun `they know the dishes of every land behind them`() {
        val recipes: List<Recipe> = json.decodeFromString(read("recipes"))
        val lastStart = starts.last()
        val known = lastStart.dishesLearned(begun(lastStart), world)
        val learned = recipes.filter { it.recipeClass == FOOD_CLASS && !it.knownAtStart }
        assertEquals(emptySet<String>(), learned.filter { it.landId != lastStart.landId }.map { it.id }.toSet() - known)
        assertEquals("nothing from further on", emptySet<String>(), starts.first().dishesLearned(begun(starts.first()), world))
    }

    @Test
    fun `the map table says nothing of a hidden place that has nothing left to tell`() {
        val shaws = world.lands.first { it.id == TROLLSHAWS }
        assertEquals(null, hiddenHint(shaws, begun(starts.last()).home))
        assertTrue(hiddenHint(shaws, begun(starts.first { it.landId == shaws.id }).home) != null)
    }

    @Test
    fun `they can cook as well as the start says`() {
        for (start in starts) assertEquals(start.cookingLevel, cookingLevel(cooking, begun(start).cookingXp).level)
    }

    @Test
    fun `with Bree-land finished, there's nothing left to find or build and the road is open`() {
        val state = begun(starts.first { it.id == "bree_done" })
        assertEquals(house.builds.map { it.id }.toSet(), state.home.built)
        assertTrue(PACKS in state.home.built)
        assertEquals(bree.places.map { it.id }.toSet(), knownPlaces(bree, countsFrom(state.explored)).map { it.id }.toSet())
        assertEquals("everyone has theirs", 4, world.company.mapNotNull { relicCarriedBy(it, world.relics, state.relics) }.size)
        assertEquals(emptyList<String>(), state.home.asked)
        assertEquals(AleStep.SELLS_ALE, state.aleStep)
        assertEquals("all three are filling up", setOf("orchard", "mushroom_cellar", "beehives"), state.home.readyAt.keys)
        assertEquals(BREE_LAND, state.home.landId)
    }

    @Test
    fun `levels start rolling once, and only the ones after today's`() {
        val old = Household()
        assertNull(old.growth)
        val rolling = old.startRolling(mapOf("aldric" to 10, "cael" to 1)) { 5L }
        assertEquals(Growth(5, mapOf("aldric" to 10)), rolling.growth)
        assertEquals("it can't be rolled again", rolling, rolling.startRolling(mapOf("aldric" to 12)) { 6L })
        assertEquals("it's still there after the save is opened again", rolling, PlayerState(household = rolling.saved()).home)
        assertFalse(rolling == old)
    }
}
