package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeScreenTest {

    @Test
    fun `whoever is out fighting is not called ready, and the wounded stay wounded`() {
        val mira = BandMemberWithState("mira", "Mira", "", "", "", "fighter", isAlive = true)
        assertEquals("Ready", conditionOf(mira, isAway = false).first)
        assertEquals("Fighting", conditionOf(mira, isAway = true).first)
        assertEquals("Wounded", conditionOf(mira.copy(woundStatus = "wounded"), isAway = false).first)
        assertEquals("Grievous", conditionOf(mira.copy(woundStatus = "grievously_wounded"), isAway = false).first)
        assertEquals("Fallen", conditionOf(mira.copy(isAlive = false), isAway = false).first)
    }

    @Test
    fun `time left reads like a clock`() {
        assertEquals("1:36", clock(96_000))
        assertEquals("29:05", clock(1_745_000))
        assertEquals("0:00", clock(0))
    }
}
