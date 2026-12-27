package com.liquidcode7.hearthcraft.ui.screen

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

    /** A lost fight. Each number is how often that person had gone down just before the charge, and just after it. */
    private fun line(before: Map<String, Int>, after: Map<String, Int>, seconds: Int = 10): String? {
        val fight = (1..seconds).map { TickSnapshot(it, 100f, emptyMap(), wounds = if (it < CHARGE_AT) before else after) }
        return chargeReport(fight, CHARGE_AT, people, OVERRUN)
    }

    @Test
    fun `losing the Warden and the Keeper to the charge is what lost it`() =
        assertEquals("The first charge brought Borin down, and nobody was left to shield Cael.", line(emptyMap(), mapOf("b" to 1, "c" to 1, "m" to 1)))

    @Test
    fun `a charge that brings everyone down says so`() =
        assertEquals("The first charge brought down the whole company.", line(emptyMap(), people.associate { it.memberId to 1 }))

    @Test
    fun `when others fall to the charge, the pack still gets its share of the blame`() =
        assertEquals("The first charge brought down Mira and Aldric, and $OVERRUN", line(emptyMap(), mapOf("m" to 1, "a" to 1)))

    @Test
    fun `when nobody falls to the charge, it was the pack`() =
        assertEquals("They stood through the charge, but $OVERRUN", line(emptyMap(), emptyMap()))

    @Test
    fun `only falls from the charge itself count`() =
        assertEquals("The first charge brought down Mira, and $OVERRUN", line(mapOf("a" to 1), mapOf("a" to 1, "m" to 1)))

    @Test
    fun `the words show for two seconds from the moment it lands`() {
        assertEquals(listOf(false, true, true, false), listOf(25, 26, 31, 32).map { isCharging(it, chargeAtSec = 27) })
        assertEquals(false, isCharging(0, chargeAtSec = 0))
    }

    @Test
    fun `a charge that ends the fight stays up long enough to read`() {
        val fight = (1..CHARGE_AT).map { TickSnapshot(it, 100f, emptyMap()) }
        val watched = withChargeSeen(fight, CHARGE_AT)
        assertEquals(CHARGE_AT - 1 + CHARGE_SHOWN_TICKS, watched.size)
        assertEquals(fight.last(), watched.last())
    }

    @Test
    fun `a fight that goes on past the charge, or never has one, isn't made longer`() {
        val fight = (1..20).map { TickSnapshot(it, 100f, emptyMap()) }
        assertEquals(fight, withChargeSeen(fight, CHARGE_AT))
        assertEquals(fight, withChargeSeen(fight, chargeAtSec = 0))
        assertEquals("over before it came", fight, withChargeSeen(fight, chargeAtSec = 27))
    }

    @Test
    fun `a fight that never charges, or ended first, says nothing about it`() {
        assertEquals(null, chargeReport(emptyList(), 0, people, OVERRUN))
        assertEquals(null, line(emptyMap(), emptyMap(), seconds = 2))
    }
}
