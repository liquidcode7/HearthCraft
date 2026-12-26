package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MemberStatsTest {
    private fun member(id: String, band: String = "company", role: String = "fighter", build: String? = null) = BandMember(
        id, band, id, "", "", "", role = role, fighterBuild = build,
        startingMight = 5, startingAgility = 3, startingVitality = 3, startingWill = 4, startingFate = 4
    )

    private val curves = listOf(
        GrowthCurve("fighter_melee", 1f, 0f, 0f, 0f, 0f),
        GrowthCurve("fighter_ranged", 0f, 1f, 0f, 0f, 0f)
    )

    @Test
    fun `everyone starts with the stats in their own data`() {
        val stats = memberStatsAtLevel(member("melee", build = "melee"), curves, level = 1)
        assertEquals(MemberStats(might = 5, agility = 3, vitality = 3, will = 4, fate = 4), stats)
    }

    @Test
    fun `the melee fighter grows in Might and the ranged fighter in Agility`() {
        val melee = memberStatsAtLevel(member("melee", build = "melee"), curves, level = 2)
        assertEquals(6, melee.might)
        assertEquals(3, melee.agility)
        val ranged = memberStatsAtLevel(member("mira", build = "ranged"), curves, level = 2)
        assertEquals(5, ranged.might)
        assertEquals(4, ranged.agility)
    }

    @Test
    fun `only the chosen fighter is in the band`() {
        val everyone = listOf(
            member("cael", role = "keeper"), member("mira", build = "ranged"),
            member("melee", build = "melee"), member("stranger", band = "other")
        )
        assertEquals(listOf("cael", "mira"), chosenMembers(everyone, "company", "ranged").map { it.id })
        assertEquals(listOf("cael", "melee"), chosenMembers(everyone, "company", "melee").map { it.id })
    }

    @Test
    fun `a band with one fighter keeps them whatever was chosen`() {
        val dwarves = listOf(member("dagra"))
        assertEquals(dwarves, chosenMembers(dwarves, "company", "melee"))
    }
}
