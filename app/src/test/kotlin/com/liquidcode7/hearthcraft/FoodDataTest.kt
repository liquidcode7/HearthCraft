package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.POT_KINDS
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.STAPLE_KIND
import com.liquidcode7.hearthcraft.data.model.dishFor
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Checks the real food files hang together. */
class FoodDataTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> load(name: String): List<T> =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())

    private val ingredients: List<Ingredient> = load("ingredients")
    private val recipes: List<Recipe> = load("recipes")
    private val leads = ingredients.filter { it.kind in POT_KINDS }.map { it.id }
    private val staples = ingredients.filter { it.kind == STAPLE_KIND }.map { it.id }

    @Test
    fun `the zone has one ingredient of each pot kind and four staples`() {
        assertEquals(POT_KINDS, ingredients.filter { it.kind in POT_KINDS }.map { it.kind })
        assertEquals(4, staples.size)
    }

    @Test
    fun `16 pairings make four real dishes, one for each stat, and the rest are plain suppers`() {
        val dishes = leads.flatMap { lead -> staples.map { dishFor(recipes, lead, it) } }
        assertEquals(16, dishes.size)
        assertEquals(setOf("mig", "agi", "vit", "wil"), dishes.filterNot { it.plain }.flatMap { it.boosts }.toSet())
        assertEquals(12, dishes.count { it.plain })
    }

    @Test
    fun `a plain supper gives the same stat as the real dish with that lead`() {
        for (lead in leads) {
            assertEquals(1, recipes.filter { it.lead == lead }.map { it.boosts to it.statCap }.distinct().size)
        }
    }

    @Test
    fun `every meal raises one stat, up to a cap`() {
        val food = recipes.filter { it.recipeClass == "food" }
        assertTrue(food.all { it.boosts.size == 1 && it.statCap > 0f })
    }

    @Test
    fun `every real dish has a hint, and only Goodman's Stew is known from the start`() {
        val real = recipes.filter { it.lead != null && !it.plain }
        assertTrue(real.all { it.hint.isNotBlank() })
        assertEquals(listOf("goodmans_stew"), recipes.filter { it.knownAtStart }.map { it.id })
    }

    @Test
    fun `fights only pay out ingredients that exist and have to be gathered`() {
        val gathered = ingredients.filter { it.kind != STAPLE_KIND }.map { it.id }
        assertTrue(load<Encounter>("encounters").flatMap { it.finds + it.cuttings }.all { it in gathered })
    }

    @Test
    fun `Bree-land has one hold, one to fend off, and two to defeat`() {
        val shown = load<Encounter>("encounters").filter { !it.parked }.associate { it.id.removePrefix("greycloaks_") to it.stages.single() }
        assertEquals(
            mapOf(
                "neekerbreekers" to FightType.HOLD, "wolves" to FightType.FEND_OFF,
                "wolf_master" to FightType.DEFEAT, "barrow_wight" to FightType.DEFEAT
            ),
            shown.mapValues { it.value.objective }
        )
        assertTrue(shown.getValue("wolves").breaksAtPct in 1f..99f)
        assertTrue(shown.values.filter { it.objective == FightType.DEFEAT }.all { it.growthPctPerMin > 0f })
        assertEquals("only the barrow is cold", listOf("barrow_wight"), shown.filterValues { it.cold > 0 }.keys.toList())
        assertTrue("nobody can answer armor in Bree-land yet", shown.values.all { it.physMitPct == 0f })
    }
}
