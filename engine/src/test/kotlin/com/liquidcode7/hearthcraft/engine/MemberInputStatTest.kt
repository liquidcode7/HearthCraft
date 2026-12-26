package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Test

private const val BREE_CAP = 7f

class MemberInputStatTest {
    private fun plate(grade: Grade, vararg boosts: String) = Plate(boosts.toList(), BREE_CAP, grade)

    @Test
    fun `food is a percentage of the eater's stat`() {
        assertEquals(2f, plate(Grade.FINE, "mig").boostFor("mig", 5f), 0.001f)      // 40% of 5
        assertEquals(2.4f, plate(Grade.FINE, "mig").boostFor("mig", 6f), 0.001f)
    }

    @Test
    fun `better cooking gives a bigger percentage`() {
        val boosts = Grade.entries.map { plate(it, "mig").boostFor("mig", 1f) }
        listOf(0.30f, 0.35f, 0.40f, 0.47f, 0.55f).zip(boosts).forEach { (want, got) -> assertEquals(want, got, 0.001f) }
    }

    @Test
    fun `the player sees a meal as whole points, about 10 for Fine and 14 for Pristine in a best stat`() {
        fun points(grade: Grade) = pointsGained(5f, 5f + plate(grade, "mig").boostFor("mig", 5f))
        assertEquals(10f, points(Grade.FINE), 0.001f)
        assertEquals(13.75f, points(Grade.PRISTINE), 0.001f)
    }

    @Test
    fun `food only touches the stats it's for`() {
        assertEquals(0f, plate(Grade.PRISTINE, "mig").boostFor("wil", 5f), 0.001f)
    }

    @Test
    fun `the second stat on a plate gets half`() {
        val plate = plate(Grade.FINE, "mig", "vit")
        assertEquals(2f, plate.boostFor("mig", 5f), 0.001f)
        assertEquals(1f, plate.boostFor("vit", 5f), 0.001f)
    }

    @Test
    fun `old food stops growing once the eater passes the zone's cap`() {
        val atCap = plate(Grade.FINE, "mig").boostFor("mig", BREE_CAP)
        assertEquals(atCap, plate(Grade.FINE, "mig").boostFor("mig", 14f), 0.001f)
    }

    @Test
    fun `food from a higher zone gives a low-level band nothing extra`() {
        val bree = Plate(listOf("mig"), 7f, Grade.FINE)
        val later = Plate(listOf("mig"), 10f, Grade.FINE)
        assertEquals(bree.boostFor("mig", 5f), later.boostFor("mig", 5f), 0.001f)
    }
}
