package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import com.liquidcode7.hearthcraft.data.repository.InMemoryStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PotLinesTest {
    private val needed = listOf(RecipeIngredient("mutton", 1), RecipeIngredient("taters", 2))

    @Test
    fun `an empty pantry isn't enough`() {
        assertFalse(potLines(needed, emptyList()).any { it.isEnough })
    }

    @Test
    fun `each line shows what's needed next to what there is`() {
        val lines = potLines(needed, listOf(InventoryItem("taters", 1), InventoryItem("mutton", 3)))
        assertEquals(listOf(PotLine("mutton", need = 1, have = 3), PotLine("taters", need = 2, have = 1)), lines)
        assertEquals(listOf(true, false), lines.map { it.isEnough })
    }

    @Test
    fun `cooking takes exactly what the pot needs`() = runBlocking {
        val pantry = InMemoryStore().inventory
        pantry.addIngredient("mutton", 1)
        pantry.addIngredient("taters", 5)
        pantry.takeLines(potLines(needed, pantry.allIngredients()))
        assertEquals(listOf(InventoryItem("taters", 3)), pantry.allIngredients())
        assertTrue(potLines(needed, pantry.allIngredients()).any { !it.isEnough })
    }
}
