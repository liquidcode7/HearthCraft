package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.AddIn
import com.liquidcode7.hearthcraft.data.model.AddInEffect
import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each add-in does for whoever eats it. */
class AddInTest {
    private val quiet = Stage(
        stageId = "s", label = "s", type = "attrition", objective = FightType.DEFEAT, durationSec = 600,
        resolve = 1_000_000, drain = 0f, spike = 0f, spikeIntervalSec = 1_000, physMitPct = 0f
    )
    private fun person(role: String) = MemberInput(role, role, might = 5f, agility = 0f, vitality = 5f, will = 5f, fate = 0f)
    private val band = listOf("warden", "fighter", "keeper", "captain").map(::person)
    private fun withAddIn(effect: AddInEffect, amount: Float, vararg lovedBy: String) =
        band.map { if (it.role == "fighter") it.with(AddIn("a", "A", "", effect, amount, lovedBy.toList())) else it }

    private fun fight(stage: Stage, party: List<MemberInput>) = EncounterEngine.resolve(stage, party, seed = 1L)
    private fun lostBy(who: String, fight: EncounterResult, at: Int) = fight.memberMaxHp.getValue(who) - fight.snapshots[at].memberHp.getValue(who)

    @Test
    fun `no add-in changes nothing`() = assertEquals(band.first(), band.first().with(null))

    @Test
    fun `a strong start fades after the first minute they watch`() {
        val plain = fight(quiet, band).snapshots
        val hot = fight(quiet, withAddIn(AddInEffect.STRONG_START, 0.5f)).snapshots
        fun dealt(ticks: List<TickSnapshot>, from: Int, to: Int) = ticks[to].cumDamage.getValue("fighter") - ticks[from].cumDamage.getValue("fighter")
        assertEquals(1.5f, dealt(hot, 0, 170) / dealt(plain, 0, 170), 0.01f)
        assertEquals(1f, dealt(hot, 200, 500) / dealt(plain, 200, 500), 0.01f)
    }

    @Test
    fun `only the first blow is softened`() {
        val charging = quiet.copy(charge = 40f, chargeAtSec = 10)
        val plain = lostBy("fighter", fight(charging, band), at = 9)
        val padded = lostBy("fighter", fight(charging, withAddIn(AddInEffect.FIRST_BLOW, 0.5f)), at = 9)
        assertEquals(plain / 2, padded, 0.1f)
        val twice = charging.copy(spike = 40f, spikeIntervalSec = 4, durationSec = 60)
        assertTrue(fight(twice, withAddIn(AddInEffect.FIRST_BLOW, 0.5f)).snapshots.last().memberHp.getValue("fighter") > 0f)
    }

    @Test
    fun `steady damage wears them down less, and nobody else`() {
        val wearing = quiet.copy(drain = 4f)
        val plain = fight(wearing, band)
        val steady = fight(wearing, withAddIn(AddInEffect.STEADY, 0.25f))
        assertEquals(lostBy("fighter", plain, 5) * 0.75f, lostBy("fighter", steady, 5), 0.1f)
        assertEquals(lostBy("warden", plain, 5), lostBy("warden", steady, 5), 0.01f)
    }

    @Test
    fun `some make them healthier, and some make healing do more`() {
        val hearty = withAddIn(AddInEffect.HEALTHIER, 0.1f)[1]
        assertEquals(EncounterEngine.strengthsOf(band[1]).health * 1.1f, EncounterEngine.strengthsOf(hearty).health, 1f)
        assertEquals(1.2f, withAddIn(AddInEffect.HEALED_MORE, 0.2f)[1].recoveryBuffMult, 0.001f)
    }

    @Test
    fun `a favorite does half as much again`() =
        assertEquals(1.3f, withAddIn(AddInEffect.HEALED_MORE, 0.2f, "fighter")[1].recoveryBuffMult, 0.001f)

    /** The Fighter's meal has two things in it that do this together. */
    private fun fedPair(skill: SkillEffect, amount: Float, vararg lovedBy: String, skills: Map<SkillEffect, Float> = emptyMap()) =
        band.map { if (it.role == "fighter") it.with(AddIn("p", "P", "", skill = skill, amount = amount, lovedBy = lovedBy.toList())).copy(skills = skills) else it }

    @Test
    fun `a pair adds to a skill that does the same, and choosing skills doesn't take it away`() {
        val fighter = fedPair(SkillEffect.DODGES, 0.07f, skills = mapOf(SkillEffect.DODGES to 0.05f))[1]
        assertEquals(0.12f, fighter.skill(SkillEffect.DODGES), 0.0001f)
        assertEquals(0.105f, fedPair(SkillEffect.DODGES, 0.07f, "fighter")[1].skill(SkillEffect.DODGES), 0.0001f)
    }

    @Test
    fun `getting back up is once a fight, with the better of the two`() {
        fun up(meal: Float, skill: Float) = fedPair(SkillEffect.GETS_UP, meal, skills = mapOf(SkillEffect.GETS_UP to skill))[1].skill(SkillEffect.GETS_UP)
        assertEquals(0.4f, up(meal = 0.25f, skill = 0.4f), 0.0001f)
        assertEquals(0.25f, up(meal = 0.25f, skill = 0.1f), 0.0001f)
    }

    @Test
    fun `a blow that heals works from a meal alone, and is counted as the meal's`() {
        val hurting = quiet.copy(spike = 20f, spikeIntervalSec = 5)
        val result = fight(hurting, fedPair(SkillEffect.BLOWS_HEAL, 0.0025f))
        assertTrue(result.fromMeals.getValue("fighter").getValue(SkillEffect.BLOWS_HEAL) > 0f)
        assertTrue(result.fromSkills.isEmpty())
    }

    @Test
    fun `when a skill and a meal do the same thing, each gets its share`() {
        val hurting = quiet.copy(spike = 20f, spikeIntervalSec = 5)
        val result = fight(hurting, fedPair(SkillEffect.BLOWS_HEAL, 0.001f, skills = mapOf(SkillEffect.BLOWS_HEAL to 0.003f)))
        val fromSkill = result.fromSkills.getValue("fighter").getValue(SkillEffect.BLOWS_HEAL)
        assertEquals(3f, fromSkill / result.fromMeals.getValue("fighter").getValue(SkillEffect.BLOWS_HEAL), 0.01f)
    }

    @Test
    fun `health from a meal doesn't make bad blood any worse`() {
        fun poisoned(addIn: AddIn?): Float {
            val party = band.map { if (it.role == "fighter") it.with(addIn).copy(startPoison = 0.3f) else it }
            return fight(quiet, party).snapshots.first().poison.getValue("fighter")
        }
        assertEquals(poisoned(null), poisoned(AddIn("a", "A", "", AddInEffect.HEALTHIER, 0.5f)), 0.5f)
    }

    @Test
    fun `the fight shows what's in their meal until it's used up`() {
        val deadly = quiet.copy(spike = 60f, spikeIntervalSec = 4)
        val result = fight(deadly, fedPair(SkillEffect.GETS_UP, 0.25f))
        val on = effectsOver(result.snapshots).map { all -> all["fighter"].orEmpty().any { it.source == EffectSource.MEAL && it.id == SkillEffect.GETS_UP.name } }
        assertTrue(on.first())
        val gotUp = result.fromMeals.getValue("fighter").getValue(SkillEffect.GETS_UP)
        assertEquals("they did fall and get up", 1f, gotUp, 0f)
        assertTrue(!on.last())
    }
}
