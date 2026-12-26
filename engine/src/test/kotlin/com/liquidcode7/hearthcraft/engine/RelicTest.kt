package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Relic
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.against
import org.junit.Assert.assertEquals
import org.junit.Test

/** A relic makes its bearer hit harder, but only against what it was made for. */
class RelicTest {
    private val blade = Relic("blade", "Blade", "", carriedBy = listOf("warden"), foundIn = "barrow", oneIn = 4, bane = "wraith", baneDamage = 1.25f)

    // Nobody can kill it and nothing hits hard, so all that changes is the blade.
    private fun damage(bearer: String?, armor: Float = 0f): Map<String, Float> {
        val stage = Stage(
            stageId = "s", label = "s", type = "attrition", objective = FightType.DEFEAT, durationSec = 60,
            resolve = 1_000_000, drain = 0f, spike = 0f, spikeIntervalSec = 30, physMitPct = armor
        )
        val band = listOf("warden", "fighter", "keeper", "captain").map {
            MemberInput(it, it, might = 5f, agility = 5f, vitality = 8f, will = 5f, fate = 0f, relicBonus = if (it == bearer) 1.25f else 1f)
        }
        return EncounterEngine.resolve(stage, band, 1L).damageByMember
    }

    private fun gain(who: String, armor: Float = 0f) = damage(who, armor).getValue(who) / damage(null, armor).getValue(who)

    @Test
    fun `it bites only what it was made for`() {
        assertEquals(1.25f, blade.against("wraith"), 0f)
        assertEquals(listOf(1f, 1f), listOf("orc", null).map { blade.against(it) })
    }

    @Test
    fun `the bearer's weapon hits harder, and nobody else's does`() {
        assertEquals(1.25f, gain("fighter"), 0.001f)
        assertEquals(1.25f, gain("warden"), 0.001f)
        assertEquals(damage(null) - "fighter", damage("fighter") - "fighter")
    }

    @Test
    fun `it lifts the Keeper's light, and only the weapon half of the Captain`() {
        assertEquals(1.25f, gain("keeper"), 0.001f)
        assertEquals(1.125f, gain("captain"), 0.001f)
    }

    @Test
    fun `armor still takes its share`() {
        assertEquals("armor halves both", 1.25f, gain("fighter", armor = 50f), 0.001f)
        assertEquals(0.5f, damage("fighter", 50f).getValue("fighter") / damage("fighter").getValue("fighter"), 0.001f)
    }
}
