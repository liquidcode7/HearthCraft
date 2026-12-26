package com.liquidcode7.hearthcraft.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class BackdropTest {

    @Test
    fun `the room left for a picture grows with the phone, because the picture does`() {
        assertEquals(95f, backdropRoom(screenWidth = 206, rows = 95), 0.01f)
        assertEquals(190f, backdropRoom(screenWidth = 412, rows = 95), 0.01f)
    }

    @Test
    fun `a phone on its side gets no picture, because it would fill the screen`() =
        assertEquals(0f, backdropRoom(screenWidth = 900, rows = 95), 0f)
}
