package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.dishFor
import com.liquidcode7.hearthcraft.engine.MemberInput
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** One draught each, made in the kitchen and used up by the fight. */
class DraughtsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> load(name: String): List<T> =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val recipes: List<Recipe> = load("recipes")

    private fun stage(cold: Int) = Stage("s", "s", "attrition", FightType.DEFEAT, 60, 100, 0f, 0f, 10, 0f, cold = cold)
    private val fine = Grade.FINE.ordinal
    private val warmth = PreparedFoodDetail("warmth_draught", "Warmth Draught", 1, fine, coldKeptOut = 0.8f)

    @Test
    fun `food and draughts are kept apart, so nobody is served a draught for supper`() {
        val pantry = listOf(PreparedFood("goodmans_stew", fine, 1), PreparedFood("warmth_draught", fine, 2), PreparedFood("athelas_poultice", fine, 1))
        assertEquals(listOf("goodmans_stew"), preparedMeals(pantry, recipes).map { it.recipeId })
        assertEquals(listOf(warmth.copy(quantity = 2)), preparedDraughts(pantry, recipes))
        assertEquals("Keeps out 80% of the cold", warmth.effect)
    }

    @Test
    fun `heartflame pepper and honey make Warmth, and any other staple makes a plain brew`() {
        assertEquals("warmth_draught", dishFor(recipes, "heartflame_pepper", "honey").id)
        for (staple in listOf("flour", "onion", "butter")) assertEquals("plain_pepper_brew", dishFor(recipes, "heartflame_pepper", staple).id)
    }

    @Test
    fun `the pot can be led by the four mains or the pepper, and never by athelas`() {
        val leads = potLeads(load<Ingredient>("ingredients"), recipes).map { it.id }
        assertEquals(setOf("hog", "hedgerow_berry", "taters", "brookcress", "heartflame_pepper"), leads.toSet())
    }

    @Test
    fun `the best they could have is every real dish, as good as the cook can make it`() {
        val early = bestMeals(recipes, cookingLevel = 1)
        assertEquals(4, early.size)
        assertTrue(early.all { it.grade == Grade.FINE.ordinal })
        assertTrue(bestMeals(recipes, cookingLevel = 10).all { it.grade == Grade.PRISTINE.ordinal })
        assertEquals("warmth_draught", bestDraught(recipes, cookingLevel = 1)?.recipeId)
    }

    @Test
    fun `nothing is drunk where it isn't cold, or by someone staying home`() {
        val assigned = mapOf("borin" to warmth, "mira" to warmth, "cael" to null)
        assertEquals(emptyMap<String, PreparedFoodDetail>(), draughtsToTake(stage(cold = 0), assigned, setOf("borin", "mira", "cael")))
        assertEquals(mapOf("borin" to warmth), draughtsToTake(stage(cold = 25), assigned, setOf("borin", "cael")))
    }

    @Test
    fun `the report knows who the cold got into`() {
        fun member(id: String, warmth: Float) = MemberInput(id, "warden", 1f, 1f, 1f, 1f, 0f, warmth = warmth)
        val party = listOf(member("borin", 0f), member("mira", 0.6f))
        assertEquals(listOf("borin"), slowedByCold(stage(cold = 25), party))
        assertTrue(slowedByCold(stage(cold = 0), party).isEmpty())
    }
}
