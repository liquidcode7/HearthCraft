package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class DraughtLinesTest {
    private val names = mapOf("focus" to "Focus draught", "warming" to "Warming draught")
    private fun report(vararg drunk: Pair<String, String>) = draughtReport(FightDetail(drunk = mapOf(*drunk)), { it.replaceFirstChar(Char::uppercase) }, names::get)

    @Test
    fun `the report says who drank what`() {
        assertEquals(listOf("Mira had a focus draught."), report("mira" to "focus"))
        assertEquals(listOf("Mira and Borin had a focus draught.", "Cael had a warming draught."), report("mira" to "focus", "cael" to "warming", "borin" to "focus"))
    }

    @Test
    fun `it says nothing when nobody drank, or about a draught that's gone from the game`() {
        assertEquals(emptyList<String>(), report())
        assertEquals(emptyList<String>(), report("mira" to "gone"))
    }
}
