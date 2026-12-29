package com.liquidcode7.hearthcraft.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackAtTest {
    private fun mira(status: String, treatedAt: Long = 0) = BandMemberWithState(
        "mira", "Mira", "", "", "", isAlive = true, woundStatus = status,
        woundedSinceMs = 1_000, woundedDurationMs = 500, treatedSinceMs = treatedAt, treatedDurationMs = if (treatedAt > 0) 700 else 0
    )

    @Test
    fun `everyone who's getting better says when they'll be back`() {
        assertEquals(1_500L, mira("wounded").backAtMs)
        assertEquals("a poultice starts the clock", 5_700L, mira("grievously_wounded", treatedAt = 5_000).backAtMs)
    }

    @Test
    fun `there's no time to show for someone well, or someone who still needs a poultice`() {
        assertNull(mira("healthy").backAtMs)
        assertNull(mira("grievously_wounded").backAtMs)
    }
}
