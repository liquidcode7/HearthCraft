package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.MemberStats
import org.junit.Assert.assertEquals
import org.junit.Test

class XpGainedTest {
    @Test fun `only the stats that went up are named`() {
        assertEquals("+1 Might, +2 Vitality", statWords(MemberStats(might = 1, agility = 0, vitality = 2, will = 0, fate = 0)))
    }

    @Test fun `nothing is said when a level gave no points`() {
        assertEquals("", statWords(MemberStats(0, 0, 0, 0, 0)))
    }
}
