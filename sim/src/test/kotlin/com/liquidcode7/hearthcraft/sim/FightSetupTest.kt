package com.liquidcode7.hearthcraft.sim

import com.liquidcode7.hearthcraft.engine.SkillEffect
import com.liquidcode7.hearthcraft.engine.pointsGained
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
        val fed = party(wolves.copy(food = mapOf("warden" to Meal("spiced_mutton_roast", Grade.FINE))))
        assertEquals(10f, pointsGained(hungry[0].vitality, fed[0].vitality), 0.001f)   // what Fine adds in Bree-land
        assertEquals(hungry.drop(1), fed.drop(1))
    }

    @Test
    fun `Warmth protects only the person who drank it, and better Warmth protects more`() {
        val some = party(wolves.copy(warmth = mapOf("warden" to Grade.FINE, "fighter" to Grade.PRISTINE)))
        assertEquals(listOf(0.8f, 1f, 0f, 0f), some.map { it.warmth })
    }

    @Test
    fun `an add-in needs a meal to go in, and does more for someone who loves it`() {
        val fed = mapOf("keeper" to Meal("mushroom_supper"), "warden" to Meal("mushroom_supper"))
        val party = party(FightSetup("greycloaks_wolves", level = 3, food = fed, addIns = mapOf("keeper" to "smoked_bacon", "warden" to "smoked_bacon")))
        val health = party.map { it.healthTimes }.sorted()
        assertEquals(listOf(1f, 1f, 1.06f, 1.09f), health.map { Math.round(it * 100) / 100f })
    }

    @Test
    fun `a relic counts only for its bearer, and only in the barrow`() {
        val carried = mapOf("fighter" to "barrow_bow")
        fun bonuses(fight: String) = party(FightSetup(fight, level = 8, relics = carried)).map { it.relicBonus }
        assertEquals(listOf(1f, 1.2f, 1f, 1f), bonuses("greycloaks_barrow_wight"))
        assertEquals(listOf(1f, 1f, 1f, 1f), bonuses("greycloaks_wolves"))
    }

    @Test
    fun `skills are for whoever has a tree, and each needs the one before it`() {
        fun fighterWith(vararg ids: String) = party(wolves.copy(skills = mapOf("fighter" to ids.toSet())))[1].skills
        assertEquals(setOf(SkillEffect.HITS_HARDER, SkillEffect.BLEEDING), fighterWith("harder_hits", "bleeding").keys)
        assertThrows("the first one is missing", BadSetup::class.java) { fighterWith("bleeding") }
        assertThrows("both sides", BadSetup::class.java) { fighterWith("harder_hits", "bleeding", "lucky") }
        assertThrows(BadSetup::class.java) { fighterWith("harder_hits", "flying") }
    }

    @Test
    fun `better cooking makes a stronger dish`() {
        fun vitality(grade: Grade) = party(wolves.copy(food = mapOf("warden" to Meal("spiced_mutton_roast", grade))))[0].vitality
        assertTrue(vitality(Grade.PRISTINE) > vitality(Grade.FINE))
    }

    @Test
    fun `the melee fighter is someone else and mirrors the ranged one`() {
        val ranged = party(wolves)
        val melee = party(wolves.copy(fighterBuild = "melee"))
        assertEquals(listOf("mira"), ranged.filter { it.role == "fighter" }.map { it.id })
        assertEquals(listOf("melee_fighter"), melee.filter { it.role == "fighter" }.map { it.id })
        assertEquals(ranged[1].copy(id = "melee_fighter", might = ranged[1].agility, agility = ranged[1].might, baseHealth = 30f), melee[1])
        assertEquals(ranged - ranged[1], melee - melee[1])
    }

    @Test
    fun `changed enemy numbers replace the real ones and the rest stay`() {
        val stage = prepare(realData, wolves.copy(changes = EnemyChanges(resolve = 100, physMitPct = 50f))).stage
        assertEquals(100, stage.resolve)
        assertEquals(50f, stage.physMitPct, 0f)
        assertEquals(findFight(realData, wolves.fightId).stages.first().drain, stage.drain, 0f)
    }

    @Test
    fun `mistakes are explained instead of quietly ignored`() {
        fun problem(setup: FightSetup) = assertThrows(BadSetup::class.java) { prepare(realData, setup) }.message!!
        assertTrue(problem(wolves.copy(fightId = "balrog")).contains("balrog"))
        assertTrue(problem(wolves.copy(food = mapOf("warden" to Meal("lembas", Grade.FINE)))).contains("lembas"))
        assertTrue(problem(wolves.copy(food = mapOf("burglar" to Meal("spiced_mutton_roast", Grade.FINE)))).contains("burglar"))
        assertTrue(problem(wolves.copy(food = mapOf("captain" to Meal("spiced_mutton_roast", Grade.FINE)), missing = setOf("captain"))).contains("captain"))
        assertTrue(problem(wolves.copy(missing = setOf("burglar"))).contains("burglar"))
        assertTrue(problem(wolves.copy(missing = setOf("warden", "fighter", "keeper", "captain"))).contains("nobody"))
        assertTrue(problem(wolves.copy(level = 0)).contains("level"))
        assertTrue(problem(wolves.copy(fighterBuild = "magic")).contains("magic"))
        assertTrue(problem(wolves.copy(warmth = mapOf("burglar" to Grade.FINE))).contains("burglar"))
        assertTrue(problem(wolves.copy(warmth = mapOf("captain" to Grade.FINE), missing = setOf("captain"))).contains("captain"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(cold = 101))).contains("cold"))
        assertTrue(problem(wolves.copy(relics = mapOf("fighter" to "sting"))).contains("sting"))
        assertTrue(problem(wolves.copy(relics = mapOf("fighter" to "barrow_blade"))).contains("Mira can't use the Barrow-blade"))
        assertTrue(problem(wolves.copy(addIns = mapOf("keeper" to "smoked_bacon"))).contains("no meal"))
        assertTrue(problem(wolves.copy(food = mapOf("keeper" to Meal("mushroom_supper")), addIns = mapOf("keeper" to "sugar"))).contains("sugar"))
        assertTrue(problem(wolves.copy(relics = mapOf("captain" to "barrow_blade"), missing = setOf("captain"))).contains("captain"))
        assertTrue(problem(wolves.copy(potency = mapOf("fighter" to -1f))).contains("potency"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(resolve = 0))).contains("health"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(spikeIntervalSec = 0))).contains("hits"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(physMitPct = 101f))).contains("armor"))
        assertTrue(problem(wolves.copy(changes = EnemyChanges(drain = Float.NaN))).contains("drain"))
    }
}
