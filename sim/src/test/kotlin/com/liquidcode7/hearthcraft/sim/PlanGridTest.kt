package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanGridTest {
    private val goblins = FightSetup("greycloaks_goblins", level = 5, potency = 65f)
    private fun grid(setup: FightSetup, fights: Int = 10) = planGrid(realData, setup, tier = 1, Grade.FINE, fights, seed = 1)

    @Test
    fun `dishes that do the same thing are only tried once`() {
        val choices = gridChoices(realData, "greycloaks", tier = 1)
        assertEquals(4, choices.size)   // Might, Agility, Vitality, Will
        assertTrue(choices.single { it.dishes.contains("goodmans_stew") }.dishes.contains("hearthbread"))
    }

    @Test
    fun `dishes that hurt whoever eats them are left out`() {
        assertFalse(gridChoices(realData, "greycloaks", tier = 1).any { "fernys_treacle" in it.dishes })
    }

    @Test
    fun `every plan is tried, best first`() {
        val results = grid(goblins)
        assertEquals(4 * 4 * 4 * 4, results.map { it.food }.distinct().size)
        assertEquals(results.map { it.summary.wins }.sortedDescending(), results.map { it.summary.wins })
    }

    @Test
    fun `nobody cooks for someone who isn't there`() {
        val results = grid(goblins.copy(missing = setOf("captain")))
        assertEquals(4 * 4 * 4, results.size)
        assertTrue(results.none { "captain" in it.food })
    }

    @Test
    fun `a plan in the grid gets the same result as running it alone`() {
        val best = grid(goblins).first()
        assertEquals(runMany(prepare(realData, goblins.copy(food = best.food)), 10, seed = 1), best.summary)
    }
}
