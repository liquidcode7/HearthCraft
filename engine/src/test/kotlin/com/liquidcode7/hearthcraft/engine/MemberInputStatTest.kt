package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.gradeMultiplier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberInputStatTest {

    @Test
    fun `statBonus applies primary boost to matching stat`() {
        val bonus = Plate("mig", 3, null, 0, Grade.FINE).boostFor("mig")
        assertEquals(3f, bonus, 0.01f)
    }

    @Test
    fun `statBonus applies secondary boost to secondary stat`() {
        val bonus = Plate("mig", 3, "vit", 1, Grade.FINE).boostFor("vit")
        assertEquals(1f, bonus, 0.01f)
    }

    @Test
    fun `statBonus returns zero when stat is unrelated`() {
        val bonus = Plate("mig", 3, null, 0, Grade.FINE).boostFor("wil")
        assertEquals(0f, bonus, 0.01f)
    }

    @Test
    fun `Crude grade softly reduces stat boost, never zeroes it`() {
        val multiplier = gradeMultiplier(Grade.CRUDE)
        assertTrue("Crude multiplier should be positive", multiplier > 0f)
        assertTrue("Crude multiplier should be below the Fine baseline of 1.0", multiplier < 1.0f)
    }

    @Test
    fun `grade bonus multiplies the authored boost`() {
        val authoredBoost = 3f
        val effectiveBoost = Plate("mig", 3, null, 0, Grade.SUPERB).boostFor("mig")
        assertTrue("Superb grade should increase stat above authored boost", effectiveBoost > authoredBoost)
    }

    @Test
    fun `grade bonus does not apply when stat does not match`() {
        val base = Plate("mig", 3, null, 0, Grade.PRISTINE).boostFor("wil")
        assertEquals(0f, base, 0.001f)
    }
}
