package com.liquidcode7.hearthcraft.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeScreenTest {

    @Test
    fun `the wounded are not counted as ready`() {
        assertEquals("4 ready", companyLine(alive = 4, wounded = 0))
        assertEquals("3 ready · 1 wounded", companyLine(alive = 4, wounded = 1))
        assertEquals("All wounded", companyLine(alive = 4, wounded = 4))
    }

    @Test
    fun `missions only say ready when somebody can go`() {
        assertEquals("Ready to send", missionsLine(isOut = false, alive = 4, wounded = 3))
        assertEquals("Everyone is resting", missionsLine(isOut = false, alive = 4, wounded = 4))
        assertEquals("In progress", missionsLine(isOut = true, alive = 4, wounded = 0))
    }
}
