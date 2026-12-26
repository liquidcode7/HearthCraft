package com.liquidcode7.hearthcraft.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

class PantrySortTest {

    private fun stock(id: String, name: String = id, quantity: Int = 1) = IngredientStock(id, name, quantity)

    @Test
    fun `QUANTITY mode sorts by quantity descending`() {
        val input = listOf(stock("a", quantity = 2), stock("b", quantity = 9))
        val sorted = sortIngredientStocks(input, PantrySortMode.QUANTITY)
        assertEquals(listOf("b", "a"), sorted.map { it.ingredientId })
    }

    @Test
    fun `ALPHABETICAL mode sorts by name`() {
        val input = listOf(stock("a", name = "Zed"), stock("b", name = "Ace"))
        val sorted = sortIngredientStocks(input, PantrySortMode.ALPHABETICAL)
        assertEquals(listOf("Ace", "Zed"), sorted.map { it.name })
    }
}
