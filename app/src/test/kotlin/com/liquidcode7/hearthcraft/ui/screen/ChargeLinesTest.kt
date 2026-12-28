package com.liquidcode7.hearthcraft.ui.screen

import com.liquidcode7.hearthcraft.data.model.FightType
import com.liquidcode7.hearthcraft.data.model.Stage
import com.liquidcode7.hearthcraft.engine.TickSnapshot
import com.liquidcode7.hearthcraft.ui.viewmodel.BandMemberWithState
import org.junit.Assert.assertEquals
import org.junit.Test

private const val CHARGE_AT = 3
private const val OVERRUN = "the wolves kept coming. By the end there were too many."

class ChargeLinesTest {
    private fun person(id: String, name: String, role: String) = BandMemberWithState(
        memberId = id, name = name, personality = "", foodPreference = "", quirkNote = "", role = role, isAlive = true
    )
    private val people = listOf(person("b", "Borin Ironmantle", "warden"), person("m", "Mira", "fighter"), person("c", "Cael", "keeper"), person("a", "Aldric", "captain"))

    private val once = Stage(
        stageId = "main", label = "", type = "attrition", objective = FightType.DEFEAT, durationSec = 100, resolve = 100,
        drain = 0f, spike = 0f, spikeIntervalSec = 10, physMitPct = 0f, charge = 50f, chargeAtSec = CHARGE_AT
    )
    private val often = once.copy(chargeEverySec = 5)       // at 3, 8 and 13

    /** A lost fight. Each number is how often that person has gone down from that second on. */
    private fun line(vararg wounds: Pair<Int, Map<String, Int>>, seconds: Int = 15, stage: Stage = often): String? {
        val fight = (1..seconds).map { second -> TickSnapshot(second, 100f, emptyMap(), wounds = wounds.lastOrNull { it.first <= second }?.second.orEmpty()) }
        return chargeReport(fight, stage, people, OVERRUN)
    }

    @Test
    fun `it says how often they charged, and who fell to any of them`() =
        assertEquals("They charged 3 times and brought down Mira and Aldric, and $OVERRUN", line(3 to mapOf("m" to 1), 13 to mapOf("m" to 1, "a" to 1)))

    @Test
    fun `when nobody falls to a charge, it was the pack`() =
        assertEquals("They stood through every charge, but $OVERRUN", line(5 to mapOf("m" to 1)))

    @Test
    fun `a charge that ends the fight says so`() {
        assertEquals("They charged 2 times, and the last one brought down everyone still standing.", line(8 to people.associate { it.memberId to 1 }, seconds = 8))
        assertEquals("The first charge brought down everyone still standing.", line(3 to people.associate { it.memberId to 1 }, seconds = 3))
    }

    @Test
    fun `the words show for two seconds from the moment each one lands`() {
        val stage = once.copy(chargeAtSec = 27, chargeEverySec = 60)
        assertEquals(listOf(false, true, true, false), listOf(25, 26, 31, 32).map { isCharging(it, stage) })
        assertEquals(listOf(false, true, true, false), listOf(85, 86, 91, 92).map { isCharging(it, stage) })
        assertEquals("only one", false, isCharging(86, stage.copy(chargeEverySec = 0)))
        assertEquals(false, isCharging(0, stage.copy(charge = 0f, chargeAtSec = 0)))
    }

    @Test
    fun `a charge that ends the fight stays up long enough to read`() {
        val fight = (1..CHARGE_AT).map { TickSnapshot(it, 100f, emptyMap()) }
        val watched = withChargeSeen(fight, once)
        assertEquals(CHARGE_AT - 1 + CHARGE_SHOWN_TICKS, watched.size)
        assertEquals(fight.last(), watched.last())
    }

    @Test
    fun `a fight that goes on past the charge, or never has one, isn't made longer`() {
        val fight = (1..20).map { TickSnapshot(it, 100f, emptyMap()) }
        assertEquals(fight, withChargeSeen(fight, once))
        assertEquals(fight, withChargeSeen(fight, once.copy(charge = 0f, chargeAtSec = 0)))
        assertEquals("over before it came", fight, withChargeSeen(fight, once.copy(chargeAtSec = 27)))
    }

    @Test
    fun `a fight that never charges, or ended first, says nothing about it`() {
        assertEquals(null, line(stage = once.copy(charge = 0f, chargeAtSec = 0)))
        assertEquals(null, line(seconds = 2))
    }
}
