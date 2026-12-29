package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Poison takes no health. It spreads until it's healed, and someone falls when it meets the health they have left. */
class PoisonTest {
    private fun stage(poison: Float = 0f, spreads: Float = 0f, spike: Float = 1f, seconds: Int = 240) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = seconds, resolve = 10_000_000,
        drain = 0f, spike = spike, spikeIntervalSec = 10, physMitPct = 0f, poison = poison, poisonSpreadsPct = spreads
    )

    // No fate, so no luck. No agility, so no dodging.
    private fun person(role: String, will: Float = 10f, vararg skills: Pair<SkillEffect, Float>) = MemberInput(role, role, 10f, 0f, 20f, will, fate = 0f, skills = mapOf(*skills))
    private fun alone(stage: Stage, who: MemberInput = person("fighter")) = EncounterEngine.resolve(stage, listOf(who), 1L)
    private fun EncounterResult.poisonAt(id: String, tick: Int) = snapshots.first { it.tick == tick }.poison[id] ?: 0f
    private fun EncounterResult.mostPoison(id: String) = snapshots.maxOf { it.poison[id] ?: 0f }
    private fun EncounterResult.hp(id: String, tick: Int) = snapshots.first { it.tick == tick }.memberHp.getValue(id)

    @Test
    fun `a bite leaves poison, which takes no health by itself`() {
        val plain = alone(stage())
        val poisoned = alone(stage(poison = 20f))
        assertTrue(poisoned.poisonAt("fighter", 60) > 0f)
        assertEquals(plain.hp("fighter", 60), poisoned.hp("fighter", 60), 0f)
        assertEquals("nothing poisonous", 0f, plain.mostPoison("fighter"), 0f)
    }

    @Test
    fun `it keeps spreading on its own`() {
        val still = alone(stage(poison = 5f)).poisonAt("fighter", 120)
        val spreading = alone(stage(poison = 5f, spreads = 1f)).poisonAt("fighter", 120)
        assertTrue("$still, then $spreading", spreading > still * 1.3f)
    }

    @Test
    fun `when it meets their health they fall and take a wound, and it's counted`() {
        val fight = alone(stage(poison = 200f))
        assertEquals(Outcome.DEFEAT, fight.outcome)
        assertEquals(mapOf("fighter" to 1), fight.woundsByMember)
        assertEquals(mapOf("fighter" to 1), fight.fellToPoison)
        val struck = alone(stage(spike = 5_000f))
        assertEquals("a blow did that", emptyMap<String, Int>(), struck.fellToPoison)
    }

    @Test
    fun `a dodged bite leaves nothing`() {
        val quick = person("fighter", 10f, SkillEffect.DODGES to 1f)
        assertEquals(0f, alone(stage(poison = 50f), quick).mostPoison("fighter"), 0f)
    }

    @Test
    fun `nothing that softens a blow softens the poison, and a draught against it does`() {
        val before = alone(stage(poison = 20f)).poisonAt("fighter", 60)
        assertEquals(before, alone(stage(poison = 20f), person("fighter").copy(might = 200f)).poisonAt("fighter", 60), 0f)
        assertEquals(before / 2, alone(stage(poison = 20f), person("fighter").copy(poisonTaken = 0.5f)).poisonAt("fighter", 60), 0.01f)
        assertEquals("what helps with slow damage helps here", before * 0.8f, alone(stage(poison = 20f), person("fighter").copy(steadyDamage = 0.8f)).poisonAt("fighter", 60), 0.01f)
    }

    @Test
    fun `healing clears poison before it heals, and it counts as healing done`() {
        val captain = person("captain", will = 30f)
        val fight = alone(stage(poison = 10f), captain)
        val hurtNow = fight.snapshots.zipWithNext().first { (was, now) -> (now.poison["captain"] ?: 0f) < (was.poison["captain"] ?: 0f) }
        val (was, now) = hurtNow
        assertTrue("cleared", fight.poisonCleared.getValue("captain") > 0f)
        assertTrue("counted", now.cumHeal.getValue("captain") > was.cumHeal.getValue("captain"))
        val full = alone(stage(poison = 100f), captain)
        val firstHeal = full.snapshots.zipWithNext().first { (a, b) -> (b.poison["captain"] ?: 0f) < (a.poison["captain"] ?: 0f) }
        assertEquals("all of it went on the poison", firstHeal.first.memberHp["captain"], firstHeal.second.memberHp["captain"])
    }

    @Test
    fun `the Keeper heals whoever the poison is about to bring down, however much health they have`() {
        val party = listOf(person("fighter"), person("keeper", will = 40f))
        val fight = EncounterEngine.resolve(stage(poison = 60f, spreads = 0.5f), party, 3L)
        assertTrue(fight.poisonCleared.getValue("keeper") > 0f)
    }

    @Test
    fun `whoever gets back up has no poison left`() {
        val stubborn = person("fighter", 10f, SkillEffect.GETS_UP to 0.5f)
        val fight = alone(stage(poison = 200f), stubborn)
        val fell = fight.snapshots.indexOfFirst { it.memberHp["fighter"] == 0f }
        val up = fight.snapshots.drop(fell).first { it.memberHp.getValue("fighter") > 0f }
        assertEquals(0f, up.poison["fighter"] ?: 0f, 0f)
    }
}
