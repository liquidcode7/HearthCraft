package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PotTest {
    private val pie = Recipe("pie", "Pie", lead = "berry", staple = "flour")
    private val plainBerry = Recipe("plain_berry", "Plain Berry", lead = "berry", plain = true)
    private val stew = Recipe("stew", "Stew", lead = "tater", staple = "onion")
    private val recipes = listOf(pie, plainBerry, stew)

    @Test
    fun `the lead and the staple together decide the dish`() {
        assertEquals(pie, dishFor(recipes, "berry", "flour"))
    }

    @Test
    fun `any other staple makes a plain supper`() {
        assertEquals(plainBerry, dishFor(recipes, "berry", "honey"))
    }

    @Test
    fun `a pot takes two of the lead and one of everything else`() {
        val pot = potIngredients("berry", listOf("hog", "berry", "tater", "cress"))
        assertEquals(mapOf("berry" to 2, "hog" to 1, "tater" to 1, "cress" to 1), pot.associate { it.id to it.qty })
        assertEquals("berry", pot.first().id)
    }

    @Test
    fun `a draught takes two of its lead and nothing else`() {
        assertEquals(listOf(RecipeIngredient("pepper", 2)), potIngredients("pepper", listOf("hog", "berry", "tater", "cress")))
    }

    @Test
    fun `a plain supper is one quality step lower`() {
        assertEquals(Grade.COMMON, servedGrade(plainBerry, Grade.FINE))
        assertEquals(Grade.FINE, servedGrade(pie, Grade.FINE))
    }

    @Test
    fun `a plain supper can't go below Crude`() {
        assertEquals(Grade.CRUDE, servedGrade(plainBerry, Grade.CRUDE))
    }
}
