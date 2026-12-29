package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.FightDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class DreadLinesTest {
    private fun report(detail: FightDetail) = dreadReport(detail) { it.replaceFirstChar(Char::uppercase) }

    @Test
    fun `a fight without dread says nothing about it`() = assertEquals(emptyList<String>(), report(FightDetail()))

    @Test
    fun `it says who fell, and who froze, the longest first`() = assertEquals(
        listOf("Gandalf fell, and the fight was lost with him.", "Dread froze Mira for 40s and Cael for 10s. They couldn't do anything while it held them."),
        report(FightDetail(frozenFor = mapOf("cael" to 30, "mira" to 120, "borin" to 1), guestFell = "Gandalf"))
    )
}
