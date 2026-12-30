package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEALTH = 100_000
private const val ROOM = 0.03f      // the first blow can land while it's nearly at full health, and then it can't get it all back

/** Some enemies get their health back from the blood they draw, and bad blood hurts them instead. */
class BloodTest {
    private fun stage(blood: Float = 20f, badBlood: Float = blood, spike: Float = 10f, objective: FightType = FightType.DEFEAT, seconds: Int = 200) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = objective, durationSec = seconds, resolve = if (objective == FightType.HOLD) 0 else HEALTH,
        drain = 0f, spike = spike, spikeIntervalSec = 10, physMitPct = 0f, takesBlood = blood, badBloodCosts = badBlood
    )

    // No fate, so no luck. No agility, so no dodging.
    private fun person(role: String = "fighter", vararg skills: Pair<SkillEffect, Float>) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f, skills = mapOf(*skills))
    private fun fight(stage: Stage, vararg who: MemberInput) = EncounterEngine.resolve(stage, who.toList().ifEmpty { listOf(person()) }, 1L)
    private fun left(result: EncounterResult) = result.resolveRemainingFraction * HEALTH

    @Test
    fun `what a blow takes from them comes back as health`() {
        val plain = fight(stage(blood = 0f))
        val fed = fight(stage())
        assertEquals(0f, plain.bloodTaken, 0f)
        assertTrue(fed.bloodTaken > 0f)
        assertEquals(left(plain) + fed.bloodTaken, left(fed), 1f)
    }

    @Test
    fun `a dodged blow feeds it nothing, and a softened one feeds it less`() {
        assertEquals(0f, fight(stage(), person("fighter", SkillEffect.DODGES to 1f)).bloodTaken, 0f)
        val softer = fight(stage(), person("fighter", SkillEffect.BLOWS_HURT_LESS to 0.5f)).bloodTaken
        assertEquals(0.5f, softer / fight(stage()).bloodTaken, ROOM)
    }

    @Test
    fun `it never has more health than it started with`() {
        val fed = fight(stage(blood = 5_000f))
        assertTrue(fed.snapshots.all { it.bossResolve <= HEALTH })
    }

    @Test
    fun `it only gets what they had left, however hard the blow`() {
        val fed = fight(stage(spike = 100_000f, blood = 1f))
        assertTrue("${fed.bloodTaken}", fed.bloodTaken <= fed.memberMaxHp.values.sum())
    }

    @Test
    fun `good blood can feed it more than bad blood hurts it`() {
        val good = fight(stage(blood = 60f, badBlood = 20f))
        val bad = fight(stage(blood = 60f, badBlood = 20f), person().copy(hasBadBlood = true))
        assertEquals(fight(stage(blood = 60f)).bloodTaken, good.bloodTaken, 1f)
        assertEquals(fight(stage(blood = 20f), person().copy(hasBadBlood = true)).badBloodDamage, bad.badBloodDamage, 1f)
    }

    @Test
    fun `bad blood hurts it instead`() {
        val bad = fight(stage(), person().copy(hasBadBlood = true))
        assertEquals(0f, bad.bloodTaken, 0f)
        assertEquals(1f, fight(stage()).bloodTaken / bad.badBloodDamage, ROOM)
        assertEquals(left(fight(stage(blood = 0f))) - bad.badBloodDamage, left(bad), 1f)
    }

    @Test
    fun `bad blood can finish it, and does nothing to an enemy that doesn't feed`() {
        assertEquals(Outcome.VICTORY, fight(stage(blood = 100_000f), person().copy(hasBadBlood = true)).outcome)
        assertEquals(0f, fight(stage(blood = 0f), person().copy(hasBadBlood = true)).badBloodDamage, 0f)
        assertEquals(0f, fight(stage(objective = FightType.HOLD), person().copy(hasBadBlood = true)).badBloodDamage, 0f)
    }

    @Test
    fun `someone can go in poisoned, and it spreads like any other`() {
        val fight = fight(stage(spike = 0f), person().copy(startPoison = 0.2f))
        val full = fight.memberMaxHp.getValue("fighter")
        val poison = fight.snapshots.take(5).map { it.poison.getValue("fighter") }
        assertEquals(full * 0.2f, poison.first(), full * 0.01f)
        assertTrue(poison.zipWithNext().all { (was, now) -> now > was })
        assertEquals("left alone, it brings them down", mapOf("fighter" to 1), fight.fellToPoison)
    }

    @Test
    fun `every blow that lands on bad blood leaves more poison, and a dodged one doesn't`() {
        val drinker = person().copy(hasBadBlood = true, woundPoison = 0.05f)
        val fight = fight(stage(), drinker)
        val poison = fight.snapshots.map { it.poison["fighter"] ?: 0f }
        assertEquals("the first blow", fight.memberMaxHp.getValue("fighter") * 0.05f, poison.first { it > 0f }, fight.memberMaxHp.getValue("fighter") * 0.002f)
        val quick = fight(stage(), drinker.copy(skills = mapOf(SkillEffect.DODGES to 1f)))
        assertTrue(quick.snapshots.all { it.poison.isEmpty() })
    }

    @Test
    fun `nobody falls to it before the fight starts, even hurt from the last one`() {
        val hurt = fight(stage(spike = 0f), person().copy(startPoison = 0.5f, startHealth = 0.3f))
        assertFalse(hurt.snapshots.first().memberHp.getValue("fighter") <= 0f)
    }
}
