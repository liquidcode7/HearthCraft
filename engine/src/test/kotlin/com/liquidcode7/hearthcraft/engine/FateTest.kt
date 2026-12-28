package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fate: now and then a lucky blow or heal, and for a while after it another is much likelier. */
class FateTest {
    // Long and gentle, so nobody falls and there's plenty of time for luck.
    private val stage = Stage(
        stageId = "main", label = "", type = "attrition", objective = FightType.DEFEAT, durationSec = 1_200, resolve = 10_000_000,
        drain = 0.5f, spike = 8f, spikeIntervalSec = 6, physMitPct = 0f
    )

    private fun band(fate: Float) = listOf(
        MemberInput("warden", "warden", might = 5f, agility = 2f, vitality = 6f, will = 2f, fate = fate),
        MemberInput("fighter", "fighter", might = 2f, agility = 6f, vitality = 4f, will = 2f, fate = fate),
        MemberInput("keeper", "keeper", might = 2f, agility = 2f, vitality = 4f, will = 6f, fate = fate),
        MemberInput("captain", "captain", might = 5f, agility = 2f, vitality = 4f, will = 5f, fate = fate)
    )

    private fun fights(fate: Float, howMany: Long = 40L) = (1L..howMany).map { EncounterEngine.resolve(stage, band(fate), it) }

    @Test
    fun `a lucky blow is twice as hard for the Fighter`() {
        val fight = fights(4f, 1L).single()
        val usual = 6f * 3.73f * 4      // four seconds between blows
        val hits = fights(4f).flatMap { it.snapshots }.flatMap { it.fateHits }.filter { it.memberId == "fighter" }
        assertTrue(fight.fateDamage > 0f && hits.size > 50)
        // The Captain standing with them adds a bit to every hit.
        assertEquals(2f, hits.map { it.amount }.average().toFloat() / usual, 0.5f)
    }

    @Test
    fun `one makes another likelier, but most runs stay short`() {
        val runs = fights(4f).flatMap { it.snapshots }.flatMap { it.fateHits }.groupingBy { it.inARow }.eachCount()
        val again = runs.getValue(2).toFloat() / runs.getValue(1)
        assertTrue("$again of them led to another", again in 0.3f..0.6f)
    }

    @Test
    fun `nobody gets more than five in a row, however lucky they are`() {
        val runs = fights(20f).flatMap { it.snapshots }.flatMap { it.fateHits }.map { it.inARow }
        assertEquals(5, runs.max())
        assertEquals(5, fights(20f).maxOf { it.fateBestRun })
    }

    @Test
    fun `the report adds up every hit`() {
        val fight = fights(4f, 1L).single()
        val hits = fight.snapshots.flatMap { it.fateHits }
        assertEquals(hits.size, fight.fateHits)
        assertEquals(hits.filter { !it.isHealing }.sumOf { it.amount.toDouble() }.toFloat(), fight.fateDamage, 1f)
        assertEquals(fight.fateDamage, fight.snapshots.last().fateDamage, 1f)
        assertTrue(fight.fateDamage < fight.damageByMember.values.sum())
    }

    @Test
    fun `without Fate it never happens`() {
        assertTrue(fights(0f, 5L).all { it.fateHits == 0 && it.fateDamage == 0f && it.fateBestRun == 0 })
    }

    @Test
    fun `a heal from Fate doesn't tire the Keeper any more than an ordinary one`() {
        val lightAtStart = 170f * 4f
        val lucky = fights(20f, 10L).flatMap { it.snapshots.zipWithNext() }
            .filter { (before, now) -> now.fateHits.any { it.memberId == "keeper" && it.isHealing } && before.inspired.isEmpty() && now.inspired.isEmpty() && before.memberHp.values.none { it <= 0f } }
        assertTrue(lucky.isNotEmpty())
        lucky.forEach { (before, now) ->
            val healed = now.cumHeal.getValue("keeper") - (before.cumHeal["keeper"] ?: 0f)
            assertEquals(healed / 5f, (before.light - now.light) * lightAtStart, 0.5f)
        }
    }
}
