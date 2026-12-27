package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.db.EncounterTicks
import com.liquidcode7.hearthcraft.engine.FateHit
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The player can see what Fate did, during a fight and after it. */
class FateTest {
    private fun moment(tick: Int, vararg hits: FateHit) = TickSnapshot(tick, 0f, emptyMap(), fateHits = hits.toList())
    private val hit = FateHit("mira", 1312.4f, isHealing = false, inARow = 3)

    @Test
    fun `a hit stays on screen long enough to read, then goes`() {
        val fight = listOf(moment(1), moment(2, hit)) + (3..12).map { moment(it) }
        assertNull(fateAt(fight, 0))
        assertEquals(hit, fateAt(fight, 1))
        assertEquals(hit, fateAt(fight, 6))
        assertNull(fateAt(fight, 7))
    }

    @Test
    fun `the call says who, how much, and how many in a row`() {
        assertEquals("Fate ×3! Mira hits for 1,312", fateCall(hit, "Mira"))
        assertEquals("Fate! Cael heals 40", fateCall(FateHit("cael", 40f, isHealing = true, inARow = 1), "Cael"))
    }

    @Test
    fun `the report says how often it struck`() {
        assertNull(fateLine(0, 0))
        assertEquals("Fate struck once.", fateLine(1, 1))
        assertEquals("Fate struck 3 times.", fateLine(3, 1))
        assertEquals("Fate struck 19 times, 4 in a row at best.", fateLine(19, 4))
    }

    @Test
    fun `everyone's share is added up, up to the moment being watched`() {
        val heal = FateHit("cael", 40f, isHealing = true, inARow = 1)
        val fight = listOf(moment(1, hit), moment(2, hit, heal), moment(3), moment(4, hit.copy(memberId = "aldric", amount = 100f)))
        assertEquals(mapOf("mira" to FateShare(2, 2624.8f, bestRun = 3), "aldric" to FateShare(1, 100f, bestRun = 3)), fateShares(fight, isHealing = false))
        assertEquals(mapOf("cael" to FateShare(1, 40f, bestRun = 1)), fateShares(fight, isHealing = true))
        assertEquals(mapOf("mira" to FateShare(1, 1312.4f, bestRun = 3)), fateShares(fight, isHealing = false, tick = 0))
        assertEquals(emptyMap<String, FateShare>(), fateShares(emptyList(), isHealing = false))
    }

    @Test
    fun `everyone's own line says how often it struck and their longest streak`() {
        assertEquals("Fate 9, best ×4: 1,261", FateShare(9, 1261f, bestRun = 4).line())
        assertEquals("never twice in a row", "Fate 2: 280", FateShare(2, 280f, bestRun = 1).line())
    }

    @Test
    fun `a moment held on screen only counts once`() =
        assertEquals(FateShare(1, 1312.4f, bestRun = 3), fateShares(List(3) { moment(1, hit) }, isHealing = false)["mira"])

    @Test
    fun `a fight recorded by an older version can still be watched`() {
        val old = """[{"tick":1,"bossResolve":5.0,"memberHp":{"mira":3.0},"streakActive":["mira"]}]"""
        val ticks = EncounterTicks(bandId = "b", ticksJson = old, totalTicks = 1, bossMaxResolve = 5f, memberMaxHpJson = "")
        assertEquals(1, recordingOf(ticks).size)
    }
}
