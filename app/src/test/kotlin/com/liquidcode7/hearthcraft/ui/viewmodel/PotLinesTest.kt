package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import com.liquidcode7.hearthcraft.data.model.potIngredients
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PotLinesTest {
    private val needed = potIngredients("tater", listOf("hog", "tater"))   // 2 taters, 1 hog
    private val stew = Recipe("stew", "Stew", lead = "tater", staple = "onion")
    private fun stock(id: String, grade: Grade, qty: Int) = InventoryItem(ingredientId = id, grade = grade.ordinal, quantity = qty)

    @Test
    fun `an empty pantry isn't enough`() {
        assertFalse(potLines(needed, emptyList(), emptyMap()).any { it.isEnough })
    }

    @Test
    fun `the worst quality is used unless the player picks a better one`() {
        val pantry = listOf(stock("tater", Grade.FINE, 2), stock("tater", Grade.CRUDE, 2), stock("hog", Grade.FINE, 1))
        assertEquals(Grade.CRUDE, potLines(needed, pantry, emptyMap()).first().chosen)
        assertEquals(Grade.FINE, potLines(needed, pantry, mapOf("tater" to Grade.FINE)).first().chosen)
    }

    @Test
    fun `a pick that has run out is ignored`() {
        val pantry = listOf(stock("tater", Grade.CRUDE, 2), stock("hog", Grade.FINE, 1))
        assertEquals(Grade.CRUDE, potLines(needed, pantry, mapOf("tater" to Grade.FINE)).first().chosen)
    }

    @Test
    fun `odds and ends of different quality can share a pot, counted as the worst`() {
        val pantry = listOf(stock("tater", Grade.CRUDE, 1), stock("tater", Grade.PRISTINE, 1), stock("hog", Grade.CRUDE, 1))
        val lines = potLines(needed, pantry, emptyMap())
        assertTrue(lines.all { it.isEnough })
        assertNull(lines.first().chosen)
        assertEquals(Grade.CRUDE, potQuality(stew, lines, cookLevel = 50).grade)
    }

    @Test
    fun `a mix counts as the worst thing in it, not as Crude`() {
        val pantry = listOf(stock("athelas", Grade.FINE, 1), stock("athelas", Grade.SUPERB, 1))
        val line = potLines(listOf(RecipeIngredient("athelas", 2)), pantry, emptyMap()).single()
        assertTrue(line.isEnough)
        assertEquals(Grade.FINE, line.countsAs)
    }

    @Test
    fun `the lead counts double`() {
        val pantry = listOf(stock("tater", Grade.PRISTINE, 2), stock("hog", Grade.CRUDE, 1))
        val quality = potQuality(stew, potLines(needed, pantry, emptyMap()), cookLevel = 50)
        assertEquals(Grade.SUPERB, quality.grade)   // (4 + 4 + 0) / 3, rounded
        assertFalse(quality.isCapped)
    }

    @Test
    fun `a new cook is held back, and told so`() {
        val pantry = listOf(stock("tater", Grade.PRISTINE, 2), stock("hog", Grade.PRISTINE, 1))
        val quality = potQuality(stew, potLines(needed, pantry, emptyMap()), cookLevel = 1)
        assertTrue(quality.grade < Grade.PRISTINE)
        assertTrue(quality.isCapped)
    }
}
