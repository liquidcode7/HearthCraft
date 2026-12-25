package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LENGTH = 600

/** Each type of fight is won its own way. */
class FightTypesTest {
    private fun stage(
        type: FightType, health: Int = 1_000_000, drain: Float = 0f, spike: Float = 0f,
        growth: Float = 0f, breaksAt: Float = 0f
    ) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = type, durationSec = LENGTH, resolve = health,
        drain = drain, spike = spike, spikeIntervalSec = 5, physMitPct = 0f, growthPctPerMin = growth, breaksAtPct = breaksAt
    )

    private val band = listOf(
        MemberInput("warden", "warden", 5f, 2f, 5f, 2f, 2f), MemberInput("fighter", "fighter", 2f, 5f, 3f, 2f, 4f),
        MemberInput("keeper", "keeper", 2f, 2f, 3f, 5f, 4f), MemberInput("captain", "captain", 4f, 2f, 4f, 4f, 4f)
    )
    private fun fight(stage: Stage, seed: Long = 1L) = EncounterEngine.resolve(stage, band, seed)

    @Test
    fun `a hold is won by lasting until the end`() {
        val result = fight(stage(FightType.HOLD))
        assertEquals(Outcome.VICTORY, result.outcome)
        assertTrue(result.endedAtSec > LENGTH / 2)
    }

    @Test
    fun `damage never ends a hold, but it still counts on the meters`() {
        val result = fight(stage(FightType.HOLD, health = 100))
        assertTrue(result.endedAtSec > LENGTH / 2)
        assertTrue(result.damageByMember.values.all { it > 0f })
        assertEquals(100f, result.snapshots.last().bossResolve, 0f)
    }

    @Test
    fun `a hold is lost when everyone falls`() {
        val result = fight(stage(FightType.HOLD, drain = 500f))
        assertEquals(Outcome.DEFEAT, result.outcome)
        assertTrue(result.endedAtSec < LENGTH)
    }

    @Test
    fun `running out of time doesn't win any other type`() {
        assertEquals(Outcome.STALEMATE, fight(stage(FightType.DEFEAT)).outcome)
        assertEquals(Outcome.STALEMATE, fight(stage(FightType.FEND_OFF, breaksAt = 40f)).outcome)
    }

    @Test
    fun `an enemy being fended off gives up with health to spare`() {
        val result = fight(stage(FightType.FEND_OFF, health = 10_000, breaksAt = 40f))
        assertEquals(Outcome.VICTORY, result.outcome)
        assertTrue(result.snapshots.last().bossResolve in 3_000f..4_000f)
        assertTrue(result.endedAtSec < fight(stage(FightType.DEFEAT, health = 10_000)).endedAtSec)
    }

    @Test
    fun `a smaller band draws fewer hits, but each person still takes more of them`() {
        // Nobody dodges, heals or falls, so health lost is just the hits.
        fun lostEach(size: Int): Double {
            val people = (1..size).map { MemberInput("p$it", "warden", 0f, 0f, 1000f, 0f, 0f) }
            return (1L..20L).map { seed ->
                val r = EncounterEngine.resolve(stage(FightType.DEFEAT, spike = 20f), people, seed)
                (r.memberMaxHp.values.sum() - r.snapshots.last().memberHp.values.sum()).toDouble()
            }.average() / size
        }
        val (three, four) = lostEach(3) to lostEach(4)
        assertTrue("$three each for three, $four for four", three > four * 1.05 && three < four * 1.3)
    }

    @Test
    fun `an enemy that grows hurts more late in the fight than early on`() {
        fun lostBetween(result: EncounterResult, from: Int, to: Int): Float =
            result.snapshots[from].memberHp.values.sum() - result.snapshots[to].memberHp.values.sum()
        // One person with nobody to heal them, so all that changes is the drain.
        val alone = listOf(MemberInput("warden", "warden", 5f, 2f, 100f, 0f, 0f))
        val growing = EncounterEngine.resolve(stage(FightType.DEFEAT, drain = 4f, growth = 50f), alone, 1L)
        val steady = EncounterEngine.resolve(stage(FightType.DEFEAT, drain = 4f), alone, 1L)
        assertEquals(lostBetween(steady, 0, 100), lostBetween(steady, 400, 500), 0.5f)
        assertTrue(lostBetween(growing, 400, 500) > 2 * lostBetween(growing, 0, 100))
        assertNotEquals(growing.endedAtSec, 0)
    }
}
