package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the Warden's, the Keeper's and the Captain's own skills do. */
class CompanySkillsTest {
    // Nothing hurts anyone unless a test asks for it.
    private fun stage(drain: Float = 0f, spike: Float = 0f, every: Int = 10, charge: Float = 0f, seconds: Int = 240) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = seconds, resolve = 10_000_000,
        drain = drain, spike = spike, spikeIntervalSec = every, physMitPct = 0f, charge = charge, chargeAtSec = 20
    )

    // No fate, so no luck. No agility, so no dodging.
    private fun person(role: String, vararg skills: Pair<SkillEffect, Float>) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f, skills = mapOf(*skills))
    private fun all(vararg changed: MemberInput) = listOf("warden", "fighter", "keeper", "captain").map { role -> changed.find { it.role == role } ?: person(role) }
    private fun fight(stage: Stage, vararg changed: MemberInput, seed: Long = 1L) = EncounterEngine.resolve(stage, all(*changed), seed)
    private fun EncounterResult.did(id: String, effect: SkillEffect) = fromSkills[id]?.get(effect) ?: 0f
    private fun EncounterResult.damage() = damageByMember.values.sum()
    private fun EncounterResult.hp(id: String, tick: Int) = snapshots.first { it.tick == tick }.memberHp.getValue(id)
    private val hurt = 0.4f     // low enough that the Keeper and the Captain heal

    @Test
    fun `the Warden has more health, and hits harder while he has most of it`() {
        assertEquals(EncounterEngine.strengthsOf(person("warden")).health * 1.1f, EncounterEngine.strengthsOf(person("warden", SkillEffect.MORE_HEALTH to 0.1f)).health, 1f)
        val well = person("warden", SkillEffect.HARDER_WHILE_WELL to 0.5f)
        assertTrue(fight(stage(), well).did("warden", SkillEffect.HARDER_WHILE_WELL) > 0f)
        val alone = EncounterEngine.resolve(stage(), listOf(well.copy(startHealth = hurt)), 1L)
        assertEquals(0f, alone.did("warden", SkillEffect.HARDER_WHILE_WELL), 0f)
    }

    @Test
    fun `a blow on the Warden makes his next one harder, rallies everyone, and blunts the enemy's next`() {
        val warden = person("warden", SkillEffect.ANSWERS_HIT to 1f, SkillEffect.RALLIES to 0.1f, SkillEffect.BLUNTS to 0.5f)
        val fight = fight(stage(spike = 10f), warden)
        for (effect in warden.skills.keys) assertTrue("$effect", fight.did("warden", effect) > 0f)
        assertTrue(fight.damageByMember.getValue("fighter") > fight(stage(spike = 10f)).damageByMember.getValue("fighter"))
        assertEquals("nothing lands", 0f, fight(stage(), warden).fromSkills["warden"]?.values?.sum() ?: 0f, 0f)
    }

    @Test
    fun `the last skills of the Warden build up, mend him, and draw blows to him`() {
        val angry = person("warden", SkillEffect.HARDER_EACH_HIT to 0.1f)
        assertTrue(fight(stage(spike = 10f), angry).did("warden", SkillEffect.HARDER_EACH_HIT) > 0f)
        assertEquals("nothing lands", 0f, fight(stage(), angry).did("warden", SkillEffect.HARDER_EACH_HIT), 0f)
        val stone = person("warden", SkillEffect.MENDS to 0.05f).copy(startHealth = hurt)
        assertTrue(fight(stage(), stone).did("warden", SkillEffect.MENDS) > 0f)
        assertTrue(fight(stage(spike = 10f), person("warden", SkillEffect.DRAWS_BLOWS to 1f)).did("warden", SkillEffect.DRAWS_BLOWS) > 5f)
        assertEquals("never to his death", 0f, fight(stage(spike = 5_000f), person("warden", SkillEffect.DRAWS_BLOWS to 1f)).did("warden", SkillEffect.DRAWS_BLOWS), 0f)
    }

    @Test
    fun `the last skills of the Fighter come from blows, luck and the end of a fight`() {
        val fit = person("fighter", SkillEffect.BLOWS_HEAL to 0.01f).copy(startHealth = hurt)
        assertTrue(fight(stage(), fit).did("fighter", SkillEffect.BLOWS_HEAL) > 0f)
        val lucky = person("fighter", SkillEffect.LUCK_HEALS_ALL to 0.05f).copy(startHealth = hurt)
        assertEquals("no luck", 0f, fight(stage(), lucky).did("fighter", SkillEffect.LUCK_HEALS_ALL), 0f)
        assertTrue(fight(stage(), lucky.copy(fate = 50f)).did("fighter", SkillEffect.LUCK_HEALS_ALL) > 0f)
        val finisher = person("fighter", SkillEffect.HARDER_NEAR_END to 0.5f)
        assertEquals("far from the end", 0f, fight(stage(), finisher).did("fighter", SkillEffect.HARDER_NEAR_END), 0f)
        val short = stage().copy(resolve = (fight(stage()).damage() * 0.8f).toInt())
        assertTrue(fight(short, finisher).did("fighter", SkillEffect.HARDER_NEAR_END) > 0f)
    }

    @Test
    fun `the last skills of the Keeper give back mana, share his heals, and get one more up`() {
        val low = person("fighter").copy(startHealth = hurt)
        assertTrue(fight(stage(), low, person("keeper", SkillEffect.BLOWS_GIVE_MANA to 0.02f)).manaLeft > fight(stage(), low).manaLeft)
        assertTrue(fight(stage(), low, person("captain").copy(startHealth = hurt), person("keeper", SkillEffect.HEALS_SHARED to 0.5f)).did("keeper", SkillEffect.HEALS_SHARED) > 0f)
        assertEquals(RESCUES + 1, fight(stage(seconds = 8), person("keeper", SkillEffect.MORE_RESCUES to 1f)).snapshots.first().rescuesLeft)
    }

    @Test
    fun `the last skills of the Captain pass on his luck, heal more often, and lift everyone the longer he stands`() {
        val leader = person("captain", SkillEffect.LUCK_PASSES to 1f)
        assertEquals("no luck to pass on", 0f, fight(stage(), leader).did("captain", SkillEffect.LUCK_PASSES), 0f)
        assertTrue(fight(stage(), leader.copy(fate = 50f)).did("captain", SkillEffect.LUCK_PASSES) > 0f)
        val low = person("fighter").copy(startHealth = 0.1f)
        fun healed(vararg skills: Pair<SkillEffect, Float>) = fight(stage(seconds = 60), low, person("captain", *skills)).healingByMember.getValue("captain")
        assertTrue(healed(SkillEffect.HEALS_OFTEN to 0.5f) > healed())
        fun lifted(seconds: Int) = fight(stage(seconds = seconds), person("captain", SkillEffect.LIFTS_GROW to 0.1f)).let { it.did("captain", SkillEffect.LIFTS_GROW) / it.damage() }
        assertTrue(lifted(240) > lifted(60) * 1.5f)
    }

    @Test
    fun `the Warden can guard anyone, more often, and it gives him health back`() {
        // Whoever else a blow lands on would fall to it.
        fun guarded(vararg skills: Pair<SkillEffect, Float>) =
            EncounterEngine.resolve(stage(spike = 900f), all(person("warden", *skills).copy(vitality = 400f)), 1L)
        assertEquals(0f, guarded().did("warden", SkillEffect.GUARDS_ANYONE), 0f)
        assertEquals("twice for the others", 2f, guarded(SkillEffect.GUARDS_ANYONE to 1f).did("warden", SkillEffect.GUARDS_ANYONE), 0f)
        assertEquals("and it costs none of the Keeper's shields", guarded().wardGuardsUsed, guarded(SkillEffect.GUARDS_ANYONE to 1f).wardGuardsUsed)
        val most = guarded(SkillEffect.GUARDS_ANYONE to 1f, SkillEffect.MORE_GUARDS to 2f, SkillEffect.GUARDING_HEALS to 0.1f)
        assertEquals(4f, most.did("warden", SkillEffect.GUARDS_ANYONE), 0f)
        assertTrue(most.did("warden", SkillEffect.GUARDING_HEALS) > 0f)
        assertEquals(WARD_CAP + 2, most.wardGuardsUsed)
    }

    @Test
    fun `the Warden never dies for anyone but the Keeper`() {
        val weak = fight(stage(spike = 5_000f), person("warden", SkillEffect.GUARDS_ANYONE to 1f))
        assertEquals(0f, weak.did("warden", SkillEffect.GUARDS_ANYONE), 0f)
    }

    @Test
    fun `blows and wear do less while the right friend stands`() {
        val charge = stage(charge = 100f)
        fun lost(stage: Stage, who: String, vararg changed: MemberInput) = 1f - fight(stage, *changed).hp(who, 20) / fight(stage).memberMaxHp.getValue(who)
        fun share(stage: Stage, who: String, vararg changed: MemberInput) = lost(stage, who, *changed) / lost(stage, who)
        assertEquals(0.8f, share(charge, "warden", person("warden", SkillEffect.BLOWS_HURT_LESS to 0.2f)), 0.01f)
        assertEquals(0.8f, share(charge, "fighter", person("captain", SkillEffect.ENEMY_HITS_SOFTER to 0.2f)), 0.01f)
        val shelter = person("warden", SkillEffect.SHELTERS to 0.2f)
        assertEquals(0.8f, share(charge, "fighter", shelter), 0.01f)
        assertEquals("not himself", 1f, share(charge, "warden", shelter), 0.01f)
        assertEquals(0.8f, share(stage(drain = 10f), "fighter", person("captain", SkillEffect.WEARS_LESS to 0.2f)), 0.01f)
        assertEquals("only what wears them down", 1f, share(charge, "fighter", person("captain", SkillEffect.WEARS_LESS to 0.2f)), 0.01f)
    }

    @Test
    fun `better heals cost the Keeper no more mana, and he can have more of it`() {
        val low = person("fighter").copy(startHealth = hurt)
        val plain = fight(stage(seconds = 8), low)
        val better = fight(stage(seconds = 8), low, person("keeper", SkillEffect.HEALS_STRONGER to 0.2f))
        assertEquals(plain.healingByMember.getValue("keeper") * 1.2f, better.healingByMember.getValue("keeper"), 0.5f)
        assertEquals(plain.manaLeft, better.manaLeft, 0.001f)
        assertTrue(fight(stage(seconds = 8), low, person("keeper", SkillEffect.MORE_MANA to 0.5f)).manaLeft > plain.manaLeft)
        val nearlyDown = person("fighter").copy(startHealth = 0.1f)
        assertTrue(fight(stage(seconds = 8), nearlyDown, person("keeper", SkillEffect.HEALS_THE_WORST to 0.5f)).did("keeper", SkillEffect.HEALS_THE_WORST) > 0f)
    }

    @Test
    fun `a heal can shield, hearten, dazzle and weaken`() {
        val keeper = person("keeper", SkillEffect.HEALED_ARE_SHIELDED to 0.3f, SkillEffect.HEALED_HIT_HARDER to 0.2f, SkillEffect.HEALING_DAZZLES to 0.2f, SkillEffect.HEALING_WEAKENS to 0.2f)
        val low = all(keeper).map { if (it.role == "keeper") it else it.copy(startHealth = hurt) }.toTypedArray()
        val fight = fight(stage(spike = 10f, every = 3), *low)
        for (effect in keeper.skills.keys) assertTrue("$effect", fight.did("keeper", effect) > 0f)
        val longer = keeper.copy(skills = keeper.skills + (SkillEffect.HEALED_FOR_LONGER to 2f))
        val lasting = fight(stage(spike = 10f, every = 3), *low.map { if (it.role == "keeper") longer else it }.toTypedArray())
        assertTrue(lasting.did("keeper", SkillEffect.HEALED_HIT_HARDER) > fight.did("keeper", SkillEffect.HEALED_HIT_HARDER))
        assertEquals("nobody to heal", 0f, fight(stage(), keeper).fromSkills["keeper"]?.values?.sum() ?: 0f, 0f)
    }

    @Test
    fun `the Keeper can strike while he heals`() {
        val low = person("fighter").copy(startHealth = 0.1f)
        val both = fight(stage(drain = 30f), low, person("keeper", SkillEffect.HEALS_AND_FIGHTS to 1f))
        assertTrue(both.did("keeper", SkillEffect.HEALS_AND_FIGHTS) > 0f)
        assertTrue(both.damageByMember.getValue("keeper") > fight(stage(drain = 30f), low).damageByMember.getValue("keeper"))
        assertTrue(fight(stage(), person("keeper", SkillEffect.HARDER_WITH_MANA to 0.2f)).did("keeper", SkillEffect.HARDER_WITH_MANA) > 0f)
    }

    @Test
    fun `nothing can hurt whoever the Keeper gets up, for a while`() {
        val down = person("fighter").copy(startHealth = 0.001f)
        val stage = stage(drain = 8f, seconds = 40)
        val safe = fight(stage, down, person("keeper", SkillEffect.RISEN_ARE_SAFE to 1f))
        val risen = safe.snapshots.first { it.tick > 1 && it.memberHp.getValue("fighter") > 0f }
        val after = safe.snapshots.filter { it.tick in risen.tick..risen.tick + 29 }.map { it.memberHp.getValue("fighter") }
        assertTrue("$after", after.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun `the Captain hits harder once someone has fallen, and so do the rest for a while`() {
        val captain = person("captain", SkillEffect.HARDER_ONCE_FALLEN to 0.5f, SkillEffect.FALL_RALLIES to 0.5f)
        assertEquals(0f, fight(stage(), captain).fromSkills["captain"]?.values?.sum() ?: 0f, 0f)
        val fallen = fight(stage(drain = 8f), captain, person("fighter").copy(startHealth = 0.001f))
        assertTrue(fallen.did("captain", SkillEffect.HARDER_ONCE_FALLEN) > 0f)
        assertTrue(fallen.did("captain", SkillEffect.FALL_RALLIES) > 0f)
    }

    @Test
    fun `the Captain's heals reach two, are stronger without mana, and sharpen his next blow`() {
        val low = arrayOf(person("warden").copy(startHealth = hurt), person("fighter").copy(startHealth = hurt))
        val two = fight(stage(), *low, person("captain", SkillEffect.HEALS_TWO to 0.5f, SkillEffect.HARDER_AFTER_HEAL to 0.5f))
        assertTrue(two.did("captain", SkillEffect.HEALS_TWO) > 0f)
        assertTrue(two.did("captain", SkillEffect.HARDER_AFTER_HEAL) > 0f)
        val steps = person("captain", SkillEffect.HEALS_WITHOUT_MANA to 0.5f)
        assertEquals("there's still mana", 0f, fight(stage(seconds = 20), *low, steps).did("captain", SkillEffect.HEALS_WITHOUT_MANA), 0f)
        val dry = EncounterEngine.resolve(stage(), listOf(low[0], steps), 1L)      // the Keeper stayed home
        assertTrue(dry.did("captain", SkillEffect.HEALS_WITHOUT_MANA) > 0f)
    }

    @Test
    fun `the others hit harder beside the Captain, and the enemy waits longer`() {
        val lifted = fight(stage(), person("captain", SkillEffect.LIFTS to 0.1f))
        val plain = fight(stage())
        assertEquals(plain.damageByMember.getValue("fighter") * 1.1f, lifted.damageByMember.getValue("fighter"), 1f)
        assertEquals("not himself", plain.damageByMember.getValue("captain"), lifted.damageByMember.getValue("captain"), 1f)
        assertEquals(lifted.damage() - plain.damage(), lifted.did("captain", SkillEffect.LIFTS), 1f)
        val slow = fight(stage(spike = 1f, every = 5), person("captain", SkillEffect.STRIKES_LESS to 0.5f))
        assertTrue(slow.did("captain", SkillEffect.STRIKES_LESS) > 5f)
    }

    @Test
    fun `the skills only help the first inspiration of a fight`() {
        // So likely that everyone who's able would be inspired, if the skills went on helping.
        val sure = arrayOf(SkillEffect.INSPIRED to 1_000f, SkillEffect.INSPIRES_ALL to 1_000f)
        val came = (1L..1_000L).map { seed ->
            EncounterEngine.resolve(stage(seconds = 100), listOf(person("captain", *sure), person("warden", *sure)).map { it.copy(startHealth = 0.2f) }, seed).inspired.size
        }
        assertTrue("the first always comes", came.all { it >= 1 })
        assertTrue("another still can, but mostly doesn't", came.count { it == 2 } in 50..600)
    }

    @Test
    fun `everyone's inspiration is likelier with the Captain's skill for it`() {
        fun came(vararg skills: Pair<SkillEffect, Float>) = (1L..3_000L).sumOf { seed ->
            EncounterEngine.resolve(stage(seconds = 2), listOf(person("captain", *skills), person("warden")).map { it.copy(startHealth = 0.2f) }, seed, recordTicks = false).inspired.size
        }
        assertEquals(1.5f, came(SkillEffect.INSPIRES_ALL to 0.5f).toFloat() / came(), 0.2f)
    }
}
