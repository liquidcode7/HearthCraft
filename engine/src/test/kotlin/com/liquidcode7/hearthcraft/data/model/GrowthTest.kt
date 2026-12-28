package com.liquidcode7.hearthcraft.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthTest {
    private val curves = listOf(
        GrowthCurve("captain", might = 0.67f, agility = 0.25f, vitality = 0.25f, will = 0.67f, fate = 0.33f),
        GrowthCurve("captain_rolled", might = 0.67f, agility = 0.1f, vitality = 0.4f, will = 0.67f, fate = 0.33f),
        GrowthCurve("keeper", might = 0.25f, agility = 0.25f, vitality = 0.33f, will = 1f, fate = 0.33f)
    )
    private val captain = person("aldric", "captain")
    private val keeper = person("cael", "keeper")
    private val lucks = (1L..2_000L).map { Growth(it * 7_919) }

    private fun person(id: String, role: String) = BandMember(
        id = id, name = id, role = role, bandId = "b", personality = "", quirkNote = "", foodPreference = "", baseHealth = 100,
        startingMight = 4, startingAgility = 2, startingVitality = 4, startingWill = 4, startingFate = 4
    )
    private fun at(level: Int, growth: Growth?, member: BandMember = captain) = grownTo(level, member, curves, growth)
    private fun MemberStats.all() = listOf(might, agility, vitality, will, fate)

    @Test
    fun `a level always gives the same, and never takes anything back`() {
        for (growth in lucks.take(50)) {
            assertEquals((1..50).map { at(it, growth) }, (1..50).map { at(it, growth) })
            for (level in 1 until 50) assertTrue("$growth at $level", (at(level + 1, growth).stats - at(level, growth).stats).all().all { it >= 0 })
        }
        assertEquals("nobody has rolled at level 1", at(1, null).stats, at(1, lucks.first()).stats)
    }

    @Test
    fun `no level is empty`() {
        for (growth in lucks.take(200)) for (level in 1 until 50) assertTrue((at(level + 1, growth).stats - at(level, growth).stats).all().sum() > 0)
    }

    @Test
    fun `it leans toward what they're best at, and comes out near the average or a little above`() {
        for (member in listOf(captain, keeper)) {
            // From level 1, 19 levels of the curve they roll on.
            val curve = curves.last { it.role.startsWith(member.role) }
            val usual = at(1, null, member).stats.all().zip(listOf(curve.might, curve.agility, curve.vitality, curve.will, curve.fate)) { start, each -> start + 19 * each }
            val rolled = lucks.map { at(20, it, member).stats.all() }
            // A little above, because bad luck has a floor and good luck has no ceiling.
            for (i in usual.indices) assertTrue("${member.id} $i", rolled.map { it[i] }.average() - usual[i] in -0.6..2.5)
        }
        val captains = lucks.map { at(20, it).stats }
        assertTrue(captains.map { it.might }.average() > captains.map { it.vitality }.average() + 2)
        assertTrue(captains.map { it.vitality }.average() > captains.map { it.agility }.average() + 2)
    }

    @Test
    fun `bad luck stops two points behind, and good luck doesn't stop`() {
        for (level in listOf(5, 10, 20, 40)) {
            val usual = at(level, null, keeper).stats.all()
            for (growth in lucks) at(level, growth, keeper).stats.all().forEachIndexed { i, points -> assertTrue("$growth at $level: $points", points >= usual[i] - 3) }
        }
        val usual = at(20, null).stats
        assertTrue("some captain is far ahead", lucks.any { at(20, it).stats.let { s -> s.might + s.will } >= usual.might + usual.will + 12 })
    }

    @Test
    fun `about one level in ten is great, and gives three points in everything they're best at`() {
        val great = lucks.map { at(41, it).greatLevels.size }.average()
        assertEquals(4.0, great, 0.3)
        val growth = lucks.first { at(20, it).greatLevels.isNotEmpty() }
        val level = at(20, growth).greatLevels.first()
        val gained = at(level, growth).stats - at(level - 1, growth).stats
        assertEquals(3 to 3, gained.might to gained.will)
    }

    @Test
    fun `someone who was already grown keeps every point, and rolls from there`() {
        val growth = Growth(seed = 5, rollsAfter = mapOf("aldric" to 10))
        for (level in 1..10) assertEquals(at(level, null).stats, at(level, growth).stats)
        assertTrue((11..30).any { at(it, growth).stats != at(it, null).stats })
        assertTrue(at(30, growth).greatLevels.all { it > 10 })
    }

    @Test
    fun `these rolls never change, because they're in people's saves`() {
        val growth = Growth(seed = 1234)
        assertEquals("[([20, 2, 12, 20, 9], [2, 3, 5]), ([8, 6, 12, 26, 9], [2, 11])]", listOf(captain, keeper).map { at(20, growth, it).stats.all() to at(20, growth, it).greatLevels }.toString())
    }
}
