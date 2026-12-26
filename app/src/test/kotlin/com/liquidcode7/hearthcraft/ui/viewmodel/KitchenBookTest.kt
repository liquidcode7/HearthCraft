package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.practiceFrom
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KitchenBookTest {
    private val rules: Cooking = Json.decodeFromString(
        javaClass.classLoader!!.getResourceAsStream("data/cooking.json")!!.bufferedReader().readText()
    )
    private val trout = Recipe("trout", "Trout", boosts = listOf("agi"), ingredients = listOf(RecipeIngredient("fish", 1), RecipeIngredient("leek", 1)))
    private val roast = Recipe("roast", "Roast", boosts = listOf("vit"), ingredients = listOf(RecipeIngredient("mutton", 1)))
    private val poultice = Recipe("poultice", "Poultice", recipeClass = "hoh")

    private fun book(known: Set<String>, pantry: List<InventoryItem> = emptyList(), pots: Map<String, Int> = emptyMap()) =
        kitchenBook(listOf(trout, roast, poultice), known, pantry, pots, rules)

    @Test
    fun `the book holds the food the player knows, and nothing else`() {
        assertEquals(listOf("trout"), book(known = setOf("trout", "poultice")).map { it.dish.id })
    }

    @Test
    fun `the ingredient that runs out first decides how many pots there are`() {
        val entry = book(setOf("trout"), pantry = listOf(InventoryItem("fish", 5), InventoryItem("leek", 2))).single()
        assertEquals(2, entry.pots)
        assertEquals(0, book(setOf("trout"), pantry = listOf(InventoryItem("fish", 5))).single().pots)
    }

    @Test
    fun `each dish has its own practice`() {
        val entries = book(setOf("trout", "roast"), pots = mapOf("trout" to 4)).associate { it.dish.id to it.practice }
        assertEquals(mapOf("trout" to practiceFrom(rules, timesCooked = 4), "roast" to 0), entries)
    }

    @Test
    fun `the open dish shows practice and care as one number`() {
        val entry = book(setOf("trout"), pots = mapOf("trout" to 4)).single()
        assertEquals(entry.practice, potState(entry, withCare = false, hasKitchen = false, rules).skill)
        assertEquals(entry.practice + rules.care, potState(entry, withCare = true, hasKitchen = false, rules).skill)
        assertFalse(potState(entry, withCare = true, hasKitchen = false, rules).hasEverything)
    }
}
