package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    // --- cookCeiling ---

    @Test
    fun `a zone opens at Fine, Superb comes 4 levels in and Pristine 8`() {
        fun best(levelsIn: Int) = cookCeiling(cookLevel = 11 + levelsIn, recipeUnlockLevel = 11)
        assertEquals(listOf(Grade.FINE, Grade.FINE), listOf(best(0), best(3)))
        assertEquals(listOf(Grade.SUPERB, Grade.SUPERB), listOf(best(4), best(7)))
        assertEquals(listOf(Grade.PRISTINE, Grade.PRISTINE), listOf(best(8), best(30)))
    }

    // --- resolveDishGrade ---

    @Test
    fun `all CRUDE ingredients resolve to CRUDE regardless of cook level`() {
        val result = resolveDishGrade(
            heroGrade = Grade.CRUDE,
            supportingGrades = listOf(Grade.CRUDE, Grade.CRUDE),
            cookLevel = 99,
            recipeUnlockLevel = 0
        )
        assertEquals(Grade.CRUDE, result)
    }

    @Test
    fun `hero grade counts double in weighted average`() {
        // hero=PRISTINE(4)*2=8, two supports=CRUDE(0)*2=0 → sum=8, divisor=4 → raw=2 (FINE)
        // With high cook level, ceiling doesn't clamp
        val result = resolveDishGrade(
            heroGrade = Grade.PRISTINE,
            supportingGrades = listOf(Grade.CRUDE, Grade.CRUDE),
            cookLevel = 99,
            recipeUnlockLevel = 0
        )
        assertEquals(Grade.FINE, result)
    }

    @Test
    fun `cook ceiling clamps a high-grade dish when cook level is low`() {
        // All PRISTINE ingredients should resolve high, but cook level = unlock level clamps it
        val result = resolveDishGrade(
            heroGrade = Grade.PRISTINE,
            supportingGrades = listOf(Grade.PRISTINE, Grade.PRISTINE),
            cookLevel = 5,
            recipeUnlockLevel = 5
        )
        assertEquals(Grade.FINE, result)
    }

    @Test
    fun `no ingredients below CRUDE — result is never below CRUDE`() {
        val result = resolveDishGrade(
            heroGrade = Grade.CRUDE,
            supportingGrades = emptyList(),
            cookLevel = 99,
            recipeUnlockLevel = 0
        )
        assertTrue("Dish grade must never be negative", result.ordinal >= 0)
    }

    @Test
    fun `single hero ingredient with no supports resolves correctly`() {
        // hero=SUPERB(3)*2=6, no supports → sum=6, divisor=2 → raw=3 (SUPERB)
        val result = resolveDishGrade(
            heroGrade = Grade.SUPERB,
            supportingGrades = emptyList(),
            cookLevel = 99,
            recipeUnlockLevel = 0
        )
        assertEquals(Grade.SUPERB, result)
    }
}
