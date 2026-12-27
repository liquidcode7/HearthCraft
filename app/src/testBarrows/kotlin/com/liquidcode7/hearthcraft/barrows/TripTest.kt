package com.liquidcode7.hearthcraft.barrows

import com.liquidcode7.hearthcraft.data.model.BandMember
import com.liquidcode7.hearthcraft.data.model.Encounter
import com.liquidcode7.hearthcraft.data.model.Grade
import com.liquidcode7.hearthcraft.data.model.GrowthCurve
import com.liquidcode7.hearthcraft.data.model.Recipe
import com.liquidcode7.hearthcraft.data.model.chosenMembers
import com.liquidcode7.hearthcraft.engine.Condition
import com.liquidcode7.hearthcraft.engine.EncounterEngine
import com.liquidcode7.hearthcraft.engine.EncounterResult
import com.liquidcode7.hearthcraft.engine.Outcome
import com.liquidcode7.hearthcraft.engine.memberInput
import com.liquidcode7.hearthcraft.engine.partyOrder
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val TRIES = 1_000

/** A whole trip through the barrows. */
class TripTest {
    private val json = Json { ignoreUnknownKeys = true }
    private inline fun <reified T> read(path: String): T = json.decodeFromString(File("src/$path").readText())

    private val meals = mealsFrom(read<List<Recipe>>("main/assets/data/recipes.json"))
    private val barrows = read<List<Encounter>>("barrows/assets/data/barrows.json")
    private val curves = read<List<GrowthCurve>>("main/assets/data/growth_curves.json")
    private val company = partyOrder(chosenMembers(read<List<BandMember>>("main/assets/data/band_members.json"), "greycloaks", "ranged"))
    private val ids = company.map { it.id }
    private val athelas = meals.last()
    private fun dish(stat: String) = meals.first { !it.hasAthelas && it.recipe.boosts == listOf(stat) }

    private fun atFire(vararg spares: Meal, poultices: Int = 1) = Trip(
        conditions = mapOf("borin" to Condition(0.5f), "mira" to Condition(0.3f, falls = 2)), barrow = 1,
        eaten = mapOf("borin" to dish("vit"), "mira" to athelas), poultices = poultices, pack = spares.toList().groupingBy { it }.eachCount()
    )

    @Test
    fun `there are four dishes and one athelas meal, which raises nothing`() {
        assertEquals(5, meals.size)
        assertEquals(emptyList<String>(), athelas.plate(Grade.FINE).boosts)
        assertTrue(athelas.plate(Grade.FINE).hasAthelas)
    }

    @Test
    fun `a new meal replaces the old one, and uses one up`() {
        val fed = atFire(athelas).give("borin", athelas)
        assertEquals(athelas, fed.mealOf("borin"))
        assertEquals(0, fed.packLeft[athelas])
        assertEquals(dish("vit"), fed.give("borin", null).mealOf("borin"))
        assertEquals(1, fed.give("borin", null).packLeft[athelas])
    }

    @Test
    fun `nobody gets a meal that wasn't packed`() {
        assertEquals(dish("vit"), atFire().give("borin", athelas).mealOf("borin"))
        val one = atFire(athelas).mend("mira").give("borin", athelas).give("mira", athelas)
        assertNull(one.giving["mira"])
    }

    @Test
    fun `a poultice heals someone completely and gets them up`() {
        val before = atFire()
        assertFalse("mira" in before.going)
        val after = before.mend("mira")
        assertEquals(Condition(), after.conditionOf("mira"))
        assertTrue("mira" in after.going)
        assertEquals(0, after.poulticesLeft)
        assertEquals("only one was packed", after, after.mend("borin"))
        assertEquals("taken back", before, after.mend("mira"))
    }

    @Test
    fun `what was used is gone at the next fire`() {
        val next = atFire(athelas, athelas, poultices = 2).mend("mira").give("borin", athelas).after(
            EncounterResult(Outcome.VICTORY, mapOf("borin" to 0, "mira" to 0), 0, 0, 0f, 100, healthLeft = mapOf("borin" to 1f, "mira" to 1f), manaLeft = 0f)
        )
        assertEquals(2, next.barrow)
        assertEquals(1, next.poulticesLeft)
        assertEquals(1, next.packLeft[athelas])
        assertEquals(athelas, next.mealOf("borin"))
        assertEquals(0.5f, next.mana, 0f)
    }

    @Test
    fun `one pipe at a time, and only for the next barrow`() {
        val fire = atFire().copy(manaBeforePipe = 0.4f)
        assertEquals(0.7f, fire.smoke(Leaf.MANA).mana, 0.001f)
        val changed = fire.smoke(Leaf.MANA).smoke(Leaf.HEALING)
        assertEquals(0.4f, changed.mana, 0f)
        assertTrue(changed.healing > 1f)
        assertNull("the same again puts it away", changed.smoke(Leaf.HEALING).leaf)
        val next = changed.after(EncounterResult(Outcome.VICTORY, mapOf("borin" to 0), 0, 0, 0f, 100, healthLeft = mapOf("borin" to 1f)))
        assertNull(next.leaf)
    }

    /** One plan from start to finish, with a poultice for anyone who's out, then for whoever is worst off before the last barrow. */
    private fun isCleared(grade: Grade, leaf: Leaf?, seed: Long): Boolean {
        val first = listOf(dish("vit"), athelas, dish("vit"), dish("wil"))     // Borin, Mira, Cael, Aldric
        val stances = listOf(setOf("fighter", "captain"), setOf("keeper", "captain"), setOf("warden", "fighter"))
        var trip = Trip(ids.associateWith { Condition() }, giving = ids.zip(first).toMap(), poultices = MOST_POULTICES, pack = meals.associateWith { MOST_OF_EACH_MEAL })
        for ((number, barrow) in barrows.withIndex()) {
            val isLast = number == barrows.lastIndex
            for (id in ids.reversed()) if (trip.conditionOf(id).isOut) trip = trip.mend(id)
            if (isLast) for (id in ids.sortedBy { trip.conditionOf(it).health }) if (trip.conditionOf(id).health < 0.7f) trip = trip.mend(id)
            if (isLast) trip = trip.give(ids[0], athelas)
            if (number > 0 && leaf != null) trip = trip.smoke(leaf)
            val party = company.filter { it.id in trip.going }.map {
                memberInput(it, curves, 8, trip.mealOf(it.id)?.plate(grade), recoveryBuffMult = trip.healing, enemyCategory = barrow.enemyCategory).copy(
                    otherStance = it.role.lowercase() in stances[number], startHealth = trip.conditionOf(it.id).health, startMana = trip.mana
                )
            }
            val result = EncounterEngine.resolve(barrow.stages.first(), party, seed * 31 + number, recordTicks = false, inspirationTimes = trip.inspiration)
            if (result.outcome != Outcome.VICTORY) return false
            trip = trip.after(result)
        }
        return true
    }

    private fun percentCleared(grade: Grade, leaf: Leaf?) = (1..TRIES).count { isCleared(grade, leaf, it.toLong()) } * 100 / TRIES

    @Test
    fun `every leaf is worth smoking, and good food still decides it`() {
        val won = (listOf(null) + Leaf.entries).associateWith { leaf -> listOf(Grade.FINE, Grade.SUPERB, Grade.PRISTINE).map { percentCleared(it, leaf) } }
        println("Cleared, Fine Superb Pristine: $won")
        val none = won.getValue(null)[1]
        for (leaf in Leaf.entries) assertTrue("$leaf ${won[leaf]} against $none", won.getValue(leaf)[1] >= none + 10)
        for ((leaf, wins) in won) assertTrue("$leaf $wins", wins[0] < wins[1] && wins[1] < wins[2])
    }
}
