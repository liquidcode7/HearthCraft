package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The barrows: steel that doesn't bite, the wight's sleep, and fighting another way. */
class TheDeadTest {
    // Nothing hurts anyone unless a test asks for it.
    private fun stage(steelLost: Float = 0f, drain: Float = 0f, sleepAt: Int = 0) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = 60, resolve = 1_000_000,
        drain = drain, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f, steelLostPct = steelLost,
        sleepAtSec = sleepAt, sleepEverySec = if (sleepAt > 0) 1_000 else 0, sleepSec = 10
    )

    // No fate, so no luck.
    private fun person(role: String) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f)
    private fun fight(stage: Stage, vararg people: MemberInput) = EncounterEngine.resolve(stage, people.toList(), 1L)
    private fun damage(stage: Stage, who: MemberInput) = fight(stage, who).damageByMember.getValue(who.id)

    @Test
    fun `steel does a third to the dead, and an athelas meal brings it all back`() {
        val warden = person("warden")
        val usual = damage(stage(), warden)
        assertEquals(usual / 3, damage(stage(steelLost = 200f / 3), warden), usual / 100)
        assertEquals(usual, damage(stage(steelLost = 200f / 3), warden.copy(bites = true)), usual / 100)
    }

    @Test
    fun `the Keeper's light hurts the dead in full`() {
        val keeper = person("keeper")
        assertEquals(damage(stage(), keeper), damage(stage(steelLost = 200f / 3), keeper), 0.01f)
    }

    @Test
    fun `someone asleep does nothing until they wake`() {
        val result = fight(stage(sleepAt = 20), person("warden"))
        fun doneBy(second: Int) = result.snapshots[second - 1].cumDamage.getValue("warden")
        assertEquals(setOf("warden"), result.snapshots[24].asleep)
        assertEquals(doneBy(21), doneBy(28), 0f)
        assertTrue(doneBy(40) > doneBy(28))
        assertTrue(result.snapshots[39].asleep.isEmpty())
    }

    @Test
    fun `they go in as hurt as they were at the fire`() {
        val result = fight(stage(), person("warden").copy(startHealth = 0.5f))
        assertEquals(0.5f, result.healthLeft.getValue("warden"), 0.01f)
    }

    @Test
    fun `the Warden's other way hits harder`() {
        val warden = person("warden")
        val usual = damage(stage(), warden)
        assertEquals(usual * OtherStance.WARDEN_HITS, damage(stage(), warden.copy(otherStance = true)), usual / 100)
    }

    @Test
    fun `the Fighter's other way halves their health`() {
        val fighter = person("fighter")
        fun health(who: MemberInput) = fight(stage(), who).memberMaxHp.getValue("fighter")
        assertEquals(health(fighter) / 2, health(fighter.copy(otherStance = true)), 1f)
    }
}
