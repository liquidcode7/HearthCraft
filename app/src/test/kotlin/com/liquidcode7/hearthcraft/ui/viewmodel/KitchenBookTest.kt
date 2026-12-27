package com.liquidcode7.hearthcraft.ui.viewmodel

import org.junit.Assert.assertTrue
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PreparedFood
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
    fun `a dish shows what's cooked already, the best first`() {
        val cooked = listOf(PreparedFood("trout", 1, 4), PreparedFood("trout", 3, 2), PreparedFood("trout", 2, 0), PreparedFood("roast", 1, 9))
        val entry = kitchenBook(listOf(trout), setOf("trout"), emptyList(), emptyMap(), rules, cooked).single()
        assertEquals(listOf(3 to 2, 1 to 4), entry.inStock.toList())
    }

    @Test
    fun `each dish has its own practice`() {
        val entries = book(setOf("trout", "roast"), pots = mapOf("trout" to 4)).associate { it.dish.id to it.practice }
        assertEquals(mapOf("trout" to practiceFrom(rules, xp = 4), "roast" to 0), entries)
    }

    @Test
    fun `the open dish shows practice and care as one number`() {
        val entry = book(setOf("trout"), pots = mapOf("trout" to 4)).single()
        assertEquals(entry.practice, potState(entry, withCare = false, hasKitchen = false, rules).skill)
        assertEquals(entry.practice + rules.care, potState(entry, withCare = true, hasKitchen = false, rules).skill)
        assertFalse(potState(entry, withCare = true, hasKitchen = false, rules).hasEverything)
    }

    @Test
    fun `a new cook is told that careful batches won't stay this short`() {
        assertEquals(true, book(setOf("trout"), pots = mapOf("roast" to rules.firstXp - 1)).single().isNewCook)
        assertEquals(false, book(setOf("trout"), pots = mapOf("roast" to rules.firstXp)).single().isNewCook)
    }

    @Test
    fun `a dish is mastered once its bar is full`() {
        val entries = book(setOf("trout", "roast"), pots = mapOf("trout" to rules.xpToMaster, "roast" to rules.xpToMaster - 1)).associateBy { it.dish.id }
        assertTrue(entries.getValue("trout").isMastered)
        assertFalse(entries.getValue("roast").isMastered)
    }

    @Test
    fun `the open dish says how much XP the batch could give`() {
        val entry = book(setOf("trout"), pots = emptyMap()).single()
        assertEquals(rules.quickXp..rules.quickXp, potState(entry, withCare = false, hasKitchen = false, rules).xp)
        assertEquals(rules.carefulXp[1]..rules.carefulXp[2], potState(entry, withCare = true, hasKitchen = false, rules).xp)
    }
}
