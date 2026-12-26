package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class QualityUtilsTest {

    // --- Grade enum ---

    @Test
    fun `Grade ordinals are 0 through 4 in ascending order`() {
        assertEquals(0, Grade.CRUDE.ordinal)
        assertEquals(1, Grade.COMMON.ordinal)
        assertEquals(2, Grade.FINE.ordinal)
        assertEquals(3, Grade.SUPERB.ordinal)
        assertEquals(4, Grade.PRISTINE.ordinal)
    }

    @Test
    fun `fromOrdinal round-trips all valid values`() {
        Grade.entries.forEach { grade ->
            assertEquals(grade, Grade.fromOrdinal(grade.ordinal))
        }
    }

    @Test
    fun `fromOrdinal clamps below zero to CRUDE`() {
        assertEquals(Grade.CRUDE, Grade.fromOrdinal(-1))
    }

    @Test
    fun `fromOrdinal clamps above 4 to PRISTINE`() {
        assertEquals(Grade.PRISTINE, Grade.fromOrdinal(99))
    }
}
