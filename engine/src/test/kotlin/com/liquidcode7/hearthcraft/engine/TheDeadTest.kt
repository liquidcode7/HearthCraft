package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The barrows: steel that doesn't bite, the cold, wounds and Dark Hours. */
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
    fun `the dead don't bleed, and neither does anything else with no blood in it`() {
        val mira = person("fighter").copy(skills = mapOf(SkillEffect.BLEEDING to 0.5f))
        fun bled(stage: Stage) = fight(stage, mira).fromSkills["fighter"]?.get(SkillEffect.BLEEDING) ?: 0f
        assertTrue(bled(stage()) > 0f)
        assertEquals(0f, bled(stage(steelLost = 50f)), 0f)
        assertEquals("even when steel hurts it", 0f, bled(stage().copy(hasNoBlood = true)), 0f)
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
    fun `each wound makes them weaker`() {
        val usual = damage(stage(), person("warden"))
        assertEquals(usual * 0.9f, damage(stage(), person("warden").copy(startWounds = 2)), usual / 100)
    }

    @Test
    fun `the Dark Hour comes before anyone is lost, and stays until it passes`() {
        // Nobody here can get anyone up, and both are in the red.
        val two = listOf(person("warden"), person("fighter")).map { it.copy(startHealth = 0.3f) }
        val dark = EncounterEngine.resolve(stage(), two, 1L)
        assertEquals("one long one", 1, dark.darkHours)
        assertTrue(dark.snapshots[50].darkHour)
        // The Captain heals whoever is worst off every 12 seconds, so he gets them both out of it.
        val mending = EncounterEngine.resolve(stage(), two + person("captain").copy(will = 200f), 1L)
        assertTrue(mending.snapshots[5].darkHour)
        assertFalse("over once they've mended", mending.snapshots[50].darkHour)
    }

    @Test
    fun `they go in as hurt as they were at the fire`() {
        val result = fight(stage(), person("warden").copy(startHealth = 0.5f))
        assertEquals(0.5f, result.healthLeft.getValue("warden"), 0.01f)
    }
}
