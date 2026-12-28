package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each pipe-weed does, one at a time. */
class LeafTest {
    private fun stage(drain: Float = 0f, seconds: Int = 60) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = seconds, resolve = 1_000_000,
        drain = drain, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f
    )

    private fun person(role: String) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f)
    private fun fight(stage: Stage, vararg people: MemberInput, rules: FightRules = FightRules()) = EncounterEngine.resolve(stage, people.toList(), 1L, rules = rules)

    @Test
    fun `second wind comes once, when they're badly hurt`() {
        val warden = person("warden").copy(startHealth = 0.5f)
        val plain = fight(stage(drain = 20f, seconds = 40), warden)
        val winded = fight(stage(drain = 20f, seconds = 40), warden.copy(leaf = Leaf.SECOND_WIND))
        val most = plain.memberMaxHp.getValue("warden")
        val more = winded.snapshots.zip(plain.snapshots).map { (a, b) -> (a.memberHp.getValue("warden") - b.memberHp.getValue("warden")) / most }
        assertEquals("nothing until then", 0f, more.first(), 0.001f)
        assertEquals("a little, and only once", 0.04f, more.last(), 0.001f)
    }

    @Test
    fun `courage holds for a moment after the Captain falls`() {
        val captain = person("captain").copy(startHealth = 0f)
        val plain = fight(stage(), person("warden"), captain).damageByMember.getValue("warden")
        val brave = fight(stage(), person("warden").copy(leaf = Leaf.COURAGE), captain).damageByMember.getValue("warden")
        // At full strength, where they'd hit 0.7 times as hard.
        assertEquals(1f / 0.7f, brave / plain, 0.02f)
        val alone = fight(stage(), person("warden")).damageByMember.getValue("warden")
        assertEquals("nothing if he never came", alone, fight(stage(), person("warden").copy(leaf = Leaf.COURAGE)).damageByMember.getValue("warden"), 0f)
    }

    @Test
    fun `the last of the light is one more little bit of healing`() {
        val hurt = person("warden").copy(startHealth = 0.05f, vitality = 200f)
        val keeper = person("keeper").copy(will = 60f, startMana = 0.05f)
        fun healed(leaf: Leaf?) = fight(stage(seconds = 120), hurt, keeper.copy(leaf = leaf)).healingByMember.getValue("keeper")
        val plain = healed(null)
        assertTrue(plain > 0f)
        assertEquals("he had 5%, and gets 3% more", plain * 1.6f, healed(Leaf.LAST_LIGHT), plain / 10)
    }

    @Test
    fun `wounds can be shrugged off for a fight`() {
        val rules = FightRules(woundCost = 0.05f)
        val hurt = person("warden").copy(startWounds = 2)
        fun damage(leaf: Leaf?) = fight(stage(), hurt.copy(leaf = leaf), rules = rules).damageByMember.getValue("warden")
        assertEquals(damage(null) / 0.9f, damage(Leaf.SHRUG_IT_OFF), 1f)
    }

    @Test
    fun `steady hands make a stance cost less, and do nothing without one`() {
        fun damage(who: MemberInput) = fight(stage(), who).damageByMember.getValue(who.id)
        val guarded = person("captain").copy(otherStance = true)
        assertEquals(0.62f / 0.6f, damage(guarded.copy(leaf = Leaf.STEADY_HANDS)) / damage(guarded), 0.01f)
        val opening = person("fighter").copy(makesOpenings = true)
        assertEquals(0.52f / 0.5f, damage(opening.copy(leaf = Leaf.STEADY_HANDS)) / damage(opening), 0.01f)
        assertEquals(damage(person("fighter")), damage(person("fighter").copy(leaf = Leaf.STEADY_HANDS)), 0f)
    }

    @Test
    fun `nobody is offered a leaf that can't help them`() {
        assertFalse(Leaf.COURAGE.suits("captain"))
        assertEquals(listOf("keeper"), listOf("warden", "fighter", "keeper", "captain").filter(Leaf.LAST_LIGHT::suits))
        assertFalse(Leaf.STEADY_HANDS.suits("warden"))
    }
}
