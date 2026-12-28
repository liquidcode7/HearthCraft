package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What each pipe-weed does, one at a time. */
class ComfortTest {
    private fun stage(drain: Float = 0f, seconds: Int = 60) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = seconds, resolve = 1_000_000,
        drain = drain, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f
    )

    private fun person(role: String) = MemberInput(role, role, 10f, 0f, 20f, 10f, fate = 0f)
    private fun fight(stage: Stage, vararg people: MemberInput) = EncounterEngine.resolve(stage, people.toList(), 1L)

    @Test
    fun `second wind comes once, when they're badly hurt`() {
        val warden = person("warden").copy(startHealth = 0.5f)
        val plain = fight(stage(drain = 20f, seconds = 40), warden)
        val winded = fight(stage(drain = 20f, seconds = 40), warden.copy(comfort = Comfort.SECOND_WIND))
        val most = plain.memberMaxHp.getValue("warden")
        val more = winded.snapshots.zip(plain.snapshots).map { (a, b) -> (a.memberHp.getValue("warden") - b.memberHp.getValue("warden")) / most }
        assertEquals("nothing until then", 0f, more.first(), 0.001f)
        assertEquals("a little, and only once", 0.02f, more.last(), 0.001f)
    }

    @Test
    fun `courage comes the first time anyone falls, and passes`() {
        // The Captain goes in nearly down and falls at once. The Warden hardly feels it.
        val falling = person("captain").copy(startHealth = 0.01f, vitality = 0.1f)
        val sturdy = person("warden").copy(vitality = 500f)
        fun damage(comfort: Comfort?, seconds: Int, vararg others: MemberInput) = fight(stage(drain = 4f, seconds = seconds), sturdy.copy(comfort = comfort), *others).damageByMember.getValue("warden")
        assertEquals(1.1f, damage(Comfort.COURAGE, 80, falling) / damage(null, 80, falling), 0.02f)
        val lasted = damage(Comfort.COURAGE, 80, falling) - damage(null, 80, falling)
        val later = damage(Comfort.COURAGE, 300, falling) - damage(null, 300, falling)
        assertEquals("30 seconds as the player sees it, and no more", lasted * 90 / 80, later, lasted * 0.15f)
        assertEquals("nothing if nobody falls", damage(null, 80), damage(Comfort.COURAGE, 80), 0f)
    }

    @Test
    fun `the last of the light is one more little bit of healing`() {
        val hurt = person("warden").copy(startHealth = 0.05f, vitality = 200f)
        val keeper = person("keeper").copy(will = 60f, vitality = 1f, unfedVitality = 1f)
        fun healed(comfort: Comfort?) = fight(stage(seconds = 120), hurt, keeper.copy(comfort = comfort)).healingByMember.getValue("keeper")
        val plain = healed(null)
        assertTrue(plain > 0f)
        assertEquals("3% more than he had", plain * 1.03f, healed(Comfort.LAST_LIGHT), plain / 100)
    }

    @Test
    fun `wounds can be half shrugged off for a fight`() {
        val hurt = person("warden").copy(startWounds = 2)
        fun damage(comfort: Comfort?) = fight(stage(), hurt.copy(comfort = comfort)).damageByMember.getValue("warden")
        assertEquals("two wounds cost 10%, and now 5%", damage(null) / 0.9f * 0.95f, damage(Comfort.SHRUG_IT_OFF), 1f)
    }

    @Test
    fun `nobody is offered a leaf that can't help them`() {
        assertEquals(listOf("keeper"), listOf("warden", "fighter", "keeper", "captain").filter { Comfort.LAST_LIGHT.suits(it, hasFireNext = true) })
        assertTrue(Comfort.GOOD_REST.suits("warden", hasFireNext = true))
        assertFalse("there's no campfire to rest at", Comfort.GOOD_REST.suits("warden", hasFireNext = false))
    }
}
