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
        assertEquals(listOf("spiced_mutton_roast"), preparedMeals(pantry, recipes).map { it.recipeId })
    }

    @Test
    fun `the best they could have is every dish the player knows, each as good as its own practice makes it`() {
        val known = setOf("buttered_trout", "mushroom_supper")
        val meals = bestMeals(recipes, known, mapOf("buttered_trout" to rules.xpToMaster), rules, hasKitchen = false).associate { it.recipeId to it.grade }
        assertEquals(mapOf("buttered_trout" to usualBest(rules, rules.xpToMaster, hasKitchen = false).ordinal, "mushroom_supper" to usualBest(rules, 0, hasKitchen = false).ordinal), meals)
        assertTrue(meals.getValue("buttered_trout") > meals.getValue("mushroom_supper"))
    }

    @Test
    fun `the report knows who the cold got into`() {
        fun member(id: String, warmth: Float) = MemberInput(id, "warden", 1f, 1f, 1f, 1f, 0f, warmth = warmth)
        val party = listOf(member("borin", 0f), member("mira", 0.6f))
        assertEquals(listOf("borin"), slowedByCold(stage(cold = 25), party))
        assertTrue(slowedByCold(stage(cold = 0), party).isEmpty())
    }
}
