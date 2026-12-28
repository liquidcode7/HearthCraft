package com.liquidcode7.hearthcraft.engine

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val CHARGE_AT = 20

/** Once, early on, the enemy hits everyone at the same moment. */
class ChargeTest {
    // Nothing else in the fight hurts anyone, so any health lost is the charge.
    private fun stage(charge: Float) = Stage(
        stageId = "main", label = "test", type = "attrition", objective = FightType.DEFEAT, durationSec = 60, resolve = 1_000_000,
        drain = 0f, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f, charge = charge, chargeAtSec = CHARGE_AT
    )

    // No Agility, so nobody dodges. No Might, so nobody softens it.
    private fun person(role: String, vitality: Float) = MemberInput(role, role, 0f, 0f, vitality, 0f, fate = 0f)
    private fun fight(charge: Float, vararg people: MemberInput) = EncounterEngine.resolve(stage(charge), people.toList(), 1L)
    private fun lost(result: EncounterResult, who: String, second: Int) =
        result.memberMaxHp.getValue(who) - result.snapshots[second - 1].memberHp.getValue(who)

    private val captain = person("captain", 20f)

    @Test
    fun `it hits everyone once, all at the same moment`() {
        val result = fight(100f, person("warden", 20f), person("fighter", 20f), captain)
        for (who in listOf("warden", "fighter", "captain")) {
            assertEquals("$who before", 0f, lost(result, who, CHARGE_AT - 1), 0f)
            assertTrue("$who after", lost(result, who, CHARGE_AT) in 80f..120f)
            assertEquals("$who later", lost(result, who, CHARGE_AT), lost(result, who, 60), 0f)
        }
    }

    @Test
    fun `the Warden takes the Keeper's share when it would knock him down`() {
        val result = fight(100f, person("warden", 20f), person("keeper", 1f), captain)
        assertEquals(0, result.woundsByMember.getValue("keeper"))
        assertEquals(1, result.wardGuardsUsed)
        assertEquals(2 * lost(result, "captain", CHARGE_AT), lost(result, "warden", CHARGE_AT), 0.5f)
    }

    @Test
    fun `a Warden who falls to the charge can't cover the Keeper`() {
        val result = fight(100f, person("warden", 1f), person("keeper", 1f), captain)
        assertEquals(1, result.woundsByMember.getValue("keeper"))
        assertEquals(0, result.wardGuardsUsed)
    }

    @Test
    fun `a Keeper who can stand it takes his own share`() {
        val result = fight(100f, person("warden", 20f), person("keeper", 20f), captain)
        assertEquals(0, result.wardGuardsUsed)
        assertTrue(result.snapshots[CHARGE_AT - 1].memberHp.getValue("keeper") < result.memberMaxHp.getValue("keeper"))
    }

    @Test
    fun `it can come back, just as hard`() {
        val again = EncounterEngine.resolve(stage(60f).copy(chargeEverySec = 20), listOf(person("warden", 60f), person("captain", 60f)), 1L)
        val warden = again.snapshots.map { it.memberHp.getValue("warden") }
        val hits = warden.zipWithNext().withIndex().filter { (_, hp) -> hp.second < hp.first }.map { (i, hp) -> i + 2 to hp.first - hp.second }
        assertEquals(listOf(CHARGE_AT, CHARGE_AT + 20, CHARGE_AT + 40), hits.map { it.first }.take(3))
        assertTrue("$hits", hits.all { it.second in 45f..75f })
    }
}
