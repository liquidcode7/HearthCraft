package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.AddInEffect
import com.liquidcode7.hearthcraft.data.model.Ingredient
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PantryShelvesTest {
    private val boar = IngredientStock("boar", "Boar", 2, Shelf.MEAT, "Bree-land")
    private val hare = IngredientStock("hare", "Hare", 9, Shelf.MEAT, "The Lone-lands")
    private val apples = IngredientStock("apples", "Apples", 5, Shelf.FRUIT, "Bree-land")
    private val stocks = listOf(apples, hare, boar)

    @Test
    fun `each shelf holds its own things, in the same order every time`() {
        assertEquals(mapOf(Shelf.MEAT to listOf(boar, hare), Shelf.FRUIT to listOf(apples)), IngredientFilter().of(stocks))
        assertEquals(listOf(Shelf.MEAT, Shelf.FRUIT), IngredientFilter().of(stocks).keys.toList())
    }

    @Test
    fun `the most plentiful can come first on each shelf`() {
        assertEquals(listOf(hare, boar), IngredientFilter(sort = PantrySortMode.QUANTITY).of(stocks)[Shelf.MEAT])
    }

    @Test
    fun `they can see one shelf, one land, or both at once`() {
        assertEquals(mapOf(Shelf.FRUIT to listOf(apples)), IngredientFilter(shelf = Shelf.FRUIT).of(stocks))
        assertEquals(mapOf(Shelf.MEAT to listOf(boar), Shelf.FRUIT to listOf(apples)), IngredientFilter(region = "Bree-land").of(stocks))
        assertTrue(IngredientFilter(Shelf.FRUIT, "The Lone-lands").of(stocks).isEmpty())
    }

    @Test
    fun `every shelf has something real to hold, and only things for brewing are on the last one`() {
        val json = Json { ignoreUnknownKeys = true }
        val ingredients: List<Ingredient> = json.decodeFromString(javaClass.classLoader!!.getResourceAsStream("data/ingredients.json")!!.bufferedReader().readText())
        val shelves = ingredients.groupBy { Shelf.of(it.kind) }.mapValues { (_, items) -> items.map { it.id }.toSet() }
        assertEquals(Shelf.entries.toSet(), shelves.keys)
        assertEquals(setOf("athelas", "heartflame_pepper", "honey", "spider_venom"), shelves[Shelf.BREWS])
        assertEquals(Shelf.BREWS, Shelf.of("something new"))
    }

    @Test
    fun `a dish is together at every quality, best first`() {
        fun meal(id: String, grade: Int) = PreparedFoodDetail(recipeId = id, name = id, grade = grade, quantity = 1)
        val dishes = byDish(listOf(meal("roast", 1), meal("supper", 2), meal("roast", 3)))
        assertEquals(listOf(listOf("roast" to 3, "roast" to 1), listOf("supper" to 2)), dishes.map { dish -> dish.map { it.recipeId to it.grade } })
    }

    @Test
    fun `meals with something in them come after the plain ones of the same dish`() {
        fun meal(id: String, grade: Int, extra: String? = null) = PreparedFoodDetail(id, id, quantity = 1, grade, extra = extra?.let { AddIn(it, it, it, effect = AddInEffect.STRONG_START, amount = 1f) })
        val dishes = byDish(listOf(meal("roast", 4, "mustard"), meal("roast", 1), meal("supper", 2), meal("roast", 2, "mustard"), meal("roast", 3)))
        assertEquals(listOf(3 to null, 1 to null, 4 to "mustard", 2 to "mustard"), dishes.first().map { it.grade to it.extra?.name })
    }

    @Test
    fun `meals are together by land, in the order the Road goes, and a land with none isn't there`() {
        fun meal(id: String, land: String) = PreparedFoodDetail(recipeId = id, name = id, grade = 1, quantity = 1, landId = land)
        val lands = mapOf("bree" to "Bree-land", "lone" to "The Lone-lands", "trolls" to "The Trollshaws")
        val shown = mealsByLand(listOf(meal("goose", "trolls"), meal("boar", "bree"), meal("perch", "trolls")), lands)
        assertEquals(listOf("Bree-land" to listOf("boar"), "The Trollshaws" to listOf("goose", "perch")), shown.map { (land, dishes) -> land to dishes.map { it.first().name } })
    }
}
