package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class PoisonLinesTest {
    private fun report(detail: FightDetail) = poisonReport(detail) { it.replaceFirstChar(Char::uppercase) }

    @Test
    fun `the report says who fell to the poison and who healed it away`() {
        val detail = FightDetail(fellToPoison = mapOf("borin" to 1, "mira" to 3, "cael" to 2), poisonCleared = mapOf("cael" to 200f, "aldric" to 640f, "borin" to 0.2f))
        assertEquals(listOf("Poison brought down Mira 3 times, Cael twice and Borin.", "Poison: Aldric healed away 640, Cael healed away 200."), report(detail))
    }

    @Test
    fun `it says nothing about a fight without poison`() = assertEquals(emptyList<String>(), report(FightDetail()))
}
