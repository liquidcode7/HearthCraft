package com.liquidcode7.hearthcraft.ui.viewmodel

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Recipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CookWithCareTest {
    private val stew = Recipe("stew", "Stew", lead = "taters", staple = "onion")

    private fun pot(grade: Grade, practice: Int, guess: PotGuess = PotGuess.Known(stew)) =
        PotState(PotChoice("taters", "onion"), guess, emptyList(), PotQuality(grade, isCapped = false), practice)

    @Test
    fun `full practice always gives exactly one step better`() {
        repeat(200) { assertEquals(Grade.PRISTINE, cookWithCare(Grade.SUPERB, 100, Random(it))) }
        repeat(200) { assertEquals(Grade.SUPERB, cookWithCare(Grade.FINE, 100, Random(it))) }
    }

    @Test
    fun `no practice never helps, and care never makes a pot worse`() {
        repeat(200) { assertEquals(Grade.FINE, cookWithCare(Grade.FINE, 0, Random(it))) }
        repeat(200) { assertTrue(cookWithCare(Grade.FINE, 50, Random(it)) >= Grade.FINE) }
    }

    @Test
    fun `40 percent practice works about 40 percent of the time`() {
        val random = Random(1)
        val worked = (1..10_000).count { cookWithCare(Grade.FINE, 40, random) == Grade.SUPERB }
        assertTrue("$worked in 10,000", worked in 3_800..4_200)
    }

    @Test
    fun `practice can't be wasted on a pot that can't get better, or one that's still a mystery`() {
        assertTrue(pot(Grade.SUPERB, practice = 10).canCookWithCare)
        assertFalse(pot(Grade.PRISTINE, practice = 100).canCookWithCare)
        assertFalse(pot(Grade.FINE, practice = 0).canCookWithCare)
        assertFalse(pot(Grade.FINE, practice = 50, guess = PotGuess.Untried).canCookWithCare)
    }
}
