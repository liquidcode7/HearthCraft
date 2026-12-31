package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.landsFrom
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.FOOD_CLASS
import com.liquidcode7.hearthcraft.data.model.Garden
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Land
import com.liquidcode7.hearthcraft.data.model.Place
import com.liquidcode7.hearthcraft.data.model.Recipe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the real food files hang together. */
class FoodDataTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String): String =
        javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
    private inline fun <reified T> load(name: String): List<T> = json.decodeFromString(read(name))

    private val ingredients: List<Ingredient> = load("ingredients")
    private val recipes: List<Recipe> = load("recipes")
    private val allMeals = recipes.filter { it.recipeClass == FOOD_CLASS }
    private val meals = allMeals.filter { it.landId == BREE_LAND }

    @Test
    fun `there's one meal for each stat, and the player knows them all from the start`() {
        assertEquals(listOf("mig", "agi", "vit", "wil"), meals.map { it.boosts.single() })
        assertTrue(meals.all { it.knownAtStart })
        assertTrue("a number for each quality, and better is always more", meals.all { it.points.size == Grade.entries.size && it.points == it.points.sorted().distinct() })
    }

    @Test
    fun `each land has its own meal for each stat, and a Fine one beats anything from the land before`() {
        val byLand = allMeals.groupBy { it.landId }.values.toList()
        assertEquals(3, byLand.size)
        for ((before, after) in byLand.zipWithNext()) {
            assertEquals(before.map { it.boosts }, after.map { it.boosts })
            assertTrue("they have to be learned", after.none { it.knownAtStart })
            for ((old, new) in before.zip(after)) {
                assertEquals(new.points.sorted().distinct(), new.points)
                assertTrue(new.name, new.points[Grade.FINE.ordinal] > old.points[Grade.PRISTINE.ordinal])
                assertTrue(new.name, new.points[Grade.COMMON.ordinal] < old.points[Grade.PRISTINE.ordinal])
            }
        }
    }

    @Test
    fun `no two meals share an ingredient`() {
        val used = allMeals.flatMap { meal -> meal.ingredients.map { it.id } }
        assertEquals(used.distinct(), used)
    }

    @Test
    fun `everything that goes in a meal can be gathered`() {
        val land: Land = Json.decodeFromString(read("land"))
        val found = land.places.flatMap { it.ingredientIds }
        for (meal in meals) assertTrue(meal.name, meal.ingredients.all { it.id in found })
    }

    @Test
    fun `a new cook has enough for a pot of every meal`() {
        val pantry = Json.parseToJsonElement(read("starter_inventory")).jsonObject.getValue("greycloaks").jsonArray
            .associate { it.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject.getValue("qty").jsonPrimitive.int }
        for (needed in meals.flatMap { it.ingredients }) assertTrue(needed.id, (pantry[needed.id] ?: 0) >= needed.qty)
    }

    @Test
    fun `fights only pay out ingredients that exist and have to be gathered`() {
        val gathered = ingredients.filter { it.kind != "staple" }.map { it.id }
        assertTrue(load<Encounter>("encounters").flatMap { it.finds + it.cuttings }.all { it in gathered })
    }

    @Test
    fun `what every win brings home exists, and one win is enough to brew with`() {
        val stills = landsFrom(listOf(read("land"), read("lone_lands"), read("trollshaws"), read("rivendell"))).flatMap { it.stills }.mapNotNull { it.makes }
        for ((id, quantity) in load<Encounter>("encounters").flatMap { it.spoils.entries }) {
            assertTrue(id, ingredients.any { it.id == id })
            assertTrue(id, quantity >= stills.firstNotNullOf { it.takes[id] })
        }
    }

    @Test
    fun `Bree-land has one of each type of fight, and then a barrow with one of each`() {
        val shown = load<Encounter>("encounters").filter { !it.parked && it.landId == BREE_LAND }.associate { it.id.removePrefix("greycloaks_") to it.stages.single() }
        assertEquals(
            mapOf(
                "neekerbreekers" to FightType.HOLD, "wolves" to FightType.FEND_OFF,
                "wolf_master" to FightType.DEFEAT,
                "barrow_mouth" to FightType.FEND_OFF, "barrow_room" to FightType.HOLD, "barrow_chamber" to FightType.DEFEAT
            ),
            shown.mapValues { it.value.objective }
        )
        assertTrue(shown.getValue("wolves").breaksAtPct in 1f..99f)
        assertTrue(shown.values.filter { it.objective == FightType.DEFEAT }.all { it.growthPctPerMin > 0f })
        assertEquals("only deep in the barrow, where a draught can answer it", setOf("barrow_room", "barrow_chamber"), shown.filterValues { it.cold > 0 }.keys)
        assertTrue("nobody can answer armor in Bree-land yet", shown.values.all { it.physMitPct == 0f })
    }
}
