package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.CombatReport
import org.junit.Assert.assertEquals
import org.junit.Test

class DarkHourLinesTest {
    private val names = mapOf("red_dawn" to "Red Dawn", "laurelin" to "The Light of Laurelin", "lightning" to "Wrath of Zirakzigil")
    private fun line(darkHours: Int, inspired: String) = darkHourLine(
        CombatReport("b", "e", "Wolves", "VICTORY", 100, 300, "", 0, 0, 0f, 0L, darkHours = darkHours, inspired = inspired), names::getValue
    )

    @Test
    fun `the report says whether a Dark Hour came and who answered`() {
        assertEquals(null, line(0, ""))
        assertEquals("A Dark Hour came, and nobody answered.", line(1, ""))
        assertEquals("2 Dark Hours came. The answer: Red Dawn and The Light of Laurelin.", line(2, "red_dawn,laurelin"))
    }

    @Test
    fun `lightning is told apart, because it doesn't answer a Dark Hour`() {
        assertEquals("Near the end: Wrath of Zirakzigil.", line(0, "lightning"))
        assertEquals("A Dark Hour came, and nobody answered. Near the end: Wrath of Zirakzigil.", line(1, "lightning"))
    }
}
