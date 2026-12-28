package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The barrows: steel that doesn't bite, the cold, wounds, leaves, Dark Hours and fighting another way. */
class TheDeadTest {
    // Nothing hurts anyone unless a test asks for it.
    private fun stage(steelLost: Float = 0f, drain: Float = 0f, cold: Int = 0) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = 60, resolve = 1_000_000,
        drain = drain, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f, steelLostPct = steelLost, cold = cold
    )

    // No fate, so no luck.
    private fun person(role: String) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f)
    private fun fight(stage: Stage, vararg people: MemberInput) = EncounterEngine.resolve(stage, people.toList(), 1L)
    private fun damage(stage: Stage, who: MemberInput) = fight(stage, who).damageByMember.getValue(who.id)

    @Test
    fun `steel does a third to the dead, and athelas brings it all back`() {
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
    fun `the report knows what steel and the cold cost them`() {
        val warden = person("warden")
        val steel = fight(stage(steelLost = 200f / 3), warden)
        assertEquals(steel.damageByMember.getValue("warden") * 2, steel.damageLostToSteel, 1f)
        val cold = fight(stage(cold = 50), warden)
        assertEquals(cold.damageByMember.getValue("warden"), cold.damageLostToCold, 1f)
        assertEquals("a warm one loses nothing", 0f, fight(stage(cold = 50), warden.copy(warmth = 1f)).damageLostToCold, 0f)
    }

    @Test
    fun `each wound makes them weaker, but only under the new rules`() {
        val hurt = person("warden").copy(startWounds = 2)
        val usual = damage(stage(), person("warden"))
        assertEquals(usual, damage(stage(), hurt), 0f)
        val weaker = EncounterEngine.resolve(stage(), listOf(hurt), 1L, rules = FightRules(woundCost = 0.05f)).damageByMember.getValue("warden")
        assertEquals(usual * 0.9f, weaker, usual / 100)
    }

    @Test
    fun `one leaf mends them and another makes them hit harder`() {
        val warden = person("warden").copy(startHealth = 0.5f)
        assertEquals(0.8f, fight(stage(), warden.copy(mendsPerSec = 0.005f)).healthLeft.getValue("warden"), 0.01f)
        assertEquals(damage(stage(), warden) * 1.2f, damage(stage(), warden.copy(hitsTimes = 1.2f)), 1f)
    }

    @Test
    fun `the sooner Dark Hour comes before anyone is lost, and stays until it passes`() {
        // Nobody here can get anyone up, and both are in the red.
        val two = listOf(person("warden"), person("fighter")).map { it.copy(startHealth = 0.3f) }
        fun dark(rules: FightRules) = EncounterEngine.resolve(stage(), two, 1L, rules = rules)
        assertEquals(0, dark(FightRules()).darkHours)
        val sooner = dark(FightRules(hasSoonerDarkHours = true))
        assertEquals("one long one", 1, sooner.darkHours)
        assertTrue(sooner.snapshots[50].darkHour)
        val mending = EncounterEngine.resolve(stage(), two.map { it.copy(mendsPerSec = 0.01f) }, 1L, rules = FightRules(hasSoonerDarkHours = true))
        assertTrue(mending.snapshots[14].darkHour)
        assertFalse("over once they've mended", mending.snapshots[50].darkHour)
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
