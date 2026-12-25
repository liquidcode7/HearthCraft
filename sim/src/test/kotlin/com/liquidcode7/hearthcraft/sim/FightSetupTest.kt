package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.data.model.Grade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FightSetupTest {
    private val wolves = FightSetup(fightId = "greycloaks_wolves", level = 3)
    private fun party(setup: FightSetup) = prepare(realData, setup).party

    @Test
    fun `everyone fights when nobody is missing`() {
        assertEquals(listOf("warden", "fighter", "keeper", "captain"), party(wolves).map { it.role })
    }

    @Test
    fun `someone missing stays home`() {
        assertEquals(listOf("warden", "fighter", "keeper"), party(wolves.copy(missing = setOf("captain"))).map { it.role })
    }

    @Test
    fun `a dish raises only the person who ate it`() {
        val hungry = party(wolves)
        val fed = party(wolves.copy(food = mapOf("warden" to Meal("goodmans_stew", Grade.FINE))))
        assertEquals(hungry[0].vitality + 2f, fed[0].vitality, 0.001f)
        assertEquals(hungry.drop(1), fed.drop(1))
    }

    @Test
    fun `better cooking makes a stronger dish`() {
        fun vitality(grade: Grade) = party(wolves.copy(food = mapOf("warden" to Meal("goodmans_stew", grade))))[0].vitality
        assertTrue(vitality(Grade.PRISTINE) > vitality(Grade.FINE))
    }

    @Test
    fun `the melee fighter is someone else and mirrors the ranged one`() {
        val ranged = party(wolves)
        val melee = party(wolves.copy(fighterBuild = "melee"))
        assertEquals(listOf("mira"), ranged.filter { it.role == "fighter" }.map { it.id })
        assertEquals(listOf("melee_fighter"), melee.filter { it.role == "fighter" }.map { it.id })
        assertEquals(ranged[1].copy(id = "melee_fighter", might = ranged[1].agility, agility = ranged[1].might), melee[1])
        assertEquals(ranged - ranged[1], melee - melee[1])
    }

    @Test
    fun `changed enemy numbers replace the real ones and the rest stay`() {
        val stage = prepare(realData, wolves.copy(changes = EnemyChanges(resolve = 100, physMitPct = 50f))).stage
        assertEquals(100, stage.resolve)
        assertEquals(50f, stage.physMitPct, 0f)
        assertEquals(3f, stage.drain, 0f)
    }

    @Test
    fun `mistakes are explained instead of quietly ignored`() {
        fun problem(setup: FightSetup) = assertThrows(BadSetup::class.java) { prepare(realData, setup) }.message!!
        assertTrue(problem(wolves.copy(fightId = "balrog")).contains("balrog"))
        assertTrue(problem(wolves.copy(food = mapOf("warden" to Meal("lembas", Grade.FINE)))).contains("lembas"))
        assertTrue(problem(wolves.copy(food = mapOf("warden" to Meal("hale_loaf", Grade.FINE)))).contains("hale_loaf"))   // another band's dish
        assertTrue(problem(wolves.copy(food = mapOf("burglar" to Meal("goodmans_stew", Grade.FINE)))).contains("burglar"))
        assertTrue(problem(wolves.copy(food = mapOf("captain" to Meal("goodmans_stew", Grade.FINE)), missing = setOf("captain"))).contains("captain"))
        assertTrue(problem(wolves.copy(missing = setOf("burglar"))).contains("burglar"))
        assertTrue(problem(wolves.copy(missing = setOf("warden", "fighter", "keeper", "captain"))).contains("nobody"))
        assertTrue(problem(wolves.copy(level = 0)).contains("level"))
        assertTrue(problem(wolves.copy(fighterBuild = "magic")).contains("magic"))
        assertTrue(problem(wolves.copy(potency = -1f)).contains("potency"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(resolve = 0))).contains("health"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(spikeIntervalSec = 0))).contains("hits"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(physMitPct = 101f))).contains("armor"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(drain = Float.NaN))).contains("drain"))
    }
}
