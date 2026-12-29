package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the fight screen says is on everyone has to be what's really on them. */
class EffectsTest {
    private fun stage(dread: Int = 0, spike: Float = 40f, growth: Float = 0f, cold: Int = 0) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = 240, resolve = 1_000_000,
        drain = 0f, spike = spike, spikeIntervalSec = 4, physMitPct = 0f, dread = dread, growthPctPerMin = growth, cold = cold
    )
    private fun person(role: String, hope: Float = 0f, vararg skills: Pair<SkillEffect, Float>) =
        MemberInput(role, role, 10f, 0f, 20f, 30f, fate = 0f, hope = hope, skills = mapOf(*skills))
    private fun List<Effect>.has(what: State) = any { it.id == what.name }
    private fun List<Effect>.has(what: SkillEffect) = any { it.id == what.name && it.source == EffectSource.SKILL }
    private fun EncounterResult.on(who: String) = effectsOver(snapshots).map { it[who].orEmpty() }

    @Test
    fun `whoever is past the mark is frozen, or was just freed and the screen says so`() {
        val party = listOf(person("fighter"), person("captain", 1f, SkillEffect.FREES to 1f))
        val result = EncounterEngine.resolve(stage(dread = 95, spike = 0f), party, 1L)
        val on = result.on("fighter")
        val past = result.snapshots.indices.filter { result.snapshots[it].dread.getValue("fighter") > FROZEN_AT * result.memberMaxHp.getValue("fighter") }
        assertTrue(past.any { on[it].has(State.FREED) } && past.any { on[it].has(State.FROZEN) })
        // For a last second, the time they had has run out and the dread hasn't been felt again yet.
        for (i in past.dropLast(1)) assertTrue("second $i", on[i].has(State.FREED) || on[i].has(State.FROZEN) || on[i + 1].has(State.FROZEN))
        for ((i, effects) in on.withIndex()) for (it in effects) assertTrue("over, but still shown", it.until == 0 || it.until > result.snapshots[i].tick)
    }

    @Test
    fun `what someone does for the others is on the others, for as long as he stands`() {
        val party = listOf(person("fighter"), person("captain", 0f, SkillEffect.LIFTS to 0.05f))
        val result = EncounterEngine.resolve(stage(), party, 1L)
        for ((snapshot, all) in result.snapshots.zip(effectsOver(result.snapshots))) {
            if (snapshot.memberHp.getValue("fighter") <= 0f) continue
            val captainStands = snapshot.memberHp.getValue("captain") > 0f
            assertEquals(captainStands, all.getValue("fighter").has(SkillEffect.LIFTS) && all.getValue("fighter").has(State.PRESENCE))
            assertEquals(!captainStands, all.getValue("fighter").has(State.LOST_HEART))
        }
        assertTrue(result.on("captain").none { it.has(SkillEffect.LIFTS) })
    }

    @Test
    fun `the enemy shows what it is and what's been done to it`() {
        val party = listOf(person("fighter", 0f, SkillEffect.BLEEDING to 0.1f), person("warden", 0f, SkillEffect.ENEMY_HITS_SOFTER to 0.05f))
        val on = EncounterEngine.resolve(stage(growth = 30f, spike = 1f), party, 1L).on(ENEMY)
        assertFalse(on.first().has(SkillEffect.BLEEDING))
        assertTrue(on.last().has(SkillEffect.BLEEDING) && on.last().has(SkillEffect.ENEMY_HITS_SOFTER))
        assertEquals("30% a minute, for four minutes", 120, on.last().first { it.id == State.GROWN.name }.amount)
    }

    @Test
    fun `what they brought is there from the start, and someone down only has their wounds`() {
        val party = listOf(person("fighter").copy(warmth = 1f, relicBonus = 1.2f, comfort = Comfort.LUCKY_START))
        val result = EncounterEngine.resolve(stage(spike = 300f, cold = 20), party, 1L)
        val first = result.on("fighter").first()
        assertTrue(first.has(State.WARM) && !first.has(State.COLD) && first.any { it.source == EffectSource.LEAF })
        assertEquals(20, first.first { it.id == State.RELIC.name }.amount)
        assertEquals(listOf(Effect(State.WOUNDS.name, amount = 1)), result.on("fighter").last())
    }

    @Test
    fun `only the changes are saved`() {
        val result = EncounterEngine.resolve(stage(spike = 0f), listOf(person("fighter")), 1L)
        assertTrue(result.snapshots.drop(1).count { it.effects.isNotEmpty() } < result.snapshots.size / 10)
    }
}
