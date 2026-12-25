package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RunManyTest {
    private val setup = FightSetup(
        "greycloaks_wolves", level = 3,
        food = mapOf("fighter" to Meal("hedgerow_hand_pie", Grade.FINE), "captain" to Meal("brookcress_bannock", Grade.FINE))
    )
    private val fight = prepare(realData, setup)

    @Test
    fun `the same seed always gives the same results`() {
        assertEquals(runMany(fight, fights = 60, seed = 7), runMany(fight, fights = 60, seed = 7))
        assertNotEquals(runMany(fight, fights = 60, seed = 7), runMany(fight, fights = 60, seed = 1000))
    }

    @Test
    fun `wins, stalemates and losses are counted from the real engine`() {
        val outcomes = (1L..60L).map { EncounterEngine.resolve(fight.stage, fight.party, it, fight.woundSpecs).outcome }
        val summary = runMany(fight, fights = 60, seed = 1)
        assertEquals(outcomes.count { it == Outcome.VICTORY }, summary.wins)
        assertEquals(outcomes.count { it == Outcome.STALEMATE }, summary.stalemates)
        assertEquals(outcomes.count { it == Outcome.DEFEAT }, summary.defeats)
        assertEquals(60, summary.fights)
    }

    @Test
    fun `the number of fights has to make sense`() {
        assertThrows(BadSetup::class.java) { runMany(fight, fights = 0, seed = 1) }
        assertThrows(BadSetup::class.java) { runMany(fight, fights = MAX_FIGHTS + 1, seed = 1) }
    }

    @Test
    fun `more fights leave less to luck, and never winning isn't proof it can't happen`() {
        assertEquals(6.9f, luckMargin(50f, 200), 0.1f)
        assertEquals(3.1f, luckMargin(50f, 1000), 0.1f)
        assertEquals(1f, luckMargin(0f, 300), 0.01f)
    }
}
