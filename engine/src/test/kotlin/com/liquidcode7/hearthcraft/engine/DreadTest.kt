package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Guest
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Dread covers some of their health, and whoever it covers too much of freezes. */
class DreadTest {
    private fun stage(dread: Int = 95, heldPct: Float = 0f, guest: Guest? = null, spike: Float = 0f, every: Int = 6, seconds: Int = 240, perBlow: Float = 0f, fades: Float = 0f) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.HOLD, durationSec = seconds,
        drain = 0f, spike = spike, spikeIntervalSec = every, physMitPct = 0f, dread = dread, dreadHeldPct = heldPct, dreadPerBlow = perBlow, dreadFades = fades, guest = guest
    )

    // No fate, so no luck. No agility, so no dodging.
    private fun person(role: String, will: Float = 30f, hope: Float = 0f, vararg skills: Pair<SkillEffect, Float>) =
        MemberInput(role, role, 10f, 0f, 20f, will, fate = 0f, hope = hope, skills = mapOf(*skills))
    private fun company(hope: Float = 0f, vararg captainSkills: Pair<SkillEffect, Float>) =
        listOf(person("warden", hope = hope), person("fighter", hope = hope), person("keeper", hope = hope), person("captain", 30f, hope, *captainSkills))
    private fun fight(stage: Stage, party: List<MemberInput>, seed: Long = 1L) = EncounterEngine.resolve(stage, party, seed)
    private fun EncounterResult.covered(id: String, tick: Int = 0) = snapshots[tick].dread[id] ?: 0f

    @Test
    fun `without dread nothing is covered and nobody freezes`() {
        val calm = fight(stage(dread = 0), company())
        assertTrue(calm.snapshots.all { it.dread.isEmpty() && it.frozen.isEmpty() })
        assertTrue(calm.frozenFor.isEmpty())
    }

    @Test
    fun `it covers health they can't have, and their own Will keeps some of it off`() {
        val weak = fight(stage(), listOf(person("fighter", will = 5f)))
        val strong = fight(stage(), listOf(person("fighter", will = 60f)))
        assertTrue(weak.covered("fighter") > strong.covered("fighter"))
        val first = weak.snapshots.first()
        assertEquals(weak.memberMaxHp.getValue("fighter"), first.memberHp.getValue("fighter") + weak.covered("fighter"), 1f)
    }

    @Test
    fun `healing can't give back what it covers`() {
        val party = company(hope = 0.7f)
        val result = fight(stage(spike = 60f), party)
        for (tick in result.snapshots) for ((id, health) in tick.memberHp) {
            assertTrue(health <= result.memberMaxHp.getValue(id) - (tick.dread[id] ?: 0f) + 0.5f)
        }
    }

    @Test
    fun `the draught, the Captain and a friend's courage each hold it back`() {
        val alone = fight(stage(), listOf(person("fighter"))).covered("fighter")
        assertTrue("the draught", fight(stage(), listOf(person("fighter", hope = 0.67f))).covered("fighter") < alone)
        assertTrue("the Captain", fight(stage(), listOf(person("fighter"), person("captain"))).covered("fighter") < alone)
        assertTrue("courage", fight(stage(heldPct = 30f), listOf(person("fighter"))).covered("fighter") < alone)
    }

    @Test
    fun `whoever it covers too much of freezes, and does nothing`() {
        val frozen = fight(stage(), company())
        assertEquals(setOf("warden", "fighter", "keeper", "captain"), frozen.snapshots.last().frozen)
        assertTrue(frozen.damageByMember.values.all { it == 0f })
        val brave = fight(stage(), company(hope = 0.7f))
        assertTrue(brave.snapshots.all { it.frozen.isEmpty() })
        assertTrue(brave.damageByMember.values.all { it > 0f })
    }

    @Test
    fun `every blow that lands leaves more of it, and it never covers all of them`() {
        val calm = fight(stage(dread = 20, spike = 1f), listOf(person("fighter")))
        val struck = fight(stage(dread = 20, spike = 1f, perBlow = 40f), listOf(person("fighter")))
        assertEquals("it starts the same", calm.covered("fighter"), struck.covered("fighter"), 0.01f)
        assertEquals("and stays the same without it", calm.covered("fighter"), calm.covered("fighter", 200), 0.01f)
        assertTrue(struck.covered("fighter", 100) > struck.covered("fighter"))
        assertTrue(struck.snapshots.all { it.dread.getValue("fighter") < struck.memberMaxHp.getValue("fighter") })
    }

    @Test
    fun `what a blow leaves fades by itself, sooner with more Will, and they can move again`() {
        // Blows far enough apart to fade between them.
        fun once(will: Float) = fight(stage(dread = 20, spike = 1f, every = 120, perBlow = 90f, fades = 0.05f, seconds = 600), listOf(person("fighter", will)), seed = 3L)
        val result = once(30f)
        val wasFrozen = result.snapshots.indexOfFirst { it.frozen.isNotEmpty() }
        assertTrue(wasFrozen >= 0)
        assertTrue("nobody had to free them", result.snapshots.drop(wasFrozen).any { it.frozen.isEmpty() })
        fun average(will: Float) = once(will).let { r -> r.snapshots.map { it.dread.getValue("fighter") / r.memberMaxHp.getValue("fighter") }.average() }
        assertTrue(average(60f) < average(10f) / 2)
    }

    @Test
    fun `the draught makes each blow leave less`() {
        fun most(hope: Float) = fight(stage(dread = 20, spike = 1f, perBlow = 10f, fades = 0.05f), listOf(person("fighter", hope = hope))).let { r -> r.snapshots.maxOf { it.dread.getValue("fighter") } - r.covered("fighter") }
        assertTrue(most(0.67f) < most(0f) * 0.4f)
    }

    @Test
    fun `the Captain can free them with the skill for it, but not himself`() {
        fun party(vararg skills: Pair<SkillEffect, Float>) = listOf(person("fighter"), person("captain", 30f, hope = 1f, *skills))
        val stuck = fight(stage(), party())
        assertEquals(0f, stuck.damageByMember.getValue("fighter"), 0f)
        val freed = fight(stage(), party(SkillEffect.FREES to 1f))
        assertTrue(freed.damageByMember.getValue("fighter") > 0f)
        assertTrue(freed.fromSkills.getValue("captain").getValue(SkillEffect.FREES) > 0f)
        assertTrue(freed.frozenFor.getValue("fighter") < stuck.frozenFor.getValue("fighter"))

        val nobodyLeft = fight(stage(), company(0f, SkillEffect.FREES to 1f))
        assertEquals("he's frozen too", 4, nobodyLeft.snapshots.last().frozen.size)
    }

    @Test
    fun `the skill leaves the rest of a fight without dread alone`() {
        val plain = fight(stage(dread = 0, spike = 40f), company())
        val skilled = fight(stage(dread = 0, spike = 40f), company(0f, SkillEffect.FREES to 1f))
        assertEquals(plain.snapshots, skilled.snapshots)
    }

    @Test
    fun `a guest's health only goes down, and losing them loses the fight`() {
        val guest = Guest("Gandalf", 200f)
        val result = fight(stage(dread = 0, guest = guest, spike = 40f, every = 3), company())
        val health = result.snapshots.mapNotNull { it.guestHp }
        assertTrue(health.zipWithNext().all { (before, after) -> after <= before })
        assertTrue(result.guestFell)
        assertEquals(Outcome.DEFEAT, result.outcome)
        assertEquals(0f, health.last(), 0f)
        assertTrue("the company was still standing", result.healthLeft.values.any { it > 0f })
    }

    @Test
    fun `inspirations come more easily while the guest stands`() {
        fun came(guest: Guest?) = (1L..3_000L).sumOf { seed ->
            EncounterEngine.resolve(stage(dread = 0, guest = guest, seconds = 2), company().filter { it.role != "keeper" }.map { it.copy(startHealth = 0.2f) }, seed).inspired.size
        }
        val usual = came(Guest("Gandalf", 1_000f))
        assertEquals(1.5f, came(Guest("Gandalf", 1_000f, inspires = 1.5f)).toFloat() / usual, 0.2f)
    }

    @Test
    fun `everyone who can act draws blows away from the guest`() {
        fun hurt(party: List<MemberInput>, dread: Int = 0): Float = (1L..20L).map { seed ->
            1f - fight(stage(dread = dread, guest = Guest("Gandalf", 100_000f), spike = 5f, every = 3), party, seed).guestLeft!!
        }.average().toFloat()
        val four = hurt(company())
        assertTrue("two of them", hurt(company().take(2)) > four * 1.5f)
        assertTrue("four, all frozen", hurt(company(), dread = 95) > four * 2f)
    }

    @Test
    fun `the guest's courage fades as they're hurt`() {
        val result = fight(stage(heldPct = 60f, guest = Guest("Gandalf", 400f), spike = 30f, every = 3), company(hope = 0.7f))
        assertTrue(result.covered("fighter", result.snapshots.lastIndex) > result.covered("fighter"))
    }

    @Test
    fun `a trip remembers health as a share of all of it, covered or not`() {
        val result = fight(stage(), listOf(person("fighter", hope = 0.7f)))
        val covered = result.covered("fighter") / result.memberMaxHp.getValue("fighter")
        assertEquals(1f - covered, result.healthLeft.getValue("fighter"), 0.02f)
        assertFalse(result.healthLeft.getValue("fighter") > 0.99f)
    }
}
