package com.liquidcode7.hearthcraft.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeScreenTest {

    @Test
    fun `the wounded are not counted as ready`() {
        assertEquals("4 ready", companyLine(alive = 4, wounded = 0))
        assertEquals("3 ready, 1 wounded", companyLine(alive = 4, wounded = 1))
        assertEquals("All wounded", companyLine(alive = 4, wounded = 4))
    }

    @Test
    fun `time left reads like a clock`() {
        assertEquals("1:36", clock(96_000))
        assertEquals("29:05", clock(1_745_000))
        assertEquals("0:00", clock(0))
    }
}
