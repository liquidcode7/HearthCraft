package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Ingredient
import com.liquidcode7.hearthcraft.data.model.Recipe
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The kitchen's book, using the game's own dishes. */
class KitchenBookTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> load(name: String): List<T> =
        json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText())
    private val recipes: List<Recipe> = load("recipes")
    private val ingredients: List<Ingredient> = load("ingredients")

    private fun book(known: Set<String> = setOf("goodmans_stew"), found: Set<String> = emptySet(), pantry: List<InventoryItem> = emptyList()) =
        kitchenBook(recipes, ingredients, known, found, pantry)
    private fun entry(id: String, known: Set<String> = emptySet()) = book(known, setOf("heartflame_pepper")).first { it.dish.id == id }
    private fun stock(id: String, qty: Int) = InventoryItem(ingredientId = id, grade = Grade.CRUDE.ordinal, quantity = qty)

    @Test
    fun `a new cook sees one dish and three gaps, and no gap gives away its name`() {
        val (known, gaps) = book().partition { it.isKnown }
        assertEquals(listOf("Goodman's Stew"), known.map { it.title })
        assertEquals(listOf("A pork dish", "A berry dish", "A brookcress dish"), gaps.map { it.title })
        assertTrue(gaps.none { it.title == it.dish.name })
    }

    @Test
    fun `the pepper draught only shows once the pepper has been found`() {
        assertFalse(book().any { it.dish.id == "warmth_draught" })
        assertTrue(book(found = setOf("heartflame_pepper")).any { it.dish.id == "warmth_draught" })
    }

    @Test
    fun `a gap says which stat it raises, but not that a draught keeps out the cold`() {
        assertEquals("Raises Might", entry("ploughmans_plate").effect)
        assertNull(entry("warmth_draught").effect)
        assertEquals("Keeps out the cold", entry("warmth_draught", known = setOf("warmth_draught")).effect)
    }

    @Test
    fun `plain suppers and poultices never get a page`() {
        val everything = book(known = recipes.map { it.id }.toSet(), found = ingredients.map { it.id }.toSet())
        assertEquals(5, everything.size)
    }

    @Test
    fun `every way to cook says what the cook does, and a wrong one says what it made`() {
        assertTrue(ingredients.filter { it.kind == "staple" }.all { it.cooking.isNotBlank() })
        assertEquals("Plain Pork Supper", entry("ploughmans_plate").plainName)
        assertEquals("Plain Pepper Brew", entry("warmth_draught").plainName)
    }

    @Test
    fun `it counts how many pots the pantry has enough for`() {
        val pantry = listOf(stock("taters", 5), stock("hog", 3), stock("hedgerow_berry", 3), stock("brookcress", 3))
        assertEquals(2, book(pantry = pantry).first { it.isKnown }.pots)   // five taters make two pots, not three
        assertEquals(0, book(pantry = pantry.drop(1)).first { it.isKnown }.pots)
    }

    @Test
    fun `a known dish brings its own staple`() {
        val stew = entry("goodmans_stew", known = setOf("goodmans_stew"))
        assertEquals("onion", stapleInPot(stew, picked = null, tried = emptySet()))
    }

    @Test
    fun `a gap waits for the player to pick, and won't take a staple that already failed`() {
        val pork = entry("ploughmans_plate")
        assertNull(stapleInPot(pork, picked = null, tried = emptySet()))
        assertEquals("flour", stapleInPot(pork, picked = "flour", tried = setOf("taters+flour")))
        assertNull(stapleInPot(pork, picked = "flour", tried = setOf("hog+flour")))
    }
}
