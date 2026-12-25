package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.data.model.coldKeptOut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cold slows everyone's damage and healing, unless they drank Warmth. */
class ColdTest {
    // Nobody can kill it and nothing hits hard, so all that changes is the cold.
    private fun stage(cold: Int, drain: Float = 4f) = Stage(
        stageId = "s", label = "s", type = "attrition", objective = FightType.DEFEAT, durationSec = 60,
        resolve = 1_000_000, drain = drain, spike = 0f, spikeIntervalSec = 30, physMitPct = 0f, cold = cold
    )

    private fun band(warmth: Map<String, Float> = emptyMap()) = listOf("warden", "fighter", "keeper", "captain").map {
        MemberInput(it, it, might = 5f, agility = 5f, vitality = 8f, will = 5f, fate = 0f, warmth = warmth[it] ?: 0f)
    }

    private fun fight(cold: Int, warmth: Map<String, Float> = emptyMap()) = EncounterEngine.resolve(stage(cold), band(warmth), 1L)

    @Test
    fun `cold slows everyone's damage by its strength`() {
        val warm = fight(cold = 0).damageByMember
        val cold = fight(cold = 40).damageByMember
        for (id in listOf("warden", "fighter", "captain")) assertEquals(id, 0.6f, cold.getValue(id) / warm.getValue(id), 0.001f)
        assertTrue(cold.getValue("keeper") < warm.getValue("keeper"))
    }

    @Test
    fun `cold slows healing too`() {
        // Everyone is badly hurt throughout, so none of the healing is wasted.
        fun healed(cold: Int) = EncounterEngine.resolve(stage(cold, drain = 24f), band(), 1L).healingByMember
        for (id in listOf("keeper", "captain")) assertTrue(id, healed(40).getValue(id) < healed(0).getValue(id) * 0.75f)
    }

    @Test
    fun `Warmth protects only whoever drank it`() {
        val none = fight(cold = 0).damageByMember
        val one = fight(cold = 40, warmth = mapOf("fighter" to 1f)).damageByMember
        assertEquals(none.getValue("fighter"), one.getValue("fighter"), 0.01f)
        assertEquals(0.6f, one.getValue("warden") / none.getValue("warden"), 0.001f)
    }

    @Test
    fun `a better draught keeps out more, and a Pristine one keeps out all of it`() {
        val kept = Grade.entries.map(::coldKeptOut)
        assertEquals(kept.sorted().distinct(), kept)
        assertEquals(1f, kept.last(), 0f)
        val damage = kept.map { fight(cold = 40, warmth = mapOf("fighter" to it)).damageByMember.getValue("fighter") }
        assertTrue("$damage", damage.zipWithNext().all { (worse, better) -> better > worse })
    }

    @Test
    fun `Warmth does nothing where it isn't cold`() {
        val everyone = band().associate { it.id to 1f }
        assertEquals(fight(cold = 0).damageByMember, fight(cold = 0, warmth = everyone).damageByMember)
    }
}
