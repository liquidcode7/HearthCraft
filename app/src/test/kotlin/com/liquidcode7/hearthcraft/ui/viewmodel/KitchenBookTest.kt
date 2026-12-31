package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.pairsOf
import com.liquidcode7.hearthcraft.data.model.Household
import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.LONE_LANDS
import com.liquidcode7.hearthcraft.data.model.landsFrom
import org.junit.Assert.assertTrue
import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.model.Cooking
import com.liquidcode7.hearthcraft.data.model.Grade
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

    private fun book(known: Set<String>, pantry: List<InventoryItem> = emptyList(), xp: Int = 0) =
        kitchenBook(listOf(trout, roast, poultice), known, pantry, xp, rules)

    @Test
    fun `the book holds the food the player knows, and nothing else`() {
        assertEquals(listOf("trout"), book(known = setOf("trout", "poultice")).map { it.dish.id })
    }

    @Test
    fun `each land has its own page of dishes, and a land they know nothing from has none`() {
        fun read(name: String) = javaClass.classLoader!!.getResourceAsStream("data/$name.json")!!.bufferedReader().readText()
        val lands = landsFrom(listOf(read("land"), read("lone_lands")))
        val hare = Recipe("hare", "Hare", landId = LONE_LANDS)
        fun pages(vararg known: String) = pagesOf(kitchenBook(listOf(hare, trout, roast), known.toSet(), emptyList(), 0, rules), lands)
            .map { page -> page.land.id to page.dishes.map { it.dish.id } }
        assertEquals(listOf(BREE_LAND to listOf("trout", "roast")), pages("trout", "roast"))
        assertEquals(listOf(BREE_LAND to listOf("trout"), LONE_LANDS to listOf("hare")), pages("trout", "hare"))
    }

    @Test
    fun `the ingredient that runs out first decides how many pots there are`() {
        val entry = book(setOf("trout"), pantry = listOf(InventoryItem("fish", 5), InventoryItem("leek", 2))).single()
        assertEquals(2, entry.pots)
        assertEquals(0, book(setOf("trout"), pantry = listOf(InventoryItem("fish", 5))).single().pots)
    }

    @Test
    fun `a dish shows what's cooked already, the best first`() {
        val cooked = listOf(PreparedFood("trout", 1, 4), PreparedFood("trout", 3, 2), PreparedFood("trout", 2, 0), PreparedFood("trout", 1, 3, "dark_honey"), PreparedFood("roast", 1, 9))
        val entry = kitchenBook(listOf(trout), setOf("trout"), emptyList(), 0, rules, cooked).single()
        assertEquals("whatever is in it", listOf(3 to 2, 1 to 7), entry.inStock.toList())
    }

    @Test
    fun `the cooking level counts for every dish the same`() {
        val entries = book(setOf("trout", "roast"), xp = rules.firstLevelXp)
        assertEquals(listOf(2 * rules.perLevel, 2 * rules.perLevel), entries.map { it.fromLevel })
    }

    @Test
    fun `the open dish shows the level and care as one number`() {
        val entry = book(setOf("trout"), xp = 500).single()
        assertEquals(entry.fromLevel, potState(entry, withCare = false, hasKitchen = false, rules).skill)
        assertEquals(entry.fromLevel + rules.care, potState(entry, withCare = true, hasKitchen = false, rules).skill)
        assertFalse(potState(entry, withCare = true, hasKitchen = false, rules).hasEverything)
    }

    @Test
    fun `the book knows when there's nothing more to learn`() {
        assertFalse(book(setOf("trout"), xp = 0).single().isTopLevel)
        assertTrue(book(setOf("trout"), xp = 100_000).single().isTopLevel)
    }

    @Test
    fun `the open dish says how much XP the batch could give`() {
        val entry = book(setOf("trout")).single()
        assertEquals(rules.quickXp..rules.quickXp, potState(entry, withCare = false, hasKitchen = false, rules).xp)
        assertEquals(rules.carefulXp[Grade.COMMON.ordinal]..rules.carefulXp[Grade.SUPERB.ordinal], potState(entry, withCare = true, hasKitchen = false, rules).xp)
    }

    @Test
    fun `another dish can share the pot once Rivendell's cook has shown them, in a proper kitchen`() {
        val all: List<Recipe> = Json { ignoreUnknownKeys = true }
            .decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/recipes.json")!!.bufferedReader().readText())
        val recipes = all + pairsOf(all)
        val known = setOf("boar_with_apples", "buttered_trout", "goose_and_crab_apples")
        val shown = Household(learned = setOf("two_dishes"))
        fun beside(id: String, home: Household = shown, hasKitchen: Boolean = true) = besideThis(id, recipes, known, home, hasKitchen).map { it.name }
        assertEquals(listOf("Boar with Trout"), beside("boar_with_apples"))
        assertEquals("the same choices once one is picked", listOf("Boar with Trout"), beside("boar_with_apples+buttered_trout"))
        assertEquals("the others from there aren't known", emptyList<String>(), beside("goose_and_crab_apples"))
        assertEquals(emptyList<String>(), beside("boar_with_apples", hasKitchen = false))
        assertEquals(emptyList<String>(), beside("boar_with_apples", home = Household()))
    }
}
