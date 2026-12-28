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
}
