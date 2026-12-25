package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MemberStatsTest {
    private val fighter = BandMember(
        "mira", "company", "Mira", "", "", "", role = "Fighter",
        startingMight = 3, startingAgility = 5, startingVitality = 3, startingWill = 4, startingFate = 4
    )

    private fun stats(member: BandMember, build: String) = memberStatsAtLevel(member, curve = null, level = 1, build)

    @Test
    fun `a melee fighter starts with their high stat in Might`() {
        val melee = stats(fighter, "melee")
        assertEquals(5f, melee.might, 0f)
        assertEquals(3f, melee.agility, 0f)
    }

    @Test
    fun `a ranged fighter keeps their high stat in Agility`() {
        val ranged = stats(fighter, "ranged")
        assertEquals(3f, ranged.might, 0f)
        assertEquals(5f, ranged.agility, 0f)
    }

    @Test
    fun `the fighter choice doesn't touch anyone else`() {
        val warden = fighter.copy(role = "warden")
        assertEquals(stats(warden, "ranged"), stats(warden, "melee"))
    }

    @Test
    fun `stats grow with level`() {
        val curve = GrowthCurve("fighter_melee", 0.1f, 0f, 0f, 0f, 0f)
        assertEquals(5.5f, memberStatsAtLevel(fighter, curve, level = 2, "melee").might, 0.001f)
    }
}
