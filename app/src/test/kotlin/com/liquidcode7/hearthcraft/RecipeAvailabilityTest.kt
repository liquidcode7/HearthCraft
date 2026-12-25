package com.liquidcode7.hearthcraft

import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.repository.isHealingKnown
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeAvailabilityTest {
    private val poultice = Recipe("poultice", "Poultice", hohTier = 1, recipeClass = "hoh")

    @Test
    fun `a healing recipe needs its book`() {
        assertFalse(isHealingKnown(poultice, emptySet()))
        assertTrue(isHealingKnown(poultice, setOf("hoh_t1")))
    }

    @Test
    fun `a book doesn't teach another tier, or food`() {
        assertFalse(isHealingKnown(poultice.copy(hohTier = 2), setOf("hoh_t1")))
        assertFalse(isHealingKnown(poultice.copy(recipeClass = "food"), setOf("hoh_t1")))
    }
}
