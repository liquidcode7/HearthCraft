package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.GearPattern
import com.liquidcode7.hearthcraft.data.model.GearRules
import com.liquidcode7.hearthcraft.data.model.GearSlot
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Outfit
import com.liquidcode7.hearthcraft.data.model.Worn
import com.liquidcode7.hearthcraft.data.model.outfit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What armor and a cloak do. They make meals work better, and never stand in for one. */
class GearTest {
    private fun pattern(set: String, stat: String, slot: GearSlot) = GearPattern("$set$slot", set, set, stat, slot, 1, "", 0, emptyMap())
    private val rules = GearRules(
        meal = listOf(.1f, .1f, .2f, .2f, .3f), bothMeal = .1f, health = listOf(.01f, .02f, .05f, .1f, .2f), steady = listOf(.1f, .1f, .1f, .2f, .2f), patterns = emptyList()
    )
    private val armor = pattern("Mountain", "vit", GearSlot.ARMOR)
    private val cloak = pattern("Mountain", "vit", GearSlot.CLOAK)
    private val woodCloak = pattern("Wood", "agi", GearSlot.CLOAK)

    @Test
    fun `each piece does its own thing, and makes meals of its stat do more`() {
        val worn = rules.outfit(listOf(Worn(armor, Grade.FINE), Worn(woodCloak, Grade.SUPERB)))
        assertEquals(.05f, worn.health, .001f)
        assertEquals(.2f, worn.steady, .001f)
        assertEquals(1.2f, worn.mealTimes("vit"), .001f)
        assertEquals(1.2f, worn.mealTimes("agi"), .001f)
        assertEquals("nothing for the others", 1f, worn.mealTimes("mig"), .001f)
        assertNull("they don't match", worn.set)
    }

    @Test
    fun `a matching pair does a little more`() {
        val both = rules.outfit(listOf(Worn(armor, Grade.FINE), Worn(cloak, Grade.FINE)))
        assertEquals("Mountain", both.set)
        assertEquals(1.5f, both.mealTimes("vit"), .001f)
    }

    @Test
    fun `wearing nothing changes nothing`() = assertEquals(Outfit(), rules.outfit(emptyList()))
}
