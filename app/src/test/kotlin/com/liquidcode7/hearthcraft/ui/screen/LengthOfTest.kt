package com.liquidcode7.hearthcraft.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class LengthOfTest {
    @Test
    fun `a wait is said the way a person would say it`() {
        assertEquals("30 min", lengthOf(30))
        assertEquals("1 hour", lengthOf(60))
        assertEquals("3 hours", lengthOf(180))
        assertEquals("3 and a half hours", lengthOf(210))
        assertEquals("36 hours", lengthOf(36 * 60))
        assertEquals("95 min", lengthOf(95))
    }
}
