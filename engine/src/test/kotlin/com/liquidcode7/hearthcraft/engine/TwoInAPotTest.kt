package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.BREE_LAND
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.POINT_WORTH
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.RecipeIngredient
import com.liquidcode7.hearthcraft.data.model.isPair
import com.liquidcode7.hearthcraft.data.model.pairsKnown
import com.liquidcode7.hearthcraft.data.model.pairsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Two dishes in one pot, which Rivendell's cook shows the player. */
class TwoInAPotTest {
    private fun dish(id: String, short: String, stat: String, land: String = BREE_LAND) =
        Recipe(id, "$short Supper", short = short, boosts = listOf(stat), points = listOf(6, 8, 10, 13, 16), ingredients = listOf(RecipeIngredient("${id}_meat", 1)), landId = land, knownAtStart = true)
    private val boar = dish("boar", "Boar", "mig")
    private val trout = dish("trout", "Trout", "agi")
    private val goat = dish("goat", "Goat", "vit", land = "trollshaws")
    private val draught = Recipe("draught", "Draught", recipeClass = "hoh")
    private val pairs = pairsOf(listOf(boar, trout, goat, draught))

    @Test
    fun `any two dishes from the same land go together, either way round`() =
        assertEquals(listOf("Boar with Trout", "Trout with Boar"), pairs.map { it.name })

    @Test
    fun `the first gives all its points, the second half, and it takes what both take`() {
        val plate = pairs.first().plate(Grade.FINE)
        assertEquals(10 * POINT_WORTH, plate.boostFor("mig"))
        assertEquals(5 * POINT_WORTH, plate.boostFor("agi"))
        assertEquals(listOf("boar_meat", "trout_meat"), pairs.first().ingredients.map { it.id })
    }

    @Test
    fun `nobody starts out knowing one, and it takes knowing both dishes`() {
        assertTrue(pairs.none { it.knownAtStart } && pairs.all { it.isPair })
        assertFalse(boar.isPair)
        val everything = listOf(boar, trout, goat) + pairs
        assertEquals(emptyList<Recipe>(), pairsKnown(everything, setOf("boar", "goat")))
        assertEquals(pairs, pairsKnown(everything, setOf("boar", "trout")))
    }
}
