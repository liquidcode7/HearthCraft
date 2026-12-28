package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The barrows: steel that doesn't bite, the cold, wounds, Dark Hours and fighting another way. */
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
    fun `steel does half to the dead`() {
        val warden = person("warden")
        assertEquals(damage(stage(), warden) / 2, damage(stage(steelLost = 50f), warden), 1f)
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
    fun `a Fighter making openings hits half as hard, and the others hit harder`() {
        val fighter = person("fighter")
        val opening = fighter.copy(makesOpenings = true)
        fun together(who: MemberInput) = fight(stage(), who, person("warden"), person("keeper")).damageByMember
        val usual = together(fighter)
        val lifted = together(opening)
        assertEquals(usual.getValue("fighter") / 2, lifted.getValue("fighter"), 1f)
        for (id in listOf("warden", "keeper")) assertEquals(id, usual.getValue(id) * 1.3f, lifted.getValue(id), usual.getValue(id) / 100)
    }

    @Test
    fun `the report knows what each stance added or cost`() {
        val fight = fight(
            stage(), person("captain").copy(otherStance = true), person("warden").copy(otherStance = true),
            person("fighter").copy(makesOpenings = true), person("keeper")
        )
        val done = fight.damageByMember
        val stance = fight.damageFromStance
        assertEquals("nothing for fighting the usual way", 0f, stance.getValue("keeper"), 0f)
        assertEquals(done.getValue("warden") * (1 - 1 / 1.75f), stance.getValue("warden"), 1f)
        assertEquals("guarding himself costs some", done.getValue("captain") * (1 - 1 / 0.6f), stance.getValue("captain"), 1f)
        assertEquals("the Fighter gave up as much as they did", -done.getValue("fighter"), stance.getValue("fighter"), 1f)
        val others = done.filterKeys { it != "fighter" }.values.sum()
        assertEquals(others * (1 - 1 / 1.3f), fight.damageFromOpenings, 1f)
    }

    @Test
    fun `nobody gets openings from a Fighter who's down`() {
        val warden = person("warden")
        val down = person("fighter").copy(makesOpenings = true, startHealth = 0f)
        val alone = damage(stage(), warden)
        assertEquals(alone, fight(stage(), warden, down).damageByMember.getValue("warden"), alone / 50)     // the luck isn't the same with two of them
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
    fun `the sooner Dark Hour comes before anyone is lost, and stays until it passes`() {
        // Nobody here can get anyone up, and both are in the red.
        val two = listOf(person("warden"), person("fighter")).map { it.copy(startHealth = 0.3f) }
        fun dark(rules: FightRules) = EncounterEngine.resolve(stage(), two, 1L, rules = rules)
        assertEquals(0, dark(FightRules()).darkHours)
        val sooner = dark(FightRules(hasSoonerDarkHours = true))
        assertEquals("one long one", 1, sooner.darkHours)
        assertTrue(sooner.snapshots[50].darkHour)
        // The Captain heals whoever is worst off every 12 seconds, so he gets them both out of it.
        val healer = person("captain").copy(will = 200f)
        val mending = EncounterEngine.resolve(stage(), two + healer, 1L, rules = FightRules(hasSoonerDarkHours = true))
        assertTrue(mending.snapshots[5].darkHour)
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
