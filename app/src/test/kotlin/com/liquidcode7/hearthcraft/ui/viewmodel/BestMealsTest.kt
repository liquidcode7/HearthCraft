package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.usualBest
import com.liquidcode7.hearthcraft.engine.MemberInput
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What they can be fed, and what the cold does to them. */
class BestMealsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> load(name: String): List<T> =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val recipes: List<Recipe> = load("recipes")

    private fun stage(cold: Int) = Stage("s", "s", "attrition", FightType.DEFEAT, 60, 100, 0f, 0f, 10, 0f, cold = cold)
    private val rules: Cooking =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText())
    private val fine = Grade.FINE.ordinal

    @Test
    fun `nobody is served a poultice for supper`() {
        val pantry = listOf(PreparedFood("spiced_mutton_roast", fine, 1), PreparedFood("athelas_poultice", fine, 1))
        assertEquals(listOf("spiced_mutton_roast"), preparedMeals(pantry, recipes, emptyList()).map { it.recipeId })
        assertEquals("a meal knows where it's from", recipes.filter { it.recipeClass == "food" }.map { it.landId }, preparedMeals(recipes.map { PreparedFood(it.id, 2, 1) }, recipes, emptyList()).map { it.landId })
    }

    @Test
    fun `the best they could have is every dish the player knows, as good as their level makes it`() {
        val known = setOf("buttered_trout", "mushroom_supper")
        val meals = bestMeals(recipes, known, cookingXp = 100_000, rules, hasKitchen = false).associate { it.recipeId to it.grade }
        val usual = usualBest(rules, 100_000, hasKitchen = false).ordinal
        assertEquals(mapOf("buttered_trout" to usual, "mushroom_supper" to usual), meals)
        assertTrue(usual > usualBest(rules, 0, hasKitchen = false).ordinal)
    }

    @Test
    fun `the report knows who the cold got into`() {
        fun member(id: String, warmth: Float) = MemberInput(id, "warden", 1f, 1f, 1f, 1f, 0f, warmth = warmth)
        val party = listOf(member("borin", 0f), member("mira", 0.6f))
        assertEquals(listOf("borin"), slowedByCold(stage(cold = 25), party))
        assertTrue(slowedByCold(stage(cold = 0), party).isEmpty())
    }
}
