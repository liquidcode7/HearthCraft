package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.engine.Plate
import org.junit.Assert.assertEquals
import org.junit.Test

class MealFilterTest {
    private fun meal(name: String, grade: Grade, vararg boosts: String) =
        PreparedFoodDetail(name, name, 1, grade.ordinal, Plate(boosts.toList(), List(5) { 10 }, grade))

    private val boar = meal("boar", Grade.FINE, "mig")
    private val betterBoar = meal("boar", Grade.SUPERB, "mig")
    private val feast = meal("feast", Grade.SUPERB, "vit", "mig")
    private val trout = meal("trout", Grade.FINE, "agi")
    private val all = listOf(boar, betterBoar, feast, trout)

    @Test
    fun `with nothing picked, every meal shows`() = assertEquals(all, MealFilter().of(all))

    @Test
    fun `a stat finds every meal that raises it, even as its second`() = assertEquals(listOf(boar, betterBoar, feast), MealFilter(stat = "mig").of(all))

    @Test
    fun `a stat and a quality both have to fit`() {
        assertEquals(listOf(betterBoar, feast), MealFilter(stat = "mig", grade = Grade.SUPERB.ordinal).of(all))
        assertEquals(emptyList<PreparedFoodDetail>(), MealFilter(stat = "agi", grade = Grade.SUPERB.ordinal).of(all))
    }

    @Test
    fun `one land's meals can be seen alone, or with a stat`() {
        val hare = trout.copy(recipeId = "hare", landId = "lone_lands")
        assertEquals(listOf(hare), MealFilter(landId = "lone_lands").of(all + hare))
        assertEquals(listOf(trout), MealFilter(stat = "agi", landId = "bree_land").of(all + hare))
    }
}
