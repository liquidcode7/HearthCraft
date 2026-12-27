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
        eaten = mapOf("borin" to dish("vit"), "mira" to athelas), poultices = poultices, spares = spares.toList()
    )

    @Test
    fun `there are four dishes and one athelas meal, which raises nothing`() {
        assertEquals(5, meals.size)
        assertEquals(emptyList<String>(), athelas.plate(Grade.FINE).boosts)
        assertTrue(athelas.plate(Grade.FINE).hasAthelas)
    }

    @Test
    fun `a new meal replaces the old one, and uses up a spare`() {
        val fed = atFire(athelas).give("borin", athelas)
        assertEquals(athelas, fed.mealOf("borin"))
        assertEquals(emptyList<Meal>(), fed.sparesLeft)
        assertEquals(dish("vit"), fed.give("borin", null).mealOf("borin"))
        assertEquals(listOf(athelas), fed.give("borin", null).sparesLeft)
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
        assertEquals(listOf(athelas), next.sparesLeft)
        assertEquals(athelas, next.mealOf("borin"))
        assertEquals(0.5f, next.mana, 0f)
    }

    /** One plan from start to finish, with a poultice for anyone who's out, then for whoever is worst off before the last barrow. */
    private fun isCleared(grade: Grade, stances: List<Set<String>>, seed: Long): Boolean {
        val plan = listOf(athelas, athelas, dish("vit"), dish("wil"))     // Borin, Mira, Cael, Aldric
        var trip = Trip(ids.associateWith { Condition() }, giving = ids.zip(plan).toMap(), poultices = MOST_POULTICES)
        for ((number, barrow) in barrows.withIndex()) {
            for (id in ids.reversed()) if (trip.conditionOf(id).isOut) trip = trip.mend(id)
            if (number == barrows.lastIndex) for (id in ids.sortedBy { trip.conditionOf(it).health }) if (trip.conditionOf(id).health < 0.7f) trip = trip.mend(id)
            val roles = stances[number]
            val party = company.filter { it.id in trip.going }.map {
                memberInput(it, curves, 8, trip.mealOf(it.id)?.plate(grade), enemyCategory = barrow.enemyCategory).copy(
                    otherStance = it.role.lowercase() in roles, startHealth = trip.conditionOf(it.id).health,
                    startMana = trip.mana, manaBack = if (it.role.lowercase() == "keeper") 0.1f else 0f
                )
            }
            val result = EncounterEngine.resolve(barrow.stages.first(), party, seed * 31 + number, recordTicks = false)
            if (result.outcome != Outcome.VICTORY) return false
            trip = trip.after(result)
        }
        return true
    }

    private fun percentCleared(grade: Grade, vararg stances: Set<String>) = (1..TRIES).count { isCleared(grade, stances.toList(), it.toLong()) } * 100 / TRIES

    @Test
    fun `it plays the way it was tested, with the best plan at level 8`() {
        val pristine = percentCleared(Grade.PRISTINE, setOf("warden", "fighter"), setOf("keeper", "captain"), setOf("warden", "fighter"))
        val fine = percentCleared(Grade.FINE, setOf("captain"), setOf("keeper", "captain"), setOf("warden", "fighter"))
        println("Cleared: Pristine $pristine%, Fine $fine%")
        assertTrue("Pristine $pristine", pristine in 82..95)     // 88 in the experiments
        assertTrue("Fine $fine", fine in 17..30)                 // 23 in the experiments
    }
}
