package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.engine.bestWinChance
import com.liquidcode7.hearthcraft.engine.winChance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The chances behind the words on the mission screen, using the real fights and dishes. */
class OddsTest {
    private val roles = listOf("warden", "fighter", "keeper", "captain")
    private val fightsHard = listOf("ploughmans_plate", "hedgerow_hand_pie", "brookcress_bannock", "ploughmans_plate")

    private fun ready(fight: String, dishes: List<String>, warm: Boolean = true) = findFight(realData, "greycloaks_$fight").let {
        prepare(realData, FightSetup(it.id, it.recLevel, roles.zip(dishes).associate { (role, dish) -> role to Meal(dish, Grade.FINE) },
            warmth = if (warm) roles.associateWith { Grade.FINE } else emptyMap()))
    }

    private fun best(fight: String): Float {
        val everyoneEats = dishesFor(realData, "greycloaks").map { dish -> ready(fight, List(4) { dish.id }) }
        return bestWinChance(everyoneEats.first().stage, roles.indices.map { i -> everyoneEats.map { it.party[i] } })
    }

    private fun now(fight: String, dishes: List<String>, warm: Boolean = true) = ready(fight, dishes, warm).let { winChance(it.stage, it.party) }

    @Test
    fun `the best plan it finds is as good as the plans we know are right`() {
        assertTrue(best("neekerbreekers") >= now("neekerbreekers", List(4) { "goodmans_stew" }) - 0.05f)
        for (fight in listOf("wolves", "wolf_master", "barrow_wight")) {
            assertTrue(fight, best(fight) >= now(fight, fightsHard) - 0.05f)
        }
    }

    @Test
    fun `forgetting Warmth leaves a lot of room to improve`() {
        assertTrue(best("barrow_wight") - now("barrow_wight", fightsHard, warm = false) > 0.5f)
    }

    @Test
    fun `an empty band can't win, and the same band always gets the same answer`() {
        val stage = ready("wolves", fightsHard).stage
        assertEquals(0f, winChance(stage, emptyList()), 0f)
        assertEquals(0f, bestWinChance(stage, emptyList()), 0f)
        assertEquals(now("wolves", fightsHard), now("wolves", fightsHard), 0f)
    }
}
