package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MemberStatsTest {
    private fun member(id: String, band: String = "company", role: String = "fighter", build: String? = null) = BandMember(
        id, band, id, "", "", "", role = role, fighterBuild = build,
        startingMight = 5, startingAgility = 3, startingVitality = 3, startingWill = 4, startingFate = 4
    )

    private val curves = listOf(
        GrowthCurve("fighter_melee", 0.1f, 0f, 0f, 0f, 0f),
        GrowthCurve("fighter_ranged", 0f, 0.1f, 0f, 0f, 0f)
    )

    @Test
    fun `everyone starts with the stats in their own data`() {
        val stats = memberStatsAtLevel(member("melee", build = "melee"), curves, level = 1)
        assertEquals(MemberStats(might = 5f, agility = 3f, vitality = 3f, will = 4f, fate = 4f), stats)
    }

    @Test
    fun `the melee fighter grows in Might and the ranged fighter in Agility`() {
        val melee = memberStatsAtLevel(member("melee", build = "melee"), curves, level = 2)
        assertEquals(5.5f, melee.might, 0.001f)
        assertEquals(3f, melee.agility, 0.001f)
        val ranged = memberStatsAtLevel(member("mira", build = "ranged"), curves, level = 2)
        assertEquals(5f, ranged.might, 0.001f)
        assertEquals(3.3f, ranged.agility, 0.001f)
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
